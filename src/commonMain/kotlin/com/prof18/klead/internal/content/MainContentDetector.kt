package com.prof18.klead.internal.content

import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.internal.dom.SimpleSelectorIndex
import com.prof18.klead.internal.dom.normalizeSpace
import com.prof18.klead.internal.dom.selectFirstSafe
import com.prof18.klead.internal.dom.selectSafe

internal data class DetectedContent(
    val element: Element,
    val selectedSelector: String,
    val debug: ContentDetectionDebug,
)

internal data class ContentDetectionDebug(
    val selectedSelector: String,
    val candidates: List<ContentCandidateDebug>,
    val extractorContentSelector: String? = null,
)

internal data class ContentCandidateDebug(val selector: String, val score: Double)

internal object MainContentDetector {
    val entryPointSelectors = listOf(
        "#post",
        ".post-content",
        ".post-body",
        ".article-content",
        "#article-content",
        ".article-text",
        ".js-article-content",
        ".entry-content",
        ".markdown-body",
        ".markdown-preview-section",
        ".markdown-preview-view",
        ".markdown-rendered",
        ".updates-scroll-content",
        "article",
        """[role="article"]""",
        "main",
        """[role="main"]""",
        ".article-body",
        "#content",
        "body",
    )

    private val ENTRY_POINT_INDEX = SimpleSelectorIndex(entryPointSelectors)

    fun detect(
        document: Document,
        extractorContentSelector: String? = null,
        schemaText: String? = null,
        preferredSelectors: List<String> = emptyList(),
    ): DetectedContent {
        val scoreCache = mutableMapOf<Element, ContentScore>()
        val scoreOf: (Element) -> ContentScore = { element ->
            scoreCache.getOrPut(element) { ContentScorer.scoreElement(element) }
        }
        // Siblings share ancestors, so each element's itemtype is classified once per detection.
        val commentSectionCache = mutableMapOf<Element, Boolean>()
        val inCommentSection: (Element) -> Boolean = { element ->
            (sequenceOf(element) + element.parents().asSequence()).any { ancestor ->
                commentSectionCache.getOrPut(ancestor) { ancestor.isCommentSection() }
            }
        }

        extractorContentSelector?.takeIf { it.isNotBlank() }?.let { selector ->
            document.selectFirstSafe(selector)?.let { element ->
                return detected(
                    element = element,
                    selector = selector,
                    candidates = emptyList(),
                    extractorContentSelector = selector,
                )
            }
        }

        detectPreferredContent(document, preferredSelectors, scoreOf)?.let { candidate ->
            return detected(
                element = candidate.element,
                selector = candidate.selector,
                candidates = listOf(candidate),
                extractorContentSelector = candidate.selector,
            )
        }

        val entryPointBuckets = ENTRY_POINT_INDEX.collect(document)
        val candidates = entryPointSelectors.flatMapIndexed { index, selector ->
            entryPointBuckets[selector].orEmpty().map { element ->
                Candidate(
                    element = element,
                    selector = selector,
                    score = score(element, index, scoreOf),
                )
            }
        }.distinctByIdentity().withoutReplyArticles()
        // Comments are never the content, but structural checks (uniqueness, empty landmarks) still see every
        // candidate, so setting a thread aside cannot narrow a page differently from one without that markup.
        val contentCandidates = candidates.filterNot { inCommentSection(it.element) }

        if (contentCandidates.isEmpty()) {
            val body = document.body()
            return detected(body, "body", emptyList())
        }

        val sorted = contentCandidates.sortedByDescending { it.score }
        var selected = refineListingParent(sorted.first(), sorted, scoreOf)
        refineBroadContainerToDirectArticle(selected, sorted, scoreOf, inCommentSection)?.let { selected = it }
        refineBroadContainerToFocusedDescendant(selected, candidates, scoreOf)
            ?.takeUnless { inCommentSection(it.element) }
            ?.let { selected = it }
        refineBroadContainerToNestedArticle(selected, candidates, scoreOf)
            ?.takeUnless { inCommentSection(it.element) }
            ?.let { selected = it }
        if (selected.element.tagName() == "body") {
            refineBodyToFocusedCandidate(selected, sorted, scoreOf)?.let { refined ->
                // A body that falls back to <main> narrows to its lone article when the article's
                // siblings are only short widget text (a hidden gift or login modal), or when the other
                // articles beside it are reader replies. A lead image, heading or paragraph beside the
                // article keeps the whole <main>.
                selected = refined
                    .takeIf { it.element.hasOnlyWidgetSiblingsOfLoneArticle() || it.element.hasCommentArticleChild() }
                    ?.let { refineBroadContainerToDirectArticle(it, sorted, scoreOf, inCommentSection) }
                    ?: refined
            }
        }
        refineMainToArticleColumn(selected, scoreOf)?.let { selected = it }
        if (selected.element.tagName() == "body") {
            refineBodyToTitledPost(selected, scoreOf)?.let { selected = it }
        }
        if (selected.element.tagName() == "body") {
            refineBodyToPostContentWrapper(selected, scoreOf)?.let { selected = it }
        }
        refineBodyToShortTitledArticle(selected, scoreOf)?.let { selected = it }
        if (selected.element.tagName() == "body") {
            detectTableLayout(selected.element, scoreOf)?.let { selected = it }
        }
        if (selected.element.tagName() == "body") {
            refineWithSchemaText(document, schemaText, scoreOf)?.let { selected = it }
        }
        if (selected.element.tagName() == "body" && hasOnlyNearlyEmptyMainLandmarks(candidates, scoreOf)) {
            // The page declares where its main content lives and that landmark holds almost no text (a video or
            // gallery page). Falling back to the body would return navigation, header and footer as the article.
            return detected(document.createElement("div"), NO_CONTENT_SELECTOR, sorted)
        }
        return detected(
            element = selected.element,
            selector = selected.selector,
            candidates = sorted,
        )
    }

