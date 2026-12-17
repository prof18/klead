package com.prof18.klead.internal.standardize

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode
import com.fleeksoft.ksoup.select.QueryParser
import com.prof18.klead.internal.dom.removeAllBatched

// Removes standalone metadata chrome — bare dates, read times, "By" labels, timezone widgets,
// live-update labels, edge dividers — and trailing boilerplate sections like "See also".
internal object HtmlChromeNormalizer {
    fun removeMetadataChrome(content: Element) {
        removeStandaloneTimeChrome(content)
        removeStandaloneDateHeadings(content)
        removeLeadingMetadataChrome(content)
        removeStandaloneLiveUpdateLabels(content)
        removeEdgeDividers(content)
    }

    // Sites label external links for screen readers ("Opens in a new window") and hide the label with CSS, so
    // without their stylesheet it reads as part of the link. A link with nothing but the label keeps it.
    fun removeNewWindowLabels(content: Element) {
        val labels = content.select("a[href]").flatMap { link ->
            val spans = link.select("span").filter { it.isNewWindowLabel() }
            if (spans.isEmpty() || link.isNewWindowLabel()) emptyList() else spans
        }
        removeAllBatched(labels)
    }

    private fun Element.isNewWindowLabel(): Boolean =
        NEW_WINDOW_LABEL_PATTERN.matches(text().trim()) && selectFirst("img, picture") == null

    fun removeTrailingSectionHeadings(content: Element) {
        val tails = TrailingSiblingSummaries()
        content.select(HEADING_TAG_SELECTOR).forEach { heading ->
            val text = heading.text().trim()
            if (!TRAILING_REMOVABLE_SECTION_HEADING.matches(text)) return@forEach
            val tail = tails.after(heading)
            if (text.equals(FURTHER_READING_HEADING, ignoreCase = true)) {
                if (tail?.let { !it.hasKeptHeading } ?: heading.isTrailingRemovableSection()) {
                    heading.removeTrailingRemovableSection()
                }
            } else if (!(tail?.hasSubstantiveContent ?: heading.hasSubstantiveTail())) {
                heading.remove()
            }
        }
    }

    // Removes dividers that end the document, and a final heading followed by an empty block (an empty section,
    // list or form): the title of a reactions or comments widget whose body was removed as clutter. A final
    // heading with nothing after it, or only a line break, is kept, and so is a document that is all tail.
    // One backward pass over the trailing nodes, stopping at the first text or media.
    fun removeEmptyDocumentTail(content: Element) {
        val removed = mutableListOf<Element>()
        if (content.collectEmptyTail(removed, followedByEmptyBlock = false)) return
        removeAllBatched(removed)
    }

    // Collects the removable tail of this element, from the end; true when nothing in it is content.
    private fun Element.collectEmptyTail(removed: MutableList<Element>, followedByEmptyBlock: Boolean): Boolean {
        var afterEmptyBlock = followedByEmptyBlock
        for (node in childNodes().asReversed()) {
            when {
                node is TextNode -> if (!node.isBlank()) return false

                node !is Element -> Unit

                node.normalName() == "hr" -> removed.add(node)

                node.normalName() in TAIL_CONTAINER_TAGS -> {
                    if (!node.collectEmptyTail(removed, afterEmptyBlock)) return false
                    afterEmptyBlock = true
                }

                !node.hasTailContent() -> if (node.normalName() in EMPTY_BLOCK_TAGS) afterEmptyBlock = true

                node.isHeading() && afterEmptyBlock && !node.hasTailMedia() -> removed.add(node)

                else -> return false
            }
        }
        return true
    }

    private fun Element.hasTailContent(): Boolean = text().isNotBlank() || hasTailMedia()

    private fun Element.hasTailMedia(): Boolean = selectFirst(TAIL_MEDIA_SELECTOR) != null

    // What follows each child of a parent, from one backward pass per parent: scanning the following
    // siblings once per heading was quadratic for pages with many trailing-section headings.
    // Summaries are taken before any removal. Removing a trailing-section heading cannot change another
    // heading's answer (both checks skip such headings), and removing a whole section only happens when
    // no kept heading follows, so later headings in that run are never asked.
    private class TrailingSiblingSummaries {
        private val byParent = HashMap<Element, Map<Element, TrailingSummary>>()

        fun after(element: Element): TrailingSummary? {
            val parent = element.parent() ?: return null
            return byParent.getOrPut(parent) { summarize(parent) }[element]
        }

        private fun summarize(parent: Element): Map<Element, TrailingSummary> {
            val summaries = HashMap<Element, TrailingSummary>()
            var hasSubstantiveContent = false
            var hasKeptHeading = false
            for (child in parent.children().asReversed()) {
                summaries[child] = TrailingSummary(hasSubstantiveContent, hasKeptHeading)
                val text = child.text().trim()
                val isRemovableHeading = child.isHeading() && TRAILING_REMOVABLE_SECTION_HEADING.matches(text)
                if (text.isNotBlank() && !child.hasAttr("data-footnotes") && !isRemovableHeading) {
                    hasSubstantiveContent = true
                }
                if (text.isNotBlank() && child.isHeading() && !isRemovableHeading) hasKeptHeading = true
            }
            return summaries
        }
    }

