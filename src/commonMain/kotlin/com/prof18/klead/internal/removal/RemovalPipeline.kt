package com.prof18.klead.internal.removal

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.RemovalRecord
import com.prof18.klead.internal.dom.isAttachedTo
import com.prof18.klead.internal.dom.removeSafely

internal fun recordAndRemove(
    element: Element,
    debug: MutableList<RemovalRecord>,
    step: String,
    selector: String?,
    reason: String,
) {
    recordRemoval(element, debug, step, selector, reason)
    element.removeSafely()
}

internal fun recordRemoval(
    element: Element,
    debug: MutableList<RemovalRecord>,
    step: String,
    selector: String?,
    reason: String,
) {
    if (debug !== DiscardedRemovals) {
        debug += RemovalRecord(
            step = step,
            selector = selector,
            reason = reason,
            preview = element.text().take(100),
        )
    }
}

// Sink used when debug output is disabled: recordAndRemove checks for it by identity and skips
// building the preview text, and any direct appends are dropped, so the pipeline never pays for
// records nobody reads.
internal object DiscardedRemovals : AbstractMutableList<RemovalRecord>() {
    override val size: Int get() = 0
    override fun get(index: Int): RemovalRecord = throw IndexOutOfBoundsException("Discarded removals are empty.")
    override fun set(index: Int, element: RemovalRecord): RemovalRecord = throw IndexOutOfBoundsException("discarded")
    override fun removeAt(index: Int): RemovalRecord = throw IndexOutOfBoundsException("discarded")
    override fun add(index: Int, element: RemovalRecord) = Unit
}

internal data class RemovalPolicy(
    val removeExactSelectors: Boolean = true,
    val removePartialSelectors: Boolean = true,
    val removeHiddenElements: Boolean = true,
    val removeLowScoring: Boolean = true,
    val removeContentPatterns: Boolean = true,
)

internal object RemovalPipeline {
    private data class NestedFooterRemoval(val reason: String, val tableOfContents: Boolean = false)

    fun apply(
        content: Element,
        debug: MutableList<RemovalRecord>,
        metadataImage: String? = null,
        policy: RemovalPolicy = RemovalPolicy(),
        measure: (String, () -> Unit) -> Unit = { _, block -> block() },
        checkCancelled: () -> Unit = {},
    ) {
        if (policy.removeExactSelectors) {
            measure("removeInteractiveQuizBlocks") {
                removeInteractiveQuizBlocks(content, debug, checkCancelled)
            }
        }
        if (policy.removeHiddenElements) {
            measure("removeHiddenElements") {
                removeHiddenElements(content, debug, checkCancelled)
            }
        }
        if (policy.removeExactSelectors) {
            measure("removeExactSelectors") {
                removeExactSelectors(content, debug, checkCancelled)
            }
        }
        if (policy.removePartialSelectors) {
            measure("removePartialSelectors") {
                removePartialSelectors(content, debug, checkCancelled)
            }
        }
        if (policy.removeLowScoring) {
            measure("removeLowScoringBlocks") {
                removeLowScoringBlocks(content, debug, checkCancelled)
            }
        }
        if (policy.removeContentPatterns) {
            measure("removeContentPatterns") {
                removeContentPatterns(content, debug, measure, checkCancelled)
            }
        }
        if (policy.removePartialSelectors) {
            measure("removeIconOnlyLinks") {
                removeIconOnlyLinks(content, debug, checkCancelled)
            }
        }
        measure("imageRemoval") {
            ImageRemovalPipeline.apply(content, metadataImage, debug, ::partialHaystack, checkCancelled)
        }
    }

    private fun removeHiddenElements(content: Element, debug: MutableList<RemovalRecord>, checkCancelled: () -> Unit) {
        HiddenElementRemoval.apply(content, debug, checkCancelled)
    }