    private fun hasOnlyNearlyEmptyMainLandmarks(
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
    ): Boolean {
        val landmarks = candidates.filter { candidate ->
            candidate.selector in mainLandmarkSelectors &&
                !candidate.element.isFormOnlyWidget() &&
                !candidate.element.isNavigationOnlyWidget(scoreOf)
        }
        return landmarks.isNotEmpty() &&
            landmarks.all { scoreOf(it.element).wordCount < BROAD_REFINEMENT_MIN_WORDS }
    }

    // A landmark holding a form and no media is a mislabeled search or navigation widget (GSMArena puts
    // role="main" on its search bar), not a video or gallery page whose content lives in a player.
    private fun Element.isFormOnlyWidget(): Boolean =
        selectFirstSafe(FORM_CONTROL_SELECTOR) != null && selectFirstSafe(MEDIA_SELECTOR) == null

    // A landmark whose text is mostly navigation links, with no media, is a mislabeled site header (KultureGeek
    // wraps its top bar and menu in <main>); the article lives outside it.
    private fun Element.isNavigationOnlyWidget(scoreOf: (Element) -> ContentScore): Boolean =
        selectFirstSafe(NAVIGATION_SELECTOR) != null &&
            selectFirstSafe(MEDIA_SELECTOR) == null &&
            scoreOf(this).linkDensity >= NAVIGATION_WIDGET_MIN_LINK_DENSITY

    private fun score(element: Element, selectorIndex: Int, scoreOf: (Element) -> ContentScore): Double {
        val priorityBonus = (entryPointSelectors.size - selectorIndex) * 30.0
        return scoreOf(element).total + priorityBonus
    }

    private fun detectPreferredContent(
        document: Document,
        preferredSelectors: List<String>,
        scoreOf: (Element) -> ContentScore,
    ): Candidate? {
        for (selector in preferredSelectors.distinct().filter { it.isNotBlank() }) {
            val candidate = document.selectSafe(selector)
                .map { element -> element to scoreOf(element) }
                .filter { (_, score) -> score.passesPreferredSelectorGuard() }
                .maxByOrNull { (_, score) -> score.total }
                ?: continue
            return Candidate(
                element = candidate.first,
                selector = selector,
                score = candidate.second.total,
            )
        }
        return null
    }

    private fun ContentScore.passesPreferredSelectorGuard(): Boolean {
        if (wordCount >= PREFERRED_SELECTOR_MIN_WORDS) return true
        return wordCount >= PREFERRED_SELECTOR_SHORT_MIN_WORDS &&
            paragraphCount >= PREFERRED_SELECTOR_MIN_PARAGRAPHS &&
            linkDensity <= PREFERRED_SELECTOR_MAX_LINK_DENSITY
    }

