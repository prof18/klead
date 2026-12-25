package com.prof18.klead.internal.removal

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.select.QueryParser
import com.prof18.klead.RemovalRecord

internal fun isTrailingRecommendationHeading(scan: BlockScan): Boolean {
    if (!HEADING_TAG_PATTERN.matches(scan.element.normalName())) return false
    return RECOMMENDATION_HEADING_PATTERN.containsMatchIn(scan.trimmedText)
}

internal fun isTrailingRecommendationBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.trimmedText
    val heading = element.selectFirst("h1, h2, h3, h4, h5, h6")?.text()?.trim()
        ?.takeIf { text.indexOf(it) in 0..RECOMMENDATION_TEXT_PREFIX_LENGTH || !scan.isProseDominated() }
        ?: element.ownText()
    if (
        !RECOMMENDATION_HEADING_PATTERN.containsMatchIn(heading.trim()) &&
        !RECOMMENDATION_HEADING_PATTERN.containsMatchIn(text.take(RECOMMENDATION_TEXT_PREFIX_LENGTH))
    ) {
        return false
    }

    val linkCount = element.select("a").size
    val articleCount = element.select("article").size
    val imageCount = element.select("img, figure, picture").size
    val hasCards = linkCount >= RECOMMENDATION_MIN_LINKS ||
        articleCount >= RECOMMENDATION_MIN_ARTICLES ||
        imageCount >= RECOMMENDATION_MIN_IMAGES
    return hasCards && !scan.isArticleBody()
}

// A whole story can open with a small "Read more about…" aside. Unlike teasers, which put a linked
// headline between their summaries, it runs several long paragraphs in a row with hardly any link text.
private fun BlockScan.isArticleBody(): Boolean {
    if (linkDensity() >= ARTICLE_BODY_MAX_LINK_DENSITY) return false
    return element.select("p").mapNotNull { it.parent() }.distinct().any { it.hasLongParagraphRun() }
}

private fun Element.hasLongParagraphRun(): Boolean {
    var run = 0
    return children().any { child ->
        val isLongParagraph = child.normalName() == "p" &&
            child.text().wordCount() >= ARTICLE_BODY_PARAGRAPH_MIN_WORDS
        run = if (isLongParagraph) run + 1 else 0
        run >= ARTICLE_BODY_MIN_PARAGRAPH_RUN
    }
}

// An article body that embeds a recommendation module mid-text is mostly unlinked prose; a trailing
// wrapper of recommendation modules is mostly card links.
private fun BlockScan.isProseDominated(): Boolean =
    collapsedText.isNotEmpty() && linkDensity() < RECOMMENDATION_NESTED_HEADING_MIN_LINK_DENSITY

private fun BlockScan.linkDensity(): Double {
    val textLength = collapsedText.length
    if (textLength == 0) return 0.0
    return hrefLinks.sumOf { it.text().trim().length }.toDouble() / textLength
}

internal fun isRecommendationSectionHeadingBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > RECOMMENDATION_HEADING_MAX_LENGTH) return false
    if (!RECOMMENDATION_SECTION_HEADING_PATTERN.matches(text)) return false
    if (element.normalName().matches(HEADING_TAG_PATTERN)) return true
    if (element.normalName() == "p" && element.select("a, img, figure, picture, table, pre, code").isEmpty()) {
        return true
    }

    val headings = element.select("h1, h2, h3, h4, h5, h6")
    val isWrappedHeading = headings.size == 1 && headings.first()?.text()?.trim()?.collapseWhitespace() == text
    // A label styled with a span or div, left behind once its card grid is emptied or stripped.
    val isStyledLabel = headings.isEmpty() && element.select(RECOMMENDATION_LABEL_CONTENT_SELECTOR).isEmpty()
    return isWrappedHeading || isStyledLabel
}

private const val RECOMMENDATION_LABEL_CONTENT_SELECTOR =
    "a, img, figure, picture, video, iframe, table, pre, code, p, ul, ol, blockquote"