    private data class TrailingSummary(val hasSubstantiveContent: Boolean, val hasKeptHeading: Boolean)

    private fun removeStandaloneTimeChrome(content: Element) {
        removeEdgeChrome(content, fromStart = true)
        removeEdgeChrome(content, fromStart = false)
        content.select("span, p, div").forEach { element ->
            if (element.isStandaloneDateReadTimeTextChrome()) {
                element.remove()
            }
        }
    }

    private fun removeStandaloneDateHeadings(content: Element) {
        content.select(HEADING_TAG_SELECTOR).forEach { heading ->
            if (heading.isStandaloneDateHeading()) {
                heading.remove()
            }
        }
    }

    // Each verdict depends only on the child itself, so the edge run is found on one snapshot and removed
    // with one rebuild: copying children() and removing one child per iteration was quadratic.
    private fun removeEdgeChrome(content: Element, fromStart: Boolean) {
        val children = content.children().toList()
        val edge = if (fromStart) {
            children.takeWhile { it.isStandaloneTimeChrome() }
        } else {
            children.takeLastWhile { it.isStandaloneTimeChrome() }
        }
        removeAllBatched(edge)
    }

    private fun removeEdgeDividers(content: Element) {
        val children = content.children().toList()
        val leading = children.takeWhile { it.normalName() == "hr" }
        val trailing = children.drop(leading.size).takeLastWhile { it.normalName() == "hr" }
        removeAllBatched(leading + trailing)
    }

    private fun removeLeadingMetadataChrome(content: Element) {
        trimLeadingMetadataChrome(content)
        content.select("article, main, section, header, div").forEach(::trimLeadingMetadataChrome)
    }

    // Leading chrome is removed only while substantive content follows it. Locating the last substantive
    // child once is equivalent to re-checking the remaining children after every removal, without the O(n²).
    private fun trimLeadingMetadataChrome(container: Element) {
        val children = container.children().toList()
        if (children.firstOrNull()?.isLeadingMetadataChromeBlock() != true) return
        val lastSubstantive = children.indexOfLast { it.hasSubstantiveContentBlock() }
        for ((index, child) in children.withIndex()) {
            if (index >= lastSubstantive || !child.isLeadingMetadataChromeBlock()) return
            child.remove()
        }
    }

    private fun removeStandaloneLiveUpdateLabels(content: Element) {
        content.select("div, span, p").forEach { element ->
            if (element.isStandaloneLiveUpdateLabel()) {
                element.remove()
            }
        }
    }

    private fun Element.isStandaloneTimeChrome(): Boolean {
        val text = text().trim()
        if (text.isBlank() || text.length > HEADING_CHROME_MAX_LENGTH) return false
        if (select("time, relative-time, [datetime]").isEmpty()) return false
        if (selectFirst(NON_CHROME_CONTENT_EVALUATOR) != null) return false
        return text.isMetadataChromeText() || DAY_MONTH_ENGLISH_DATE_PATTERN.matches(text)
    }

    private fun Element.isStandaloneDateReadTimeTextChrome(): Boolean {
        val text = text().trim()
        if (text.isBlank() || text.length > HEADING_CHROME_MAX_LENGTH) return false
        if (selectFirst(NON_CHROME_CONTENT_EVALUATOR) != null) return false
        if (children().any { it.text().trim() != text }) return false
        return DATE_TEXT_PATTERN.containsMatchIn(text) && READ_TIME_PATTERN.containsMatchIn(text)
    }

    private fun Element.isStandaloneDateHeading(): Boolean {
        if (!normalName().matches(HEADING_TAG_PATTERN)) return false
        if (selectFirst(NON_CHROME_CONTENT_EVALUATOR) != null) return false
        return FULL_DATE_HEADING_PATTERN.matches(text().trim())
    }

    private fun Element.isStandaloneLiveUpdateLabel(): Boolean {
        if (!text().trim().equals("Pinned", ignoreCase = true)) return false
        if (select("svg").isEmpty()) return false
        return parents().any { it.attr("role") == "feed" || it.attr("role") == "article" }
    }

    private fun Element.isLeadingMetadataChromeBlock(): Boolean {
        if (isLeadingFrontMatterMetadataBlock() || isLeadingTimeZoneWidget() || isLeadingByLabelBeforeDate()) {
            return true
        }
        val text = text().trim()
        if (text.isBlank() || text.length > HEADING_CHROME_MAX_LENGTH) return false
        if (hasBlockContentDescendant()) return false
        return hasMetadataChromeHint() &&
            (
                text.isMetadataChromeText() ||
                    select("a[rel=author], a[href*=author]").isNotEmpty()
            )
    }