    private fun refineListingParent(
        selected: Candidate,
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
    ): Candidate {
        val parentCandidate = candidates.firstOrNull { candidate ->
            val container = candidate.element
            container !== selected.element &&
                container.children().any { it === selected.element } &&
                (container.listingEntryCount() > 1 || container.keepsPostWithReplies(selected.element, scoreOf))
        }
        return parentCandidate ?: selected
    }

    // Beside its replies, a post with a lead or an author update around it keeps the container that holds them all.
    private fun Element.keepsPostWithReplies(post: Element, scoreOf: (Element) -> ContentScore): Boolean =
        hasCommentArticleChild() && !post.isCommentArticle() && post.hasCompanionContent(scoreOf)

    private fun refineBroadContainerToDirectArticle(
        selected: Candidate,
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
        inCommentSection: (Element) -> Boolean,
    ): Candidate? {
        if (selected.selector !in BROAD_CONTAINER_SELECTORS) return null
        val articles = selected.element.children().filter { it.isArticleElement() }
        val (commentArticles, postArticles) = articles.partition { it.isCommentArticle() }
        // Only set comments aside next to a post: a lone article an opinion section marks "comment" is still the post.
        val directArticles = postArticles.ifEmpty { articles }
        val article = directArticles.singleOrNull()?.takeUnless(inCommentSection) ?: return null
        val selectedScore = scoreOf(selected.element)
        val articleScore = scoreOf(article)
        // Setting replies aside must not also drop content the author placed around the post in the same container.
        val dropsCompanionContent =
            commentArticles.isNotEmpty() && postArticles.isNotEmpty() && article.hasCompanionContent(scoreOf)
        if (articleScore.wordCount < BROAD_REFINEMENT_MIN_WORDS || dropsCompanionContent) return null
        // Reader comments are clutter that removal drops anyway, so they must not make the post look small.
        val commentWords = if (postArticles.isEmpty()) 0 else commentArticles.sumOf { scoreOf(it).wordCount }
        val selectedWordsWithoutComments = (selectedScore.wordCount - commentWords).coerceAtLeast(0)
        if (
            articleScore.total < selectedScore.total * BROAD_REFINEMENT_MIN_SCORE_RATIO &&
            articleScore.wordCount < selectedWordsWithoutComments * BROAD_REFINEMENT_MIN_WORD_RATIO
        ) {
            return null
        }

        return candidates.firstOrNull { it.element === article }
            ?: Candidate(
                element = article,
                selector = if (article.normalName() == "article") "article" else """[role="article"]""",
                score = articleScore.total,
            )
    }

    private fun refineBroadContainerToFocusedDescendant(
        selected: Candidate,
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
    ): Candidate? {
        if (selected.selector !in BROAD_CONTAINER_SELECTORS) return null
        val focusedDescendants = candidates
            .filter { candidate ->
                candidate.element !== selected.element &&
                    candidate.selector in FOCUSED_DESCENDANT_SELECTORS &&
                    candidate.element.isDescendantOf(selected.element) &&
                    scoreOf(candidate.element).wordCount >= BROAD_REFINEMENT_MIN_WORDS
            }
        if (focusedDescendants.size != 1) return null

        return focusedDescendants.single()
    }

    private fun refineBroadContainerToNestedArticle(
        selected: Candidate,
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
    ): Candidate? {
        if (selected.selector !in SEMANTIC_MAIN_SELECTORS || !selected.element.hasSiteNavigationHeader()) return null
        // Direct article children are already handled above, including multi-article listings.
        if (selected.element.children().any { it.normalName() == "article" || it.attr("role") == "article" }) {
            return null
        }
        val article = candidates.singleOrNull { candidate ->
            candidate.selector in ARTICLE_SELECTORS &&
                candidate.element.isDescendantOf(selected.element) &&
                scoreOf(candidate.element).wordCount >= BROAD_REFINEMENT_MIN_WORDS
        } ?: return null
        val selectedScore = scoreOf(selected.element)
        val articleScore = scoreOf(article.element)
        if (
            articleScore.total < selectedScore.total * BROAD_REFINEMENT_MIN_SCORE_RATIO &&
            articleScore.wordCount < selectedScore.wordCount * BROAD_REFINEMENT_MIN_WORD_RATIO
        ) {
            return null
        }
        return article
    }