internal fun isRecommendationSiblingAfterHeading(scan: BlockScan): Boolean {
    val element = scan.element
    if (isProtected(element, scan.haystack)) return false

    val text = scan.collapsedText
    if (text.isBlank() || isOrphanSeparatorBlock(scan)) return true

    val hints = scan.selfAndSubtreeHints
    if (RECOMMENDATION_MODULE_HINTS.any { it in hints }) return true

    val articleCount = element.select("article").size + if (element.normalName() == "article") 1 else 0
    val linkCount = scan.hrefLinks.size
    val imageCount = element.select("img, figure, picture").size

    return (articleCount >= 1 && linkCount >= 1 && imageCount >= 1) ||
        (articleCount >= RECOMMENDATION_MIN_ARTICLES && linkCount >= articleCount) ||
        (linkCount >= RECOMMENDATION_MIN_LINKS && imageCount >= 1 && !isLikelyProse(scan)) ||
        element.isTrailingLinkedListRecommendation(linkCount, RECOMMENDATION_MIN_LINKS)
}

internal fun isOrphanSeparatorBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text !in ORPHAN_SEPARATOR_TEXTS) return false
    if (element.select("a, img, figure, picture, table, pre, code, math").isNotEmpty()) return false
    return element.children().all { child ->
        child.text().trim().collapseWhitespace().let { it.isBlank() || it in ORPHAN_SEPARATOR_TEXTS }
    }
}

internal fun isTrailingDividerBlock(element: Element, content: Element): Boolean {
    if (element.normalName() != "hr") return false

    val siblingContext = element.dividerSiblingContext(content)
    var sibling = siblingContext.nextElementSibling()
    var scanned = 0
    while (sibling != null) {
        if (sibling.hasSubstantiveContent() || ++scanned > MAX_FOLLOWING_SIBLING_SCAN) return false
        sibling = sibling.nextElementSibling()
    }
    return true
}

// Trailing-chrome checks look at every following sibling, once per candidate. Past this many siblings
// the answer is "not trailing" (keep the element), which keeps pathological sibling runs linear.
internal const val MAX_FOLLOWING_SIBLING_SCAN = 64

internal fun Element.dividerSiblingContext(content: Element): Element {
    val parent = parent()
    return if (parent != null && parent !== content && parent.children().singleOrNull() === this) {
        parent
    } else {
        this
    }
}

// Runs once per following sibling in the trailing-chrome scans, so it avoids parsing the selector and
// collecting every match each time. A childless element (an <hr>, an empty wrapper) can only match itself.
internal fun Element.hasSubstantiveContent(): Boolean {
    if (childNodeSize() == 0) return normalName() in SUBSTANTIVE_CONTENT_TAGS
    return text().isNotBlank() || selectFirst(SUBSTANTIVE_CONTENT_EVALUATOR) != null
}

private val SUBSTANTIVE_CONTENT_TAGS =
    setOf("img", "picture", "figure", "table", "pre", "code", "math", "p", "h1", "h2", "h3", "h4", "h5", "h6")

// Tag-only evaluators keep no per-match state, so one instance is safe to share across parses.
private val SUBSTANTIVE_CONTENT_EVALUATOR = QueryParser.parse(SUBSTANTIVE_CONTENT_TAGS.joinToString(", "))

internal fun isSkeletonRecirculationBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > SKELETON_RECIRCULATION_MAX_LENGTH) return false

    val loremCount = LOREM_PLACEHOLDER_PATTERN.findAll(text).count()
    if (loremCount < SKELETON_RECIRCULATION_MIN_PLACEHOLDERS) return false

    val nonPlaceholderProseCount = element.select("p").count { paragraph ->
        val paragraphText = paragraph.text().trim().collapseWhitespace()
        paragraphText.wordCount() >= SKELETON_RECIRCULATION_PROSE_WORD_GUARD &&
            !LOREM_PLACEHOLDER_PATTERN.containsMatchIn(paragraphText)
    }
    if (nonPlaceholderProseCount > 0) return false
    if (element.select(
            "[data-cy=article-content], article.article-content, .article-content",
        ).isNotEmpty()
    ) {
        return false
    }

    val hints = scan.selfAndSubtreeHints
    val hasSkeletonHint = SKELETON_RECIRCULATION_HINTS.any { it in hints }
    return hasSkeletonHint && SKELETON_RECIRCULATION_HEADING_PATTERN.containsMatchIn(text)
}