    private fun removeInteractiveQuizBlocks(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        val quizContainers = LinkedHashSet<Element>()
        // Many quiz signals share their ancestors; count each candidate's answer controls once.
        val controlCounts = HashMap<Element, Int>()

        fun addNearestQuizContainer(signal: Element) {
            var candidate: Element? = if (signal.normalName() in INTERACTIVE_QUIZ_CONTAINER_TAGS) {
                signal
            } else {
                signal.parent()
            }
            while (candidate != null && candidate !== content) {
                if (candidate.normalName() in INTERACTIVE_QUIZ_CONTAINER_TAGS) {
                    val optionControlCount = controlCounts.getOrPut(candidate) {
                        candidate.select(INTERACTIVE_QUIZ_CONTROL_SELECTOR).size
                    }
                    if (optionControlCount >= MIN_INTERACTIVE_QUIZ_CONTROLS) {
                        quizContainers.add(candidate)
                        return
                    }
                }
                candidate = candidate.parent()
            }
        }

        for (heading in content.select("h1, h2, h3, h4, h5, h6, [role=heading]")) {
            checkCancelled()
            if (INTERACTIVE_QUIZ_PATTERN.containsMatchIn(heading.text())) addNearestQuizContainer(heading)
        }
        // A class or id hint marks the widget element itself, so it must hold the answer controls.
        // Climbing from it would let an empty embed placeholder claim the article body as soon as
        // an unrelated form elsewhere in the body supplies two checkboxes.
        for (element in content.select(INTERACTIVE_QUIZ_CONTAINER_SELECTOR)) {
            checkCancelled()
            if (element === content) continue
            if (
                INTERACTIVE_QUIZ_PATTERN.containsMatchIn(partialHaystack(element)) &&
                element !in quizContainers &&
                controlCounts.getOrPut(element) {
                    element.select(INTERACTIVE_QUIZ_CONTROL_SELECTOR).size
                } >= MIN_INTERACTIVE_QUIZ_CONTROLS
            ) {
                quizContainers.add(element)
            }
        }

        // Work from the leaves upward so a quiz is removed without taking surrounding article
        // prose with an ancestor that merely inherits the same text and controls.
        for (element in quizContainers.sortedByDescending { it.parents().size }) {
            if (!element.isAttachedTo(content) || isProtected(element)) continue
            recordAndRemove(
                element,
                debug,
                "removeInteractiveQuizBlocks",
                null,
                "interactive quiz widget",
            )
        }
    }

    private fun removeExactSelectors(content: Element, debug: MutableList<RemovalRecord>, checkCancelled: () -> Unit) {
        val buckets = EXACT_SELECTOR_INDEX.collect(content)
        val labelsByControlId by lazy { content.select("label[for]").groupBy { it.attr("for") } }
        for (selector in EXACT_SELECTORS) {
            checkCancelled()
            // Filtering at bucket start replicates the per-selector query this replaces: elements
            // detached by earlier selectors disappear, while detachments within this selector's
            // own batch are still processed like the previous query-snapshot was.
            for (element in buckets[selector].orEmpty().filter { it.isAttachedTo(content) }) {
                if (selector in TABLE_OF_CONTENTS_EXACT_SELECTORS) {
                    removeTableOfContentsBlock(element, debug, "removeExactSelectors", selector)
                    continue
                }
                if (selector == SKIP_LINK_SELECTOR && !SKIP_LINK_TEXT_PATTERN.containsMatchIn(element.text().trim())) {
                    continue
                }
                val isRemovableControl = element.isTextOnlyControl() || element.isActionIconControl()
                if (selector == BUTTON_ROLE_SELECTOR && !isRemovableControl) continue
                if (selector in GOOGLE_FOLLOW_LINK_SELECTORS && element.isInsideProseBlock()) continue
                if (selector == "button" || selector == BUTTON_ROLE_SELECTOR) {
                    if (element.isInlineTextButton()) continue
                    // Buttons that wrap media (e.g. image-zoom overlays) — lift the media
                    // out before discarding the button so the image isn't lost with it.
                    element.liftButtonMedia()
                }
                if (isProtected(element) && selector !in PROTECTED_EXACT_SELECTOR_OVERRIDES) continue
                if (selector == "input" && element.isToggleSwitch()) {
                    removeSwitchLabels(element, content, labelsByControlId, debug)
                }
                recordAndRemove(element, debug, "removeExactSelectors", selector, "exact clutter selector")
            }
        }
    }

    // A toggle switch ("Display dialogue text", "Dark mode") flips page state the reader does not have, so
    // its caption would read as a stray line of text once the switch is gone.
    private fun removeSwitchLabels(
        input: Element,
        content: Element,
        labelsByControlId: Map<String, List<Element>>,
        debug: MutableList<RemovalRecord>,
    ) {
        val id = input.id()
        val labels = buildList {
            input.parents().firstOrNull { it.normalName() == "label" }?.let(::add)
            if (id.isNotEmpty()) addAll(labelsByControlId[id].orEmpty())
        }
        labels.distinct()
            .filter { it.isAttachedTo(content) && it.isTextOnlyControl() && !isProtected(it) }
            .forEach { recordAndRemove(it, debug, "removeExactSelectors", "input", "toggle switch label") }
    }