    // A <main> that frames one article beside a sidebar of teaser cards, each its own short <article>, is the page
    // layout rather than the post. Narrow to the widest wrapper of the article that holds no teaser, so the column's
    // lead image and date stay while the sidebar, its ad slots and the comment widgets around it go.
    private fun refineMainToArticleColumn(selected: Candidate, scoreOf: (Element) -> ContentScore): Candidate? {
        if (selected.selector !in SEMANTIC_MAIN_SELECTORS) return null
        val (posts, teasers) = selected.element.select("article, [role=article]")
            .filterNot { it.isCommentArticle() }
            .partition { scoreOf(it).wordCount >= BROAD_REFINEMENT_MIN_WORDS }
        // A long related-post card is not the post when the story itself lives outside any <article>.
        val mainWords = scoreOf(selected.element).wordCount
        val post = posts.singleOrNull()
            ?.takeIf { teasers.size >= MIN_TEASER_ARTICLES }
            ?.takeIf { scoreOf(it).wordCount >= mainWords * BROAD_REFINEMENT_MIN_WORD_RATIO }
            ?: return null
        // Every wrapper that holds a teaser, collected once so the climb below stays linear in the page size.
        val teaserWrappers = mutableSetOf<Element>()
        teasers.forEach { teaser ->
            var wrapper: Element? = teaser
            while (wrapper != null && wrapper !== selected.element && teaserWrappers.add(wrapper)) {
                wrapper = wrapper.parent()
            }
        }
        // Cards nested inside the post itself are its related links, not a sidebar beside it.
        val column = generateSequence(post) { it.parent() }
            .takeWhile { it !== selected.element && it !in teaserWrappers }
            .lastOrNull() ?: return null
        return Candidate(column, column.cssSelector(), scoreOf(column).total)
    }

    private fun Element.hasOnlyWidgetSiblingsOfLoneArticle(): Boolean {
        val siblings = children().filterNot { it.normalName() == "article" || it.attr("role") == "article" }
        return siblings.none { it.selectFirst(EDITORIAL_SIBLING_SELECTOR) != null } &&
            siblings.sumOf { it.text().joinedWordCount() } < BROAD_REFINEMENT_MIN_WORDS
    }

    private fun Element.hasSiteNavigationHeader(): Boolean = children().any { child ->
        if (child.normalName() != "header" || child.selectFirst("h1") != null) return@any false
        val hasSkipLink = id().isNotBlank() && child.select("a[href]").any { it.attr("href") == "#${id()}" }
        child.selectFirst("nav, [role=navigation]") != null || hasSkipLink
    }

    private fun refineBodyToFocusedCandidate(
        selected: Candidate,
        candidates: List<Candidate>,
        scoreOf: (Element) -> ContentScore,
    ): Candidate? {
        val focusedCandidates = candidates
            .filter { candidate ->
                candidate.element !== selected.element &&
                    candidate.isFocusedContentCandidate() &&
                    candidate.score >= selected.score * BODY_REFINEMENT_MIN_SCORE_RATIO &&
                    scoreOf(candidate.element).wordCount >= BODY_REFINEMENT_MIN_WORDS
            }
        val semanticMainCandidates = candidates
            .filter { candidate ->
                candidate.element !== selected.element &&
                    candidate.selector in SEMANTIC_MAIN_SELECTORS &&
                    scoreOf(candidate.element).wordCount >= BODY_REFINEMENT_MIN_WORDS
            }
        val trustedPostBodies = candidates
            .filter { candidate ->
                candidate.element !== selected.element &&
                    candidate.selector in TRUSTED_BODY_DESCENDANT_SELECTORS &&
                    scoreOf(candidate.element).wordCount >= BROAD_REFINEMENT_MIN_WORDS
            }
        return focusedCandidates.firstOrNull { it.selector in ARTICLE_SELECTORS }
            ?: semanticMainCandidates.firstOrNull()
            ?: trustedPostBodies.singleOrNull()
            ?: focusedCandidates.firstOrNull()
    }

    private fun Candidate.isFocusedContentCandidate(): Boolean = selector in FOCUSED_CONTENT_SELECTORS