internal fun isArticleCardRecirculationBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    val links = scan.hrefLinks
    val hints = scan.selfAndSubtreeHints

    val hasHeadlineLink = links.any { link ->
        link.text().trim().collapseWhitespace().wordCount() >= ARTICLE_CARD_MIN_HEADLINE_WORDS
    }
    val hasMetadataHint = ARTICLE_CARD_METADATA_HINTS.any { it in hints } ||
        BYLINE_METADATA_DATE_PATTERN.containsMatchIn(text) ||
        RELATIVE_TIME_AGO_PATTERN.containsMatchIn(text)
    val isImageOnlyMetadataCard = links.size == 1 && text.wordCount() <= ARTICLE_CARD_IMAGE_ONLY_MAX_WORDS

    return element.isArticleCardRecirculationCandidate(text) &&
        links.isNotEmpty() &&
        element.select("img, picture").isNotEmpty() &&
        ARTICLE_CARD_RECIRCULATION_HINTS.any { it in hints } &&
        hasMetadataHint &&
        (hasHeadlineLink || isImageOnlyMetadataCard)
}

internal fun Element.isArticleCardRecirculationCandidate(text: String): Boolean =
    normalName() in ARTICLE_CARD_RECIRCULATION_TAGS &&
        text.isNotBlank() &&
        text.length <= ARTICLE_CARD_RECIRCULATION_MAX_LENGTH &&
        select("h1, h2").isEmpty() &&
        select("[data-cy=article-content], [itemprop=articleBody], .article-content").isEmpty() &&
        select("p").none { paragraph ->
            paragraph.text().trim().collapseWhitespace().wordCount() >= ARTICLE_CARD_PROSE_WORD_GUARD
        }

internal fun isPostedByBylineBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.length > POSTED_BY_BYLINE_MAX_LENGTH) return false
    if (!POSTED_BY_BYLINE_PATTERN.matches(text)) return false
    if (element.select("a, img, figure, picture, table, pre, code, math").isNotEmpty()) return false

    val hints = listOfNotNull(
        scan.haystack,
        element.parent()?.let(::partialHaystack),
    ).joinToString(" ")
    return POSTED_BY_BYLINE_HINTS.any { it in hints }
}

internal fun isBreadcrumbBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > BREADCRUMB_MAX_LENGTH) return false
    if (element.select("pre, code, table, figure, img, picture, blockquote").isNotEmpty()) return false

    val linkCount = scan.hrefLinks.size
    if (linkCount < BREADCRUMB_MIN_LINKS) return false

    val hints = scan.haystack
    val hrefs = scan.hrefLinks.joinToString(" ") { it.attr("href").lowercase() }
    return "breadcrumb" in hints ||
        "data-block nav" in hints ||
        ("nav" in hints && linkCount <= BREADCRUMB_MAX_LINKS) ||
        BREADCRUMB_HREF_PATTERN.containsMatchIn(hrefs)
}

internal fun isTableOfContentsBlock(scan: BlockScan): Boolean {
    val element = scan.element
    if (element.normalName() !in setOf("ul", "ol", "nav", "div", "section")) return false
    val text = scan.collapsedText
    if (text.isBlank() || text.length > TABLE_OF_CONTENTS_MAX_LENGTH) return false
    if (element.select("p, pre, code, table, figure, img, picture, blockquote").isNotEmpty()) return false

    val links = scan.hrefLinks
    if (links.size < TABLE_OF_CONTENTS_MIN_LINKS) return false
    // Superscript links are citations inside prose, not entries of the list.
    val hashLinks = links.count { it.attr("href").trim().startsWith("#") && it.closest("sup") == null }
    val hints = scan.haystack
    return hashLinks == links.size ||
        "toc" in hints ||
        "table-of-contents" in hints
}