    private fun Element.isToggleSwitch(): Boolean = attr("role").equals("switch", ignoreCase = true)

    private fun removePartialSelectors(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        // Text length of each prose block a link sits in, measured once per pass instead of once per link.
        val blockTextLengths = HashMap<Element, Int>()
        for (element in content.descendantsSnapshot()) {
            checkCancelled()
            if (!element.isAttachedTo(content)) continue
            if (!element.matchesPartialClutter(blockTextLengths)) continue
            val scan = BlockScan(element)
            if (isProtected(element, scan.haystack)) continue
            if (isLikelyProse(scan) && !isStrongRecirculationChrome(scan)) continue
            // The removal shortens every enclosing block's text.
            element.parents().forEach { blockTextLengths.remove(it) }
            recordAndRemove(element, debug, "removePartialSelectors", null, "partial clutter attribute")
        }
    }

    // Runs after the block passes, which recognize share bars and article headers by the share
    // links they still hold; what those passes leave is a bare icon drawn at full width.
    private fun removeIconOnlyLinks(content: Element, debug: MutableList<RemovalRecord>, checkCancelled: () -> Unit) {
        for (link in content.select("a").toList()) {
            checkCancelled()
            if (!link.isAttachedTo(content) || !link.isIconOnlyControl()) continue
            val reason = when {
                link.isShareIntentLink() -> "icon-only share link"

                (!link.hasAttr("href") || link.attr("href").isScriptUrl()) && link.isActionIconControl() ->
                    "icon-only script control"

                else -> continue
            }
            if (isProtected(link)) continue
            recordAndRemove(link, debug, "removeIconOnlyLinks", null, reason)
        }
    }

    private fun removeLowScoringBlocks(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        for (element in content.select("section, aside, div, ul, ol").toList()) {
            checkCancelled()
            // The selection includes the root; removing it would only leave a misleading removal record.
            if (element === content || !element.isAttachedTo(content)) continue
            // Skip elements inside table cells — a cell's content is structural, not a
            // standalone navigation block, and removing it leaves the table malformed.
            // The table itself isn't scored here, so genuine nav tables are unaffected.
            if (element.isInsideTableCell()) continue
            val links = element.select("a")
            val linkCount = links.size
            if (linkCount < 3) continue
            val scan = BlockScan(element)
            if (isProtected(element, scan.haystack) || isLikelyProse(scan)) continue
            if (element.isNestedListContent()) continue
            if (element.isHeadedOutboundLinkList(links)) continue
            if (element.isProseIntroducedList()) continue
            val text = scan.text
            val linkText = links.sumOf { it.text().length }
            val linkDensity = if (text.isBlank()) 0.0 else linkText.toDouble() / text.length
            if (linkDensity > 0.55) {
                recordAndRemove(element, debug, "removeLowScoring", null, "link-heavy low scoring block")
            }
        }
    }

    private fun removeContentPatterns(
        content: Element,
        debug: MutableList<RemovalRecord>,
        measure: (String, () -> Unit) -> Unit,
        checkCancelled: () -> Unit,
    ) {
        measure("removeContentPatterns.openingArticleHeaders") {
            removeOpeningArticleHeaderBlocks(content, debug, checkCancelled)
        }
        measure("removeContentPatterns.recommendationSiblingRuns") {
            removeRecommendationSiblingRuns(content, debug, checkCancelled)
        }
        measure("removeContentPatterns.trailingContentPatterns") {
            TrailingContentPatterns.remove(content, debug, checkCancelled)
        }
        measure("removeContentPatterns.nestedArticleFooterBlocks") {
            removeNestedArticleFooterBlocks(content, debug, checkCancelled)
        }
        measure("removeContentPatterns.trailingChildren") {
            removeTrailingChildPatterns(content, debug, checkCancelled)
        }
    }