    private fun refineBodyToTitledPost(selected: Candidate, scoreOf: (Element) -> ContentScore): Candidate? {
        // Poole/Hyde blogs use a div.post instead of article. Only refine a body fallback
        // when a single substantial post has its own title; keep multi-post listings intact.
        val post = selected.element.select("div.post").singleOrNull() ?: return null
        if (post.children().none { it.normalName() == "h1" && it.hasClass("post-title") }) return null
        val postScore = scoreOf(post)
        if (postScore.wordCount < BODY_REFINEMENT_MIN_WORDS) return null
        if (postScore.total < selected.score * BODY_REFINEMENT_MIN_SCORE_RATIO) return null
        return Candidate(post, "div.post", postScore.total)
    }

    private fun refineBodyToPostContentWrapper(selected: Candidate, scoreOf: (Element) -> ContentScore): Candidate? {
        // The Bialty WordPress plugin wraps the output of the_content in div.bialty-container, so on a theme with
        // no article or content landmark a single substantial wrapper is exactly the post body.
        val wrapper = selected.element.select(POST_CONTENT_WRAPPER_SELECTOR).singleOrNull() ?: return null
        val wrapperScore = scoreOf(wrapper)
        if (wrapperScore.wordCount < BROAD_REFINEMENT_MIN_WORDS) return null
        return Candidate(wrapper, POST_CONTENT_WRAPPER_SELECTOR, wrapperScore.total)
    }

    private fun refineBodyToShortTitledArticle(selected: Candidate, scoreOf: (Element) -> ContentScore): Candidate? {
        // A short post (a title, a sentence and embedded media) scores below the word thresholds above, so the body
        // fallback would return the whole site chrome. A lone <article> that owns the page's h1 is the post.
        if (selected.element.tagName() != "body") return null
        val articles = selected.element.select("article")
        val article = articles.singleOrNull()?.takeIf { it.selectFirst("h1") != null } ?: return null
        val articleScore = scoreOf(article)
        return Candidate(article, "article", articleScore.total)
            .takeIf { articleScore.wordCount >= SHORT_ARTICLE_MIN_WORDS }
    }

    private fun Element.isDescendantOf(ancestor: Element): Boolean = parents().any { it === ancestor }

    // WordPress themes render each reader comment as <article class="comment" id="comment-N"> next to the post's own
    // article. Those are replies to the post, not entries of a listing. Both markers are required: a "comment" class
    // alone also marks opinion columns.
    private fun Element.isCommentArticle(): Boolean = hasClass("comment") && COMMENT_ID_PATTERN.matches(id())

    // A lead figure or introduction before the post, or an author update between the post and its replies.
    private fun Element.hasCompanionContent(scoreOf: (Element) -> ContentScore): Boolean =
        hasCompanionContent(generateSequence(previousElementSibling()) { it.previousElementSibling() }, scoreOf) ||
            hasCompanionContent(
                generateSequence(nextElementSibling()) { it.nextElementSibling() }
                    .takeWhile { !(it.isArticleElement() && it.isCommentArticle()) },
                scoreOf,
            )

    private fun hasCompanionContent(siblings: Sequence<Element>, scoreOf: (Element) -> ContentScore): Boolean {
        var words = 0
        for (sibling in siblings) {
            if (sibling.selectFirstSafe(MEDIA_SELECTOR) != null) return true
            words += scoreOf(sibling).wordCount
            if (words >= COMPANION_MIN_WORDS) return true
        }
        return false
    }

    // Beside reader replies, count every non-reply entry the same way refineBroadContainerToDirectArticle does;
    // without replies keep the original <article>-only count.
    private fun Element.listingEntryCount(): Int = if (hasCommentArticleChild()) {
        children().count { it.isArticleElement() && !it.isCommentArticle() }
    } else {
        children().count { it.tagName() == "article" }
    }

    private fun Element.hasCommentArticleChild(): Boolean =
        children().any { it.isArticleElement() && it.isCommentArticle() }

    private fun Element.isArticleElement(): Boolean =
        normalName() == "article" || attr("role").equals("article", ignoreCase = true)

    // A long reader reply can outscore a short post; while the page has a post article, replies are never the content.
    // Cached per parent: a thread of thousands of sibling replies must not rescan its siblings once per reply.
    private fun List<Candidate>.withoutReplyArticles(): List<Candidate> {
        val parentHoldsPost = mutableMapOf<Element, Boolean>()
        return filterNot { candidate ->
            val reply = (sequenceOf(candidate.element) + candidate.element.parents().asSequence())
                .firstOrNull { it.isArticleElement() && it.isCommentArticle() }
            val parent = reply?.parent()
            parent != null && parentHoldsPost.getOrPut(parent) {
                parent.children().any { it.isArticleElement() && !it.isCommentArticle() }
            }
        }
    }