internal fun removeTableOfContentsBlock(
    element: Element,
    debug: MutableList<RemovalRecord>,
    step: String,
    selector: String?,
) {
    val previousDivider = element.previousElementSibling()?.takeIf { it.normalName() == "hr" }
    val nextDivider = element.nextElementSibling()?.takeIf { it.normalName() == "hr" }

    recordAndRemove(element, debug, step, selector, "table of contents block")
    previousDivider?.let {
        recordAndRemove(it, debug, step, null, "table of contents divider")
    }
    nextDivider?.let {
        recordAndRemove(it, debug, step, null, "table of contents divider")
    }
}

internal fun isSocialCounterBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (!SOCIAL_COUNTER_PATTERN.matches(text)) return false
    if (element.select("p, pre, code, table, figure, img, picture, blockquote").isNotEmpty()) return false
    val hints = scan.haystack
    return "social" in hints ||
        "like" in hints ||
        "pencraft" in hints ||
        element.select("a, button").isNotEmpty()
}

internal fun isStrongRecirculationChrome(scan: BlockScan): Boolean {
    val element = scan.element
    if (STRONG_RECIRCULATION_HINTS.none { it in scan.haystack }) return false
    if (element.normalName() in ROOT_CONTENT_TAGS) return false

    val links = scan.hrefLinks
    val cardLikeChildren = element.children().count { child ->
        val childHints = partialHaystack(child)
        "item" in childHints ||
            "card" in childHints ||
            "article" in childHints ||
            child.normalName() == "article"
    }
    return links.size >= RECOMMENDATION_MIN_LINKS ||
        cardLikeChildren >= RECOMMENDATION_MIN_ARTICLES ||
        RECOMMENDATION_HEADING_PATTERN.containsMatchIn(scan.text.take(RECOMMENDATION_TEXT_PREFIX_LENGTH))
}

internal fun isAuthorFollowBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (text.length > AUTHOR_FOLLOW_MAX_LENGTH || !AUTHOR_FOLLOW_PATTERN.containsMatchIn(text)) return false
    if (scan.hrefLinks.isEmpty()) return false

    val hints = scan.haystack
    return scan.element.normalName() == "p" ||
        "follow" in hints ||
        "author" in hints ||
        "social" in hints
}

internal fun isTagListBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.trimmedText
    if (!TRAILING_TAG_LABEL_PATTERN.containsMatchIn(text)) return false

    val linkCount = element.select("a").size
    val tagLinkCount = element.select("""a[href*="/tag/"], a[rel~=tag]""").size
    val wordCount = text.split(WHITESPACE_PATTERN).count { it.isNotBlank() }

    return tagLinkCount >= TRAILING_TAG_MIN_LINKS ||
        (linkCount >= TRAILING_TAG_MIN_LINKS && wordCount <= TRAILING_TAG_MAX_WORDS)
}

internal fun isTrailingRecirculationLinkCluster(scan: BlockScan): Boolean =
    isArticleCardRecirculationBlock(scan) || isGenericTrailingRecirculationLinkCluster(scan)

internal fun isGenericTrailingRecirculationLinkCluster(scan: BlockScan): Boolean {
    val element = scan.element
    if (!element.isRecirculationClusterCandidate() || element.continuesLabeledLinkListSeries()) return false
    val text = scan.collapsedText
    if (text.isBlank() || text.length > RECIRCULATION_CLUSTER_MAX_LENGTH) return false

    val links = scan.hrefLinks
    if (links.size < RECIRCULATION_CLUSTER_MIN_LINKS || isDownloadLinkBlock(links)) return false

    val linkTextLength = links.sumOf { it.text().trim().length }
    val linkDensity = linkTextLength.toDouble() / text.length
    if (linkDensity < RECIRCULATION_CLUSTER_MIN_LINK_DENSITY) return false

    val linkedRows = element.children().count { child ->
        child.select("a[href]").size >= RECIRCULATION_CLUSTER_ROW_MIN_LINKS
    }
    val tagLinks = links.count { link ->
        val href = link.attr("href").lowercase()
        href.contains("/tag/") || href.contains("#")
    }
    return linkedRows >= RECIRCULATION_CLUSTER_MIN_ROWS ||
        tagLinks >= RECIRCULATION_CLUSTER_MIN_TAG_LINKS ||
        isStrongRecirculationChrome(scan)
}