    private fun removeTrailingChildPatterns(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        for (element in content.children().toList().asReversed()) {
            checkCancelled()
            val scan = BlockScan(element)
            val text = scan.trimmedText
            if (text.isBlank()) continue
            if (isProtected(element, scan.haystack)) break
            if (SUBSCRIBE_PATTERN.containsMatchIn(text) && text.length < 180) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing subscribe call to action")
                continue
            }
            if (isAuthorFollowBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing author follow links")
                continue
            }
            if (isTrailingRecommendationHeading(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing recommendation heading")
                continue
            }
            if (isTrailingRecommendationBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing recommendation block")
                continue
            }
            if (isTagListBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing tag list")
                continue
            }
            if (isCommentCountBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing comment count")
                continue
            }
            if (isBackToTopBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing back-to-top control")
                continue
            }
            if (isCommentPromptBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing comment prompt")
                continue
            }
            if (isStorySuggestionBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing story suggestion prompt")
                continue
            }
            if (isLocalNewsFollowBlock(scan)) {
                recordAndRemove(element, debug, "removeContentPatterns", null, "trailing local news follow prompt")
                continue
            }
            break
        }
    }

    private fun removeOpeningArticleHeaderBlocks(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        for (article in openingArticleCandidates(content)) {
            checkCancelled()
            val header = article.firstSubstantiveChild() ?: continue
            if (!header.isOpeningArticleHeaderCandidate()) continue
            if (!header.hasOpeningArticleHeaderChromeHint()) continue
            if (!article.hasArticleBodySiblingAfter(header)) continue

            recordAndRemove(header, debug, "removeContentPatterns", null, "opening article header chrome")
        }
    }

    private fun openingArticleCandidates(content: Element): List<Element> {
        // A set keeps the de-duplication linear for pages with many articles.
        val candidates = LinkedHashSet<Element>()
        if (content.normalName() == "article" || content.id().equals("post", ignoreCase = true)) {
            candidates.add(content)
        }
        content.select("article, #post").forEach { candidates.add(it) }

        return candidates.toList()
    }

    private fun removeRecommendationSiblingRuns(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        // Ancestors known to hold too few links, articles and images to be a recommendation block. This pass
        // only removes, so those counts never grow back; without the memo, many headings in one wrapper each
        // re-measured the whole wrapper.
        val tooFewCards = HashSet<Element>()
        for (headingBlock in content.select("h1, h2, h3, h4, h5, h6, div, p, section").toList()) {
            checkCancelled()
            if (headingBlock === content || !headingBlock.isAttachedTo(content)) continue
            if (!isRecommendationSectionHeadingBlock(BlockScan(headingBlock))) continue

            val enclosingBlock = headingBlock.enclosingRecommendationBlock(content, tooFewCards)
            if (enclosingBlock != null) {
                recordAndRemove(
                    enclosingBlock,
                    debug,
                    "removeContentPatterns",
                    null,
                    "recommendation block containing heading",
                )
                continue
            }

            var sibling = headingBlock.nextElementSibling()
            var removedSibling = false
            while (sibling != null && isRecommendationSiblingAfterHeading(BlockScan(sibling))) {
                val next = sibling.nextElementSibling()
                recordAndRemove(
                    sibling,
                    debug,
                    "removeContentPatterns",
                    null,
                    "recommendation card group after heading",
                )
                removedSibling = true
                sibling = next
            }

            recordAndRemove(
                headingBlock,
                debug,
                "removeContentPatterns",
                null,
                if (removedSibling) "recommendation heading with card group" else "orphan recommendation heading",
            )
        }
    }

    private fun Element.enclosingRecommendationBlock(root: Element, tooFewCards: MutableSet<Element>): Element? {
        var current = parent()
        while (current != null && current !== root) {
            if (
                current.isAttachedWrapperStartingWith(this, root, tooFewCards) &&
                current.hasRecommendationCardCounts(tooFewCards) &&
                isTrailingRecommendationBlock(BlockScan(current))
            ) {
                return current
            }
            current = current.parent()
        }
        return null
    }

    // Cheapest checks first: the memo of ancestors with too few cards, then position.
    private fun Element.isAttachedWrapperStartingWith(
        headingBlock: Element,
        root: Element,
        tooFewCards: Set<Element>,
    ): Boolean = this !in tooFewCards && isAttachedTo(root) && startsWithHeadingBlock(headingBlock)

    // The count condition of isTrailingRecommendationBlock, checked first so a failing ancestor is
    // measured once per pass.
    private fun Element.hasRecommendationCardCounts(tooFewCards: MutableSet<Element>): Boolean {
        val enough = select("a").size >= RECOMMENDATION_MIN_LINKS ||
            select("article").size >= RECOMMENDATION_MIN_ARTICLES ||
            select("img, figure, picture").size >= RECOMMENDATION_MIN_IMAGES
        if (!enough) tooFewCards.add(this)
        return enough
    }