    // A thread the page marks up as schema.org UserComments or Comment is reader discussion even when it also claims a
    // landmark role (Tom's Hardware Italia puts role="main" on its comment section), so it is never the content.
    private fun Element.isCommentSection(): Boolean =
        attr("itemtype").split(WHITESPACE).any { COMMENT_SECTION_ITEMTYPE_PATTERN.matches(it) }

    private fun detectTableLayout(body: Element, scoreOf: (Element) -> ContentScore): Candidate? {
        val bodyWords = scoreOf(body).wordCount
        if (bodyWords < 15) return null

        return body.select("table")
            .filter { table -> looksLikeLayoutTable(table, scoreOf) }
            .flatMap { table -> table.select("td").map { table to it } }
            .map { (_, cell) ->
                val score = scoreOf(cell)
                cell to score
            }
            .filter { (_, score) ->
                score.wordCount >= 15 && score.wordCount >= bodyWords * 0.35
            }
            .maxByOrNull { (_, score) -> score.total }
            ?.let { (cell, score) ->
                Candidate(
                    element = cell,
                    selector = "table-layout td",
                    score = score.total,
                )
            }
    }

    private fun looksLikeLayoutTable(table: Element, scoreOf: (Element) -> ContentScore): Boolean {
        val width = table.attr("width").filter { it.isDigit() }.toIntOrNull()
        val hints = "${table.id()} ${table.className()}".lowercase()
        return (width != null && width >= 600) ||
            table.attr("align").equals("center", ignoreCase = true) ||
            "content" in hints ||
            "article" in hints ||
            table.hasMultiColumnLayoutRow(scoreOf)
    }

    private fun Element.hasMultiColumnLayoutRow(scoreOf: (Element) -> ContentScore): Boolean =
        directTableRows().any { row ->
            val cells = row.directTableCells()
            cells.size >= 2 &&
                cells.any { scoreOf(it).wordCount >= LAYOUT_CONTENT_CELL_MIN_WORDS } &&
                cells.any { it.isPeripheralLayoutCell(scoreOf) }
        }

    private fun Element.isPeripheralLayoutCell(scoreOf: (Element) -> ContentScore): Boolean {
        val score = scoreOf(this)
        return score.wordCount <= LAYOUT_PERIPHERAL_CELL_MAX_WORDS ||
            score.linkDensity >= LAYOUT_PERIPHERAL_CELL_MIN_LINK_DENSITY ||
            select("img, map, area").isNotEmpty()
    }

    private fun Element.directTableRows(): List<Element> = children().flatMap { child ->
        when (child.normalName()) {
            "tr" -> listOf(child)
            "tbody", "thead", "tfoot" -> child.children().filter { it.normalName() == "tr" }
            else -> emptyList()
        }
    }

    private fun Element.directTableCells(): List<Element> =
        children().filter { it.normalName() == "td" || it.normalName() == "th" }

    private fun refineWithSchemaText(
        document: Document,
        schemaText: String?,
        scoreOf: (Element) -> ContentScore,
    ): Candidate? {
        val needle = schemaText?.normalizeSchemaText()?.takeIf { it.length >= SCHEMA_TEXT_MIN_LENGTH } ?: return null
        val anchors = needle.schemaTextAnchors()
        return document.body()
            .select("article, main, section, div")
            .filter { it.matchesSchemaText(anchors) }
            .minByOrNull { scoreOf(it).wordCount }
            ?.let { element ->
                Candidate(
                    element = element,
                    selector = "schema-text",
                    score = scoreOf(element).total,
                )
            }
    }

    // Matching the full articleBody is implied by matching both anchors, and searching for an
    // arbitrarily long page-supplied needle in every block's text made this phase O(page²).
    private fun Element.matchesSchemaText(anchors: List<String>): Boolean {
        val haystack = text().normalizeSchemaText()
        return anchors.all { haystack.contains(it, ignoreCase = false) }
    }

    private fun String.schemaTextAnchors(): List<String> = when {
        length <= SCHEMA_TEXT_ANCHOR_LENGTH * 2 -> listOf(this)
        else -> listOf(take(SCHEMA_TEXT_ANCHOR_LENGTH), takeLast(SCHEMA_TEXT_ANCHOR_LENGTH))
    }