internal fun Element.isRecirculationClusterCandidate(): Boolean = normalName() in RECIRCULATION_CLUSTER_TAGS &&
    hasOnlyNonSubstantiveFollowingSiblings() &&
    select("pre, code, table, figure, img, picture, blockquote").isEmpty()

// An index page ("Posts on X:", list, "Posts on Y:", list, ...) ends with a labeled link list
// shaped like every section before it. The last one is the end of the index, not recirculation.
private fun Element.continuesLabeledLinkListSeries(): Boolean {
    if (!isLinkOnlyList()) return false
    var list: Element = this
    repeat(LINK_LIST_SERIES_MIN_PREVIOUS_SECTIONS) {
        val label = list.previousElementSibling()?.takeIf { it.isLinkListLabel() } ?: return false
        list = label.previousElementSibling()?.takeIf { it.isLinkOnlyList() } ?: return false
    }
    return previousElementSibling()?.isLinkListLabel() == true
}

private fun Element.isLinkOnlyList(): Boolean {
    if (normalName() != "ul" && normalName() != "ol") return false
    val items = children()
    return items.size >= RECIRCULATION_CLUSTER_MIN_ROWS &&
        items.all { it.normalName() == "li" && it.select("a[href]").size == 1 }
}

private fun Element.isLinkListLabel(): Boolean {
    if (normalName() != "p") return false
    val text = text().trim()
    return (text.endsWith(':') || text.endsWith('：')) &&
        text.length <= RECOMMENDATION_HEADING_MAX_LENGTH &&
        !RECOMMENDATION_HEADING_PATTERN.containsMatchIn(text)
}

internal fun Element.hasOnlyNonSubstantiveFollowingSiblings(): Boolean {
    var sibling = nextElementSibling()
    var scanned = 0
    while (sibling != null) {
        if (++scanned > MAX_FOLLOWING_SIBLING_SCAN) return false
        if (sibling.normalName() == "hr" || !sibling.hasSubstantiveContent()) {
            sibling = sibling.nextElementSibling()
            continue
        }
        return false
    }
    return true
}

internal fun isAboutAuthorFooterBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > ABOUT_AUTHOR_FOOTER_MAX_LENGTH) return false
    if (!ABOUT_AUTHOR_FOOTER_PATTERN.containsMatchIn(text)) return false

    val heading = element.children().firstOrNull { it.text().isNotBlank() }
    if (
        "footer" in scan.haystack &&
        heading != null &&
        HEADING_TAG_PATTERN.matches(heading.normalName()) &&
        ABOUT_AUTHOR_FOOTER_PATTERN.containsMatchIn(heading.text())
    ) {
        return true
    }

    val proseParagraphs = element.select("p").count { paragraph ->
        paragraph.text().trim().collapseWhitespace().wordCount() >= ABOUT_AUTHOR_PROSE_WORD_GUARD
    }
    if (proseParagraphs > 0) return false

    val hints = scan.selfAndSubtreeHints
    return "author" in hints ||
        element.select("""a[href*="/author/"], a[rel~=author], img""").isNotEmpty() ||
        text.wordCount() <= ABOUT_AUTHOR_FOOTER_MAX_WORDS
}

internal fun isArticleFooterDetailsBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > ARTICLE_FOOTER_DETAILS_MAX_LENGTH) return false
    if (!text.hasArticleFooterDetails()) return false

    val proseParagraphs = element.select("p").count { paragraph ->
        paragraph.text().trim().collapseWhitespace().wordCount() >= ARTICLE_FOOTER_DETAILS_PROSE_WORD_GUARD
    }
    if (proseParagraphs > 0) return false

    val headings = element.select("h1, h2, h3, h4, h5, h6")
        .map { it.text().trim().collapseWhitespace() }
    val hasFooterHeading = headings.any { ARTICLE_FOOTER_DETAILS_HEADING_PATTERN.matches(it) }
    val hints = scan.haystack
    return hasFooterHeading ||
        "details" in hints ||
        "credits" in hints ||
        "share" in hints
}