    // Indexes the child list and stops at the first element with text, usually the first child: children()
    // and childNodes() copy the whole list, which for every heading in one wrapper was quadratic.
    private fun Element.firstChildElementWithText(): Element? {
        for (index in 0 until childNodeSize()) {
            val child = childNode(index)
            if (child is Element && child.text().trim().isNotBlank()) return child
        }
        return null
    }

    private fun Element.startsWithHeadingBlock(headingBlock: Element): Boolean {
        val firstChild = firstChildElementWithText() ?: return false
        return firstChild === headingBlock || headingBlock.parents().any { it === firstChild }
    }

    private fun Element.firstSubstantiveChild(): Element? = children().firstOrNull { child ->
        child.normalName() !in NON_SUBSTANTIVE_OPENING_TAGS &&
            child.text().isNotBlank()
    }

    private fun Element.hasArticleBodySiblingAfter(header: Element): Boolean {
        var afterHeader = false
        for (child in children()) {
            if (child === header) {
                afterHeader = true
                continue
            }
            if (afterHeader && child.containsArticleBodyHint()) return true
        }
        return false
    }

    private fun Element.containsArticleBodyHint(): Boolean =
        hasArticleBodyHint() || select("*").any { it.hasArticleBodyHint() }

    private fun Element.hasArticleBodyHint(): Boolean {
        val hints = partialHaystack(this)
        return OPENING_ARTICLE_BODY_HINTS.any { it in hints } ||
            classNames().any { it.equals("body", ignoreCase = true) }
    }

    private fun Element.isOpeningArticleHeaderCandidate(): Boolean = normalName() == "header" ||
        classNames().any { it.equals("head", ignoreCase = true) }

    private fun Element.hasOpeningArticleHeaderChromeHint(): Boolean {
        val text = text().trim()
        if (text.isBlank() || text.length > OPENING_ARTICLE_HEADER_MAX_LENGTH) return false
        if (select("p").size > OPENING_ARTICLE_HEADER_MAX_PARAGRAPHS) return false

        val nestedHints = select("*").joinToString(" ") { partialHaystack(it) }
        val hints = "${partialHaystack(this)} $nestedHints"
        return OPENING_ARTICLE_HEADER_HINTS.any { it in hints } ||
            (isOpeningArticleHeaderCandidate() && select("h1, h2").isNotEmpty())
    }

    private fun removeNestedArticleFooterBlocks(
        content: Element,
        debug: MutableList<RemovalRecord>,
        checkCancelled: () -> Unit,
    ) {
        val caps = ChromeBlockCaps.compute(content)
        for (element in content.descendantsWithTagNamesSnapshot(NESTED_ARTICLE_FOOTER_TAGS)) {
            checkCancelled()
            if (!element.isAttachedTo(content)) continue
            if (element.isNestedListContent()) continue
            if (caps.exceeds(element)) continue
            val scan = BlockScan(element)
            if (scan.isPlainParagraphWithoutFooterSignal()) continue
            removeNestedArticleFooterBlock(scan, content, debug)
        }
    }

    private fun removeNestedArticleFooterBlock(scan: BlockScan, content: Element, debug: MutableList<RemovalRecord>) {
        val removal = nestedArticleFooterRemoval(scan, content) ?: return
        val element = scan.element
        if (isProtected(element, scan.haystack)) return

        if (removal.tableOfContents) {
            removeTableOfContentsBlock(element, debug, "removeContentPatterns", null)
        } else {
            recordAndRemove(element, debug, "removeContentPatterns", null, removal.reason)
        }
    }