    private fun String.normalizeSchemaText(): String = normalizeSpace()

    private fun detected(
        element: Element,
        selector: String,
        candidates: List<Candidate>,
        extractorContentSelector: String? = null,
    ): DetectedContent = DetectedContent(
        element = element,
        selectedSelector = selector,
        debug = ContentDetectionDebug(
            selectedSelector = selector,
            extractorContentSelector = extractorContentSelector,
            candidates = candidates.map {
                ContentCandidateDebug(
                    selector = it.selector,
                    score = it.score,
                )
            },
        ),
    )

    private data class Candidate(val element: Element, val selector: String, val score: Double)

    private fun List<Candidate>.distinctByIdentity(): List<Candidate> {
        val seen = mutableSetOf<Element>()
        return filter { seen.add(it.element) }
    }

    private val ARTICLE_SELECTORS = setOf(
        "article",
        """[role="article"]""",
    )

    private val FOCUSED_CONTENT_SELECTORS = ARTICLE_SELECTORS + setOf(
        "#post",
        ".post-content",
        ".post-body",
        ".article-content",
        "#article-content",
        ".article-text",
        ".js-article-content",
        ".entry-content",
        ".markdown-body",
        ".updates-scroll-content",
        "main",
        """[role="main"]""",
        ".article-body",
        "#content",
    )

    private val SEMANTIC_MAIN_SELECTORS = setOf(
        "main",
        """[role="main"]""",
    )

    private val BROAD_CONTAINER_SELECTORS = setOf(
        "body",
        "main",
        """[role="main"]""",
        "#content",
    )

    private val FOCUSED_DESCENDANT_SELECTORS = setOf(
        ".article-text",
        ".js-article-content",
    )

    private val TRUSTED_BODY_DESCENDANT_SELECTORS = setOf(
        ".post-body",
    )

    private val COMMENT_ID_PATTERN = Regex("""(?:div-)?comment-\d+""")
    private val WHITESPACE = Regex("""\s+""")
    private val COMMENT_SECTION_ITEMTYPE_PATTERN =
        Regex("""https?://schema\.org/(?:UserComments|Comment)""", RegexOption.IGNORE_CASE)
    private const val COMPANION_MIN_WORDS = 25
    private const val MIN_TEASER_ARTICLES = 3
    private const val BROAD_REFINEMENT_MIN_SCORE_RATIO = 0.45
    private const val BROAD_REFINEMENT_MIN_WORD_RATIO = 0.35
    private const val BROAD_REFINEMENT_MIN_WORDS = 50
    private const val NO_CONTENT_SELECTOR = "main:empty"
    private val mainLandmarkSelectors = setOf("main", """[role="main"]""")
    private const val FORM_CONTROL_SELECTOR = "form, input, select, textarea"
    private const val POST_CONTENT_WRAPPER_SELECTOR = "div.bialty-container"
    private const val NAVIGATION_SELECTOR = "nav, [role=navigation]"
    private const val NAVIGATION_WIDGET_MIN_LINK_DENSITY = 0.5
    private const val MEDIA_SELECTOR = "video, audio, iframe, img, picture, figure, object, embed"
    private const val EDITORIAL_SIBLING_SELECTOR =
        "$MEDIA_SELECTOR, p, h1, h2, h3, h4, h5, h6, [role=heading], blockquote, ul, ol, table"
    private const val BODY_REFINEMENT_MIN_SCORE_RATIO = 0.55
    private const val BODY_REFINEMENT_MIN_WORDS = 80
    private const val SHORT_ARTICLE_MIN_WORDS = 15
    private const val PREFERRED_SELECTOR_MIN_WORDS = 80
    private const val PREFERRED_SELECTOR_SHORT_MIN_WORDS = 35
    private const val PREFERRED_SELECTOR_MIN_PARAGRAPHS = 2
    private const val PREFERRED_SELECTOR_MAX_LINK_DENSITY = 0.35
    private const val LAYOUT_CONTENT_CELL_MIN_WORDS = 30
    private const val LAYOUT_PERIPHERAL_CELL_MAX_WORDS = 8
    private const val LAYOUT_PERIPHERAL_CELL_MIN_LINK_DENSITY = 0.45
    private const val SCHEMA_TEXT_MIN_LENGTH = 20
    private const val SCHEMA_TEXT_ANCHOR_LENGTH = 120
}