internal fun isRelatedTermsBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.isBlank() || text.length > RELATED_TERMS_MAX_LENGTH) return false
    if (!RELATED_TERMS_PATTERN.containsMatchIn(text)) return false
    if (element.select(
            "p",
        ).any { it.text().trim().collapseWhitespace().wordCount() >= RELATED_TERMS_PROSE_WORD_GUARD }
    ) {
        return false
    }

    val linkCount = scan.hrefLinks.size
    val hints = scan.haystack
    return linkCount >= RELATED_TERMS_MIN_LINKS ||
        "tag" in hints ||
        "term" in hints
}

internal fun isCommentCountBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.trimmedText
    if (!COMMENT_COUNT_PATTERN.matches(text)) return false

    val links = scan.hrefLinks
    if (links.isEmpty() || links.size > COMMENT_COUNT_MAX_LINKS) return false

    val hrefHints = links.joinToString(" ") { it.attr("href") }.lowercase()
    val elementHints = "${scan.haystack} ${element.parent()?.let(::partialHaystack).orEmpty()}"
    return COMMENT_LINK_HINTS.any { it in hrefHints } ||
        "comment" in elementHints ||
        "footer" in elementHints
}

internal fun isBackToTopBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (!BACK_TO_TOP_PATTERN.matches(text)) return false

    val hrefs = scan.hrefLinks.map { it.attr("href").trim().lowercase() }
    val hints = scan.haystack
    return hrefs.any { it == "#" || it == "#top" || it.endsWith("#top") } ||
        "scroll" in hints ||
        "back-to-top" in hints
}

internal fun isCommentPromptBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (!COMMENT_PROMPT_PATTERN.containsMatchIn(text)) return false

    val hints = scan.haystack
    return "comment" in hints ||
        "viafoura" in hints ||
        text.length <= COMMENT_PROMPT_MAX_LENGTH
}

internal fun isReadyForMoreBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.trimmedText
    if (!READY_FOR_MORE_PATTERN.matches(text)) return false

    val hints = listOfNotNull(
        scan.haystack,
        element.parent()?.let(::partialHaystack),
        element.parent()?.parent()?.let(::partialHaystack),
    ).joinToString(" ")
    return "substack" in hints ||
        "pubinvertedtheme" in hints ||
        "single-post" in hints
}

internal fun isMobileAppPromoBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (text.length > MOBILE_APP_PROMO_MAX_LENGTH) return false
    return MOBILE_APP_PROMO_PATTERN.containsMatchIn(text)
}

internal fun isNewsletterSignupBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (text.isBlank() || text.length > NEWSLETTER_SIGNUP_MAX_LENGTH) return false
    if (INLINE_NEWSLETTER_PROMO_PATTERN.containsMatchIn(text)) return true
    if (!NEWSLETTER_SIGNUP_PATTERN.containsMatchIn(text)) return false

    val hints = scan.haystack
    val hasWidgetHint = "newsletter" in hints ||
        "mailinglist" in hints ||
        scan.element.select("form, input, button").isNotEmpty()
    return hasWidgetHint || NEWSLETTER_LEGAL_PATTERN.containsMatchIn(text)
}

internal fun isDonationWidgetBlock(scan: BlockScan): Boolean {
    val text = scan.trimmedText
    if (text.length > DONATION_WIDGET_MAX_LENGTH) return false

    val hints = scan.haystack + " " +
        scan.element.select("a[href], img[src], img[alt]").joinToString(" ") {
            "${it.attr("href")} ${it.attr("src")} ${it.attr("alt")}"
        }.lowercase()

    return DONATION_WIDGET_PATTERN.containsMatchIn(text) &&
        DONATION_WIDGET_HINTS.any { it in hints }
}