    private fun nestedArticleFooterRemoval(scan: BlockScan, content: Element): NestedFooterRemoval? = when {
        isOrphanSeparatorBlock(scan) -> {
            NestedFooterRemoval("orphan separator block")
        }

        isTrailingDividerBlock(scan.element, content) -> {
            NestedFooterRemoval("trailing divider")
        }

        isSkeletonRecirculationBlock(scan) -> {
            NestedFooterRemoval("skeleton recirculation block")
        }

        isPostedByBylineBlock(scan) -> {
            NestedFooterRemoval("posted-by byline strip")
        }

        isBreadcrumbBlock(scan) -> {
            NestedFooterRemoval("breadcrumb block")
        }

        isTableOfContentsBlock(scan) -> {
            NestedFooterRemoval("table of contents block", tableOfContents = true)
        }

        isSocialCounterBlock(scan) -> {
            NestedFooterRemoval("social counter block")
        }

        isTrailingRecirculationLinkCluster(scan) -> {
            NestedFooterRemoval("trailing recirculation link cluster")
        }

        isRecommendationSectionHeadingBlock(scan) -> {
            NestedFooterRemoval("orphan recommendation heading")
        }

        isAboutAuthorFooterBlock(scan) -> {
            NestedFooterRemoval("about-author footer block")
        }

        isArticleFooterDetailsBlock(scan) -> {
            NestedFooterRemoval("article details footer block")
        }

        isRelatedTermsBlock(scan) -> {
            NestedFooterRemoval("related terms footer block")
        }

        isTagListBlock(scan) -> {
            NestedFooterRemoval("article footer tag list")
        }

        isCommentCountBlock(scan) -> {
            NestedFooterRemoval("article footer comment count")
        }

        isBackToTopBlock(scan) -> {
            NestedFooterRemoval("article footer back-to-top control")
        }

        isCommentPromptBlock(scan) -> {
            NestedFooterRemoval("article footer comment prompt")
        }

        isReadyForMoreBlock(scan) -> {
            NestedFooterRemoval("article footer subscription call to action")
        }

        isMobileAppPromoBlock(scan) -> {
            NestedFooterRemoval("mobile app promo")
        }

        isNewsletterSignupBlock(scan) -> {
            NestedFooterRemoval("newsletter signup")
        }

        isDonationWidgetBlock(scan) -> {
            NestedFooterRemoval("donation widget")
        }

        isBylineMetadataStrip(scan) -> {
            NestedFooterRemoval("byline metadata strip")
        }

        isArticlePackageBlock(scan) -> {
            NestedFooterRemoval("article package card")
        }

        isInlineAuthorBioBlock(scan) -> {
            NestedFooterRemoval("inline author bio")
        }

        isFollowTopicsBlock(scan) -> {
            NestedFooterRemoval("follow topics prompt")
        }

        isStorySuggestionBlock(scan) -> {
            NestedFooterRemoval("story suggestion prompt")
        }

        isLocalNewsFollowBlock(scan) -> {
            NestedFooterRemoval("local news follow prompt")
        }

        else -> null
    }
}

// A delimited id (e.g. "feedback-form") is substring-matched like the other
// attributes, but a delimiter-less id is usually a content anchor concatenated
// from heading words (e.g. "correlatedvariables", "marketshareanalysis") —
// substring matching would wrongly strip it (hitting "related"/"share"), so it
// must equal a selector token outright.
private fun Element.matchesPartialClutter(blockTextLengths: MutableMap<Element, Int>): Boolean {
    val nonIdHaystack = elementHintHaystack(this, includeId = false)
    val hintMatches = PARTIAL_PATTERNS.any { it in nonIdHaystack }
    if (hintMatches && !(linkTargetIsOnlyClutterHint() && linkHasContentContext(blockTextLengths))) {
        return true
    }

    val id = id().trim().lowercase()
    if (id.isEmpty()) return false
    val idHasDelimiter = id.any { it == ' ' || it == '_' || it == '-' || it == ':' || it == '.' }
    return if (idHasDelimiter) PARTIAL_PATTERNS.any { it in id } else id in PARTIAL_PATTERNS
}

// A link's URL slug (in href, or copied into attributes like data-url) is written from the
// target article's headline, so it says nothing about the link itself
// ("developers-share-the-moment", "radiation-related-cancer").
// It only marks clutter when the link stands alone, like a share button or a list of
// related links; a link inside a sentence, or an item of a list the prose introduces, is part of
// the article.
private fun Element.linkTargetIsOnlyClutterHint(): Boolean {
    if (!hasAttr("href")) return false
    val haystackWithoutUrls = elementHintHaystack(this, includeId = false, includeUrls = false)
    return PARTIAL_PATTERNS.none { it in haystackWithoutUrls }
}

private fun Element.linkHasContentContext(blockTextLengths: MutableMap<Element, Int>): Boolean = isLinkInsideProse(
    blockTextLengths,
) || linksToDocumentFile() || isProseIntroducedListItemLink() || isOrdinaryLinkListItem()