    private fun Element.isLeadingByLabelBeforeDate(): Boolean {
        if (!text().trim().equals("By", ignoreCase = true)) return false
        if (selectFirst(NON_CHROME_CONTENT_EVALUATOR) != null) return false
        val nextText = nextElementSibling()?.text()?.trim().orEmpty()
        return nextText.length <= HEADING_CHROME_MAX_LENGTH && DATE_TEXT_PATTERN.containsMatchIn(nextText)
    }

    private fun Element.isLeadingFrontMatterMetadataBlock(): Boolean {
        val text = text().trim()
        if (text.isBlank()) return false
        if (!hasFrontMatterHint()) return false
        return select("a[rel=author], address, time, [datetime], hr, [class*=author], [class*=date], [class*=bio]")
            .isNotEmpty()
    }

    private fun Element.isLeadingTimeZoneWidget(): Boolean {
        if (!hasTimeZoneHint()) return false
        val text = text().trim()
        if (text.isBlank()) return false
        return text.contains("current time", ignoreCase = true) || CLOCK_TIME_PATTERN.containsMatchIn(text)
    }

    private fun Element.hasSubstantiveContentBlock(): Boolean {
        if (text().isBlank()) return false
        if (normalName() == "hr" || hasAttr("data-footnotes")) return false
        if (isLeadingMetadataChromeBlock()) return false
        return true
    }

    private fun Element.isHeading(): Boolean = normalName().matches(HEADING_TAG_PATTERN)

    private fun Element.hasSubstantiveTail(): Boolean {
        var sibling = nextElementSibling()
        while (sibling != null) {
            val text = sibling.text().trim()
            if (text.isBlank() || sibling.hasAttr("data-footnotes")) {
                sibling = sibling.nextElementSibling()
                continue
            }
            if (sibling.isHeading() && TRAILING_REMOVABLE_SECTION_HEADING.matches(text)) {
                sibling = sibling.nextElementSibling()
                continue
            }
            return true
        }
        return false
    }

    private fun Element.isTrailingRemovableSection(): Boolean {
        var sibling = nextElementSibling()
        while (sibling != null) {
            val text = sibling.text().trim()
            if (text.isNotBlank() && sibling.isHeading() && !TRAILING_REMOVABLE_SECTION_HEADING.matches(text)) {
                return false
            }
            sibling = sibling.nextElementSibling()
        }
        return true
    }

    private fun Element.removeTrailingRemovableSection() {
        // Collected first and removed with one rebuild: removing one sibling at a time reindexed the parent.
        val removed = mutableListOf(this)
        var sibling = nextElementSibling()
        while (sibling != null) {
            val text = sibling.text().trim()
            if (sibling.hasAttr("data-footnotes")) break
            if (text.isNotBlank() && sibling.isHeading() && !TRAILING_REMOVABLE_SECTION_HEADING.matches(text)) break
            removed.add(sibling)
            sibling = sibling.nextElementSibling()
        }
        removeAllBatched(removed)
    }

    private fun Element.hasFrontMatterHint(): Boolean {
        val haystack = componentHintHaystack()
            .replace("-", "")
            .replace("_", "")
        return "frontmatter" in haystack
    }

    private fun Element.hasTimeZoneHint(): Boolean {
        val haystack = componentHintHaystack()
            .replace("-", "")
            .replace("_", "")
        return "timezone" in haystack
    }

    private val DAY_MONTH_ENGLISH_DATE_PATTERN = Regex(
        """\d{1,2}\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\.?,?\s+\d{4}""",
        RegexOption.IGNORE_CASE,
    )
    private val CLOCK_TIME_PATTERN = Regex("""\b\d{1,2}:\d{2}\s*(?:a\.m\.|p\.m\.|am|pm)?\b""", RegexOption.IGNORE_CASE)
    private val FULL_DATE_HEADING_PATTERN = Regex(
        """(?:mon|tues|wednes|thurs|fri|satur|sun)day,\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\.?\s+\d{1,2},\s+\d{4}""",
        RegexOption.IGNORE_CASE,
    )
    private val NEW_WINDOW_LABEL_PATTERN =
        Regex("""[(\[]?opens (?:in )?(?:a )?new (?:window|tab)[)\]]?""", RegexOption.IGNORE_CASE)
    private val TRAILING_REMOVABLE_SECTION_HEADING = Regex("""(?i)^(further reading|next steps|see also|references)$""")
    private const val FURTHER_READING_HEADING = "Further Reading"
    private val TAIL_CONTAINER_TAGS = setOf("article", "main", "section", "div", "body")

    // Empty elements that read as a stripped widget body; empty inline elements and line breaks do not.
    private val EMPTY_BLOCK_TAGS = setOf("aside", "nav", "form", "footer", "header", "ul", "ol", "figure", "p", "table")
    private const val TAIL_MEDIA_SELECTOR = "img, picture, video, audio, iframe, svg, math, canvas, object, embed"

    // Checked for every short span, p, div and heading; parse once and stop at the first match.
    // Tag and attribute evaluators keep no per-match state, so sharing one instance is safe.
    private val NON_CHROME_CONTENT_EVALUATOR =
        QueryParser.parse("a[href], img, picture, figure, pre, code, table, blockquote, iframe")
}