internal fun isBylineMetadataStrip(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.length > BYLINE_METADATA_STRIP_MAX_LENGTH) return false
    val hasTrailingBylineDate = TRAILING_BYLINE_DATE_PATTERN.matches(text)
    if (!BYLINE_METADATA_STRIP_PATTERN.containsMatchIn(text) && !hasTrailingBylineDate) {
        return false
    }

    val authorLinkCount = element.select("""a[href*="/author/"], a[rel~=author]""").size
    val hasDate = element.select("time, [datetime]").isNotEmpty() ||
        BYLINE_METADATA_DATE_PATTERN.containsMatchIn(text)
    val hints = scan.haystack
    val hasAuthorMarker = authorLinkCount >= 1 ||
        element.select("img").isNotEmpty() ||
        hasTrailingBylineDate
    val hasFooterHint = "byline" in hints ||
        "author" in hints ||
        "uppercase" in hints ||
        "font-sans" in hints ||
        element.select(
            """a[href*="google.com/preferences/source"], a[href="#ep-comments"]""",
        ).isNotEmpty() ||
        hasTrailingBylineDate

    return hasAuthorMarker && hasDate && hasFooterHint
}

internal fun isArticlePackageBlock(scan: BlockScan): Boolean {
    val text = scan.collapsedText
    if (text.length > ARTICLE_PACKAGE_MAX_LENGTH) return false
    if (!ARTICLE_PACKAGE_PATTERN.containsMatchIn(text)) return false

    val hints = scan.haystack
    return scan.hrefLinks.isNotEmpty() ||
        "package" in hints ||
        "series" in hints ||
        "collection" in hints
}

internal fun isInlineAuthorBioBlock(scan: BlockScan): Boolean {
    val element = scan.element
    val text = scan.collapsedText
    if (text.length > INLINE_AUTHOR_BIO_MAX_LENGTH) return false
    if (!INLINE_AUTHOR_BIO_PATTERN.containsMatchIn(text)) return false

    val hrefHints = scan.hrefLinks.joinToString(" ") { it.attr("href") }.lowercase()
    val hints = "${scan.selfAndSubtreeHints} $hrefHints"
    val hasBioAction = text.contains("read full bio", ignoreCase = true)
    val hasProfileImageAndRole = element.select("img").isNotEmpty() &&
        AUTHOR_ROLE_LABEL_PATTERN.containsMatchIn(text)
    return "author" in hints ||
        "byline" in hints ||
        "writer" in hints ||
        "profile" in hints ||
        hasBioAction ||
        hasProfileImageAndRole
}

internal fun isFollowTopicsBlock(scan: BlockScan): Boolean {
    val text = scan.collapsedText
    if (text.length > FOLLOW_TOPICS_MAX_LENGTH) return false
    if (!FOLLOW_TOPICS_PATTERN.containsMatchIn(text)) return false

    val hints = scan.selfAndSubtreeHints
    return "follow" in hints ||
        scan.element.select("ul, ol, li, a[href], button").isNotEmpty() ||
        FOLLOW_TOPICS_STRONG_CONTEXT_PATTERN.containsMatchIn(text)
}

internal fun isStorySuggestionBlock(scan: BlockScan): Boolean {
    val text = scan.collapsedText
    if (text.length > STORY_SUGGESTION_MAX_LENGTH) return false
    return STORY_SUGGESTION_PATTERN.containsMatchIn(text)
}

internal fun isLocalNewsFollowBlock(scan: BlockScan): Boolean {
    val text = scan.collapsedText
    if (text.length > LOCAL_NEWS_FOLLOW_MAX_LENGTH) return false
    if (!LOCAL_NEWS_FOLLOW_PATTERN.containsMatchIn(text)) return false
    return scan.hrefLinks.size >= 2
}

internal fun Element.isTrailingLinkedListRecommendation(linkCount: Int, minLinks: Int): Boolean {
    if (normalName() !in setOf("ul", "ol")) return false
    if (linkCount < minLinks) return false
    if (select("p, blockquote, pre, code, table, figure, picture").isNotEmpty()) return false
    val items = children().filter { it.normalName() == "li" }
    if (items.size < minLinks) return false
    return items.count { it.select("a[href]").isNotEmpty() } >= minLinks
}