// One entry of a list of article links ("de-geomanteia-caput-draconis-...-share-in-an-adventure")
// is not a share button when the other entries' slugs carry no clutter word.
private fun Element.isOrdinaryLinkListItem(): Boolean {
    if (normalName() != "a") return false
    val item = parent()?.takeIf { it.normalName() == "li" } ?: return false
    val siblingLinks = item.parent()?.children().orEmpty()
        .filter { it !== item }
        .mapNotNull { sibling -> sibling.children().singleOrNull { it.normalName() == "a" && it.hasAttr("href") } }
    if (siblingLinks.size < MIN_ORDINARY_LINK_LIST_SIBLINGS) return false
    val hintedSiblings = siblingLinks.count { link ->
        val href = link.attr("href").lowercase()
        PARTIAL_PATTERNS.any { it in href }
    }
    return hintedSiblings * 2 < siblingLinks.size
}

private fun Element.isProseIntroducedListItemLink(): Boolean {
    if (normalName() != "a") return false
    val item = parent()?.takeIf { it.normalName() == "li" } ?: return false
    return item.parent()?.isProseIntroducedList() == true
}

private fun Element.isLinkInsideProse(blockTextLengths: MutableMap<Element, Int>): Boolean {
    if (normalName() != "a") return false
    val block = parents().firstOrNull { it.normalName() in PROSE_LINK_BLOCK_TAGS } ?: return false
    val surroundingText = blockTextLengths.getOrPut(block) { block.text().length } - text().length
    return surroundingText >= MIN_PROSE_TEXT_AROUND_LINK
}

// A download like ".../Advertisement2_October_2026.pdf" is the article's source document,
// never a share button or an ad, whatever words its file name carries.
private fun Element.linksToDocumentFile(): Boolean {
    if (normalName() != "a") return false
    val path = attr("href").substringBefore('#').substringBefore('?').lowercase()
    return DOCUMENT_FILE_EXTENSIONS.any { path.endsWith(it) }
}

// An article's own "Essential links" or "Sources" section: a list right under a heading,
// each item a single descriptive link, pointing at several different sites. Navigation
// menus and related-article lists link back to the publisher's own pages instead.
private fun Element.isHeadedOutboundLinkList(links: List<Element>): Boolean {
    if (normalName() != "ul" && normalName() != "ol") return false
    val heading = previousElementSibling()
    val underArticleHeading = heading != null &&
        heading.normalName() in OUTBOUND_LIST_HEADING_TAGS &&
        !RECOMMENDATION_HEADING_PATTERN.containsMatchIn(heading.text())
    val items = children()
    val singleDescriptiveLinks = items.size == links.size && items.all { item ->
        item.normalName() == "li" &&
            item.select("a").size == 1 &&
            item.text().wordCount() >= MIN_OUTBOUND_LINK_WORDS
    }
    if (!underArticleHeading || !singleDescriptiveLinks) return false
    val hosts = links.mapNotNullTo(mutableSetOf()) { link ->
        ABSOLUTE_LINK_HOST.find(link.attr("href"))?.groupValues?.get(1)?.lowercase()?.removePrefix("www.")
    }
    return hosts.size >= MIN_OUTBOUND_LINK_HOSTS
}

// A list announced by a body paragraph ending in a colon and followed by more prose is part of
// the article (for example a recap linking to a series), not a navigation block.
private fun Element.isProseIntroducedList(): Boolean {
    if (normalName() != "ul" && normalName() != "ol") return false
    val intro = previousElementSibling()
    val next = nextElementSibling()
    if (intro == null || next == null) return false
    return children().all { it.normalName() == "li" } &&
        intro.isListIntroParagraph() &&
        next.normalName() == "p" &&
        next.text().wordCount() >= MIN_LIST_INTRO_WORDS
}

private fun Element.isListIntroParagraph(): Boolean {
    if (normalName() != "p" || select("a").isNotEmpty()) return false
    val text = text().trim()
    return (text.endsWith(':') || text.endsWith('：')) &&
        text.wordCount() >= MIN_LIST_INTRO_WORDS &&
        !RECOMMENDATION_HEADING_PATTERN.containsMatchIn(text)
}

private val DOCUMENT_FILE_EXTENSIONS = listOf(".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".odt")
private val OUTBOUND_LIST_HEADING_TAGS = setOf("h2", "h3", "h4", "h5", "h6")
private val ABSOLUTE_LINK_HOST = Regex("""^https?://([^/:?#]+)""", RegexOption.IGNORE_CASE)
private const val MIN_OUTBOUND_LINK_WORDS = 3
private const val MIN_OUTBOUND_LINK_HOSTS = 3
private const val MIN_LIST_INTRO_WORDS = 3
private const val MIN_ORDINARY_LINK_LIST_SIBLINGS = 3

private val GOOGLE_FOLLOW_LINK_SELECTORS = setOf(PREFERRED_SOURCE_LINK_SELECTOR, GOOGLE_NEWS_FOLLOW_LINK_SELECTOR)

private val PROSE_LINK_BLOCK_TAGS = setOf("p", "li", "blockquote", "dd", "figcaption")
private const val MIN_PROSE_TEXT_AROUND_LINK = 20

private fun Element.isInsideTableCell(): Boolean = parents().any { it.normalName() == "td" || it.normalName() == "th" }

private fun Element.isInlineTextButton(): Boolean {
    if (normalName() != "button" && attr("role") != "button") return false
    if (parents().none { it.normalName() in INLINE_BUTTON_CONTEXTS }) return false
    if (text().trim().isBlank()) return false
    if (select("svg, img, picture, iframe, input, select, textarea").isNotEmpty()) return false
    return true
}

// Role-button wrappers often hold an image or a whole card (lightboxes, Medium images), so only
// short label-like controls are removed.
private fun Element.isTextOnlyControl(): Boolean {
    val text = text().trim()
    if (text.isBlank() || text.length > MAX_TEXT_CONTROL_LENGTH) return false
    return select("img, picture, video, audio, iframe, figure, p, h1, h2, h3, h4, h5, h6").isEmpty()
}

private const val MAX_TEXT_CONTROL_LENGTH = 40

// A label-less control drawn only with an inline SVG icon ("Copy link", "Print") does nothing in a
// reader, and its icon, drawn without the page's CSS, fills the whole width.
private fun Element.isIconOnlyControl(): Boolean = text().isBlank() &&
    selectFirst("svg") != null &&
    select("img, picture, video, audio, iframe, figure, canvas").isEmpty()

// A label-less SVG may also be a chart behind a lightbox, so a control is only dropped when its
// labels or classes name an action.
private fun Element.isActionIconControl(): Boolean = isIconOnlyControl() &&
    (sequenceOf(this) + select("svg")).any { element ->
        ACTION_ICON_HINT_PATTERN.containsMatchIn(elementHintHaystack(element, includeUrls = false))
    }

private val ACTION_ICON_HINT_PATTERN = Regex(
    """\b(?:copy|clipboard|link|share|print|bookmark|email|mail|social|tweet|whatsapp|facebook|telegram|linkedin|reddit|pinterest)\b""",
)

// A link without a target, or with a script one ("Copy link"), goes nowhere outside the page.
private fun String.isScriptUrl(): Boolean = trim().startsWith("javascript:", ignoreCase = true)

// Share buttons whose endpoint carries no "share" word: WhatsApp's send, X's tweet intent,
// Telegram, Reddit and Pinterest.
private fun Element.isShareIntentLink(): Boolean = SHARE_INTENT_URL_PATTERN.containsMatchIn(attr("href"))

private val SHARE_INTENT_URL_PATTERN = Regex(
    """^(?:https?://)?(?:[a-z0-9-]+\.)?(?:whatsapp\.com/send|wa\.me/\?text=|(?:twitter|x)\.com/intent/(?:tweet|post)|""" +
        """(?:t|telegram)\.me/share|reddit\.com/submit|pinterest\.[a-z.]+/pin/create)|^whatsapp://send""",
    RegexOption.IGNORE_CASE,
)

private fun Element.isInsideProseBlock(): Boolean = parents().any { it.normalName() in PROSE_LINK_BLOCK_TAGS }

private val INLINE_BUTTON_CONTEXTS =
    setOf("p", "li", "td", "th", "span", "h1", "h2", "h3", "h4", "h5", "h6")

// Move an element's media descendants (img/picture/video) to just before it, so a
// wrapper that is about to be removed doesn't take the media with it. Nested media
// (e.g. an <img> inside a <picture>) is skipped — only the outermost is lifted.
private fun Element.liftButtonMedia() {
    val media = select("img, picture, video")
    if (media.isEmpty()) return
    val mediaSet = media.toSet()
    val lifted = media.filter { item -> item.parents().none { it in mediaSet } }
    parent()?.insertChildren(siblingIndex(), lifted)
}
