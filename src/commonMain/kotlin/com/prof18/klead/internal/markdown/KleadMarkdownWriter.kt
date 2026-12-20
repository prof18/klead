package com.prof18.klead.internal.markdown

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode
import com.fleeksoft.ksoup.select.QueryParser
import com.prof18.klead.internal.dom.deepCopy
import com.prof18.klead.internal.dom.isDangerousUrl
import com.prof18.klead.internal.dom.resolveUrl

internal object KleadMarkdownWriter {
    fun write(root: Element, baseUrl: String, checkCancelled: () -> Unit = {}): String {
        val renderer = Renderer(baseUrl, checkCancelled)
        return renderer.write(root)
    }
}

private class Renderer(private val baseUrl: String, private val checkCancelled: () -> Unit) {
    private val footnotes = linkedMapOf<String, String>()
    private val footnoteTargets = mutableMapOf<String, String>()
    private var footnoteHeading: String? = null

    // Blank wrappers fall back to inline rendering, which renders block-flow children again. Without
    // remembering blank subtrees, chains of empty wrappers (<aside>, <p>&nbsp;</p>) cost exponential time.
    private val blankChildBlocks = HashSet<Pair<Element, Int>>()

    // List items and table cells render their blocks as inline flow, where tags cannot sit on their own lines.
    private var insideInlineFlow = false

    // Captions of imageless figures, rendered in place among the figure's blocks instead of after an image.
    private val textFigureCaptions = HashSet<Element>()

    fun write(root: Element): String {
        collectFootnotes(root)
        val body = renderBlocks(root.childNodes(), listDepth = 0)
        val withFootnotes = if (footnotes.isEmpty()) {
            body
        } else {
            val definitions = footnotes.entries.joinToString("\n\n") { (id, text) -> "[^$id]: $text" }
            body + "\n\n" + listOfNotNull(footnoteHeading, definitions).joinToString("\n\n")
        }
        return postProcessMarkdown(withFootnotes)
    }

    private fun renderBlocks(nodes: List<Node>, listDepth: Int): String {
        checkCancelled()
        val blocks = mutableListOf<PendingBlock>()
        val inlineNodes = mutableListOf<Node>()
        var nextNonBlankIndex = 0

        fun nextNonBlankNodeAfter(index: Int): Node? {
            if (nextNonBlankIndex <= index) nextNonBlankIndex = index + 1
            while (nextNonBlankIndex < nodes.size) {
                val candidate = nodes[nextNonBlankIndex]
                if (candidate !is TextNode || candidate.text().isNotBlank()) return candidate
                nextNonBlankIndex += 1
            }
            return null
        }

        fun addBlock(markdown: String, standaloneImage: Boolean, codeBlock: Boolean, listBlock: Boolean) {
            if (markdown.isBlank()) return
            val previous = blocks.lastOrNull()
            if (standaloneImage && previous?.standaloneImage == true) {
                previous.parts.add(markdown)
            } else {
                blocks += PendingBlock(mutableListOf(markdown), standaloneImage, codeBlock, listBlock)
            }
        }

        fun flushInlineNodes() {
            if (inlineNodes.isEmpty()) return
            val hasPreviousBlock = blocks.isNotEmpty()
            val text = renderInlineNodes(inlineNodes, inLink = false)
                .trimInlineBlock(preserveLeadingHardBreaks = hasPreviousBlock)
            // Blocks nested in an inline wrapper are already written as Markdown, with their own prose escaped.
            val wrapsBlocks = inlineNodes.any { it is Element && it.selectFirst(blockFlowSelector) != null }
            val isPreformatted = (inlineNodes.first().parent() as? Element)?.closest("pre") != null
            addBlock(
                markdown = if (wrapsBlocks || isPreformatted) text else text.escapeParagraphLineStarts(),
                standaloneImage = false,
                codeBlock = false,
                listBlock = false,
            )
            inlineNodes.clear()
        }

        nodes.forEachIndexed { index, node ->
            if (node is TextNode && node.text().isBlank()) {
                if (inlineNodes.isNotEmpty() && nextNonBlankNodeAfter(index)?.isInlineFlowNode() == true) {
                    inlineNodes += TextNode(" ")
                }
                return@forEachIndexed
            }
            if (node.isInlineFlowNode()) {
                inlineNodes += node
                return@forEachIndexed
            }
            flushInlineNodes()
            val markdown = renderBlock(node, listDepth).takeIf(String::isNotBlank) ?: return@forEachIndexed
            addBlock(
                markdown = markdown,
                standaloneImage = node.isStandaloneImageBlock(),
                codeBlock = node.isCodeBlock(),
                listBlock = node.isListBlock(),
            )
        }
        flushInlineNodes()
        return blocks.map { it.toRenderedBlock() }.joinToStringWithSeparators()
    }

    // Runs of standalone images merge into one block; joining the parts once avoids rebuilding the
    // block's string for every image, which was quadratic for pages with thousands of images.
    private class PendingBlock(
        val parts: MutableList<String>,
        val standaloneImage: Boolean,
        val codeBlock: Boolean,
        val listBlock: Boolean,
    ) {
        fun toRenderedBlock() = RenderedBlock(parts.joinToString(" "), standaloneImage, codeBlock, listBlock)
    }

    private fun renderBlock(node: Node, listDepth: Int): String = when (node) {
        is TextNode -> escapeInline(node.text()).trim()
        is Element -> renderElementBlock(node, listDepth)
        else -> ""
    }

    private fun renderElementBlock(element: Element, listDepth: Int): String {
        if (element.hasClass("callout") || element.hasAttr("data-callout")) {
            return renderCallout(element, listDepth)
        }

        return when (element.normalName()) {
            "strong", "b", "em", "i", "del", "s", "sub", "sup", "mark", "ins", "small", "math" -> {
                renderInlineElement(element, inLink = false).trim()
            }

            "code", "pre" -> renderPreformattedBlock(element)

            "span" -> {
                if (element.attr("data-as") == "p") {
                    // A span that wraps real blocks renders them as blocks, so their markers stay and its prose is escaped.
                    if (element.selectFirst(NESTED_BLOCK_SELECTOR) == null) {
                        renderInline(element).trim().escapeParagraphLineStarts()
                    } else {
                        renderChildBlocks(element, listDepth)
                    }
                } else {
                    renderChildBlocks(element, listDepth).ifBlank { renderInline(element).trim() }
                }
            }

            "h1", "h2", "h3", "h4", "h5", "h6" -> {
                val level = element.normalName().removePrefix("h").toInt()
                val text = renderInline(element).trim()
                if (text.isBlank()) "" else "${"#".repeat(level)} $text"
            }

            "p" -> renderInline(element).trimInlineBlock().escapeParagraphLineStarts()

            "a" -> renderLinkedImage(element, baseUrl)
                ?: renderLinkedHeadingBlock(element, listDepth)
                ?: renderInline(element).trimInlineBlock()

            "blockquote" -> blockquote(renderChildBlocks(element, listDepth))

            "details" -> renderDetails(element, listDepth)

            "ul" -> renderList(element, ordered = false, listDepth = listDepth)

            "ol" -> renderList(element, ordered = true, listDepth = listDepth)

            "li" -> renderInline(element).trimInlineBlock()

            "hr" -> "---"

            "img" -> renderImage(element, baseUrl)

            "picture" -> element.select("img").firstOrNull()?.let { renderImage(it, baseUrl) }.orEmpty()

            "figure" -> renderFigure(element, listDepth)

            "figcaption" if element in textFigureCaptions -> renderFigcaption(element)

            "table" -> renderTable(element)

            "iframe" -> renderEmbeddedMedia(element, baseUrl)

            "svg" -> renderSvg(element)

            "section", "div", "article", "main" -> renderContainerBlock(element, listDepth)

            else -> renderChildBlocks(element, listDepth).ifBlank { renderInline(element).trimInlineBlock() }
        }
    }

    private fun renderDetails(element: Element, listDepth: Int): String {
        val summary = element.children().firstOrNull { it.normalName() == "summary" }
        // Markdown is not parsed inside <summary>, so an image there would be lost.
        if (insideInlineFlow || summary?.selectFirst("img") != null) return renderChildBlocks(element, listDepth)
        val body = renderBlocks(element.childNodes().filter { it !== summary }, listDepth)
        if (body.isBlank()) return renderChildBlocks(element, listDepth)
        return detailsBlock(summary = summary?.text().orEmpty(), body = body, open = element.hasAttr("open"))
    }

    private fun renderPreformattedBlock(element: Element): String =
        if (element.normalName() == "pre" || element.isBlockCodeElement()) {
            renderCodeBlock(element)
        } else {
            renderInlineElement(element, inLink = false).trim()
        }

    private fun renderContainerBlock(element: Element, listDepth: Int): String =
        if (element.hasAttr("data-klead-blank-spacer")) {
            PRESERVED_BLANK_SPACER
        } else if (element.normalName() == "section" && element.hasAttr("data-footnotes")) {
            ""
        } else {
            renderChildBlocks(element, listDepth)
        }

    private fun renderChildBlocks(element: Element, listDepth: Int): String {
        val key = element to listDepth
        if (key in blankChildBlocks) return ""
        return renderBlocks(element.childNodes(), listDepth).also { if (it.isBlank()) blankChildBlocks += key }
    }

    private fun renderInline(element: Element): String = renderInlineNodes(element.childNodes(), inLink = false)

    private fun renderInlineNodes(nodes: List<Node>, inLink: Boolean): String {
        val rendered = StringBuilder()
        var previousInlineWasLinkedImage = false
        var lastNonWhitespace: Char? = null
        val nextInlineTexts = NextInlineTexts(nodes)
        nodes.forEachIndexed { index, node ->
            checkCancelled()
            var value = renderInlineNode(node, inLink)
            value = normalizeLeadingInlineSpacing(
                rendered = rendered,
                lastNonWhitespace = lastNonWhitespace,
                nodes = nodes,
                index = index,
                node = node,
                value = value,
                previousInlineWasLinkedImage = previousInlineWasLinkedImage,
            )
            value = normalizeTrailingInlineSpacing(nextInlineTexts, index, node, value)
            appendSpecialInlineSpacing(rendered, nodes, index, node, value)
            rendered.append(value)
            value.lastOrNull { !it.isWhitespace() }?.let { lastNonWhitespace = it }
            previousInlineWasLinkedImage = node is Element && node.linkedImageOnlyChild() != null
        }
        return rendered.toString()
            .replace(inlineWhitespacePattern, " ")
            .replace(inlineIndentedNewlinePattern, "\n")
    }

    private fun renderInlineNode(node: Node, inLink: Boolean): String = when (node) {
        is TextNode -> escapeInline(node.text())
        is Element -> renderFootnoteReference(node) ?: renderInlineElement(node, inLink)
        else -> ""
    }

    private fun renderInlineElement(element: Element, inLink: Boolean): String = when (element.normalName()) {
        "strong", "b" -> renderDelimitedInline(element, inLink, "**")

        "em", "i" -> renderDelimitedInline(element, inLink, "*")

        "code" -> codeSpan(
            content = renderCodeSpanContent(element).ifBlank { element.text() },
            keepLines = element.closest("pre") != null,
        )

        "a" -> renderLink(element, inLink)

        "img" -> renderImage(element, baseUrl)

        "br" -> "  \n"

        "sup" -> renderFootnoteReference(element) ?: renderHtmlInlineTag(element, "sup", inLink)

        "sub" -> renderHtmlInlineTag(element, "sub", inLink)

        "span", "mark", "ins", "small" -> renderMath(
            element,
        ) ?: renderInlineNodes(element.childNodes(), inLink)

        "del", "s" -> renderDelimitedInline(element, inLink, "~~")

        "math" -> element.text().escapeTagLikeOpeners()

        "svg" -> renderSvg(element)

        else -> {
            if (element.normalName() in blockFlowTags) {
                renderInlineFlowBlocks(element)
                    .trim()
                    .takeIf { it.isNotBlank() }
                    ?.let { "\n$it\n" }
                    .orEmpty()
            } else {
                renderInlineNodes(element.childNodes(), inLink)
            }
        }
    }

    private fun renderInlineFlowBlocks(element: Element): String {
        val wasInsideInlineFlow = insideInlineFlow
        insideInlineFlow = true
        return renderChildBlocks(element, listDepth = 0).also { insideInlineFlow = wasInsideInlineFlow }
    }

    private fun renderDelimitedInline(element: Element, inLink: Boolean, delimiter: String): String {
        val parts = renderInlineNodes(element.childNodes(), inLink).splitInlineWhitespace()
        if (parts.body.isBlank()) return parts.original
        return "${parts.leading}$delimiter${parts.body}$delimiter${parts.trailing}"
    }

    private fun renderHtmlInlineTag(element: Element, tag: String, inLink: Boolean): String {
        val body = renderInlineNodes(element.childNodes(), inLink).trim()
        return if (body.isBlank()) "" else "<$tag>$body</$tag>"
    }

    private fun renderLink(element: Element, inLink: Boolean): String {
        if (!inLink) {
            renderLinkedImage(element, baseUrl)?.let { return it }
        }
        val href = element.attr("href").trim()
        // Decide before rendering the link text: rendering the children twice per nested link level
        // made nested anchors (which <marquee> lets the HTML parser keep) exponential.
        if (inLink || href.isBlank() || isDangerousUrl(href)) {
            return renderInlineNodes(element.childNodes(), inLink = true)
        }
        val parts = renderLinkTextNodes(element.childNodes()).splitInlineWhitespace()
        val text = parts.body
        val url = if (href.startsWith("#")) href else resolveUrl(baseUrl, href)
        if (url.isBlank()) return parts.original
        if (text.isBlank()) return parts.original
        val destination = linkDestination(
            url = url.withRootSlashForBareOrigin(),
            title = element.attr("title"),
            visibleText = element.text(),
        )
        return "${parts.leading}[$text]($destination)${parts.trailing}"
    }

    private fun renderLinkedHeadingBlock(element: Element, listDepth: Int): String? {
        if (element.children().none { it.normalName() in blockFlowTags }) return null
        val url = element.safeResolvedHref(baseUrl) ?: return null
        return element.childNodes().mapNotNull { child ->
            when (child) {
                is Element -> if (child.isHeading()) {
                    renderLinkedHeading(child, url)
                } else {
                    renderBlock(child, listDepth)
                }

                is TextNode -> escapeInline(child.text()).trim()

                else -> ""
            }.takeIf { it.isNotBlank() }
        }.joinToString("\n\n")
            .takeIf { it.isNotBlank() }
    }

    private fun renderLinkedHeading(element: Element, href: String): String {
        val level = element.normalName().removePrefix("h").toInt()
        val text = renderInline(element).trim()
        if (text.isBlank()) return ""
        return "${"#".repeat(level)} [$text](${escapeDestination(href.withRootSlashForBareOrigin())})"
    }

    private fun Element.isHeading(): Boolean = normalName().matches(headingTagPattern)

    private fun renderLinkTextNodes(nodes: List<Node>): String = nodes.joinToString("") { node ->
        when (node) {
            is TextNode -> escapeInline(node.text())
            is Element -> renderLinkTextElement(node)
            else -> ""
        }
    }.replace(horizontalWhitespacePattern, " ")

    private fun renderLinkTextElement(element: Element): String = when (element.normalName()) {
        "br" -> " "
        "img" -> escapeInline(element.attr("alt").ifBlank { element.attr("title") })
        "math" -> escapeInline(element.text())
        else -> renderInlineElement(element, inLink = true)
    }

    private fun renderList(element: Element, ordered: Boolean, listDepth: Int): String {
        var number = element.attr("start").toIntOrNull() ?: 1
        return element.listItemNodes().mapIndexedNotNull { itemIndex, itemNodes ->
            val indent = listItemIndent(listDepth, itemIndex)
            val marker = if (ordered) "$number." else "-"
            val parts = mutableListOf<String>()
            val inlineNodes = mutableListOf<Node>()

            fun flushInlineNodes() {
                if (inlineNodes.isEmpty()) return
                val text = renderListItemInlineNodes(inlineNodes).trim()
                inlineNodes.clear()
                if (text.isBlank()) return
                if (parts.isEmpty()) {
                    parts += renderListItemLine(indent, marker, text)
                } else {
                    val continuationIndent = indent + " ".repeat(marker.length + 1)
                    parts += "\n" + text.lines().joinToString("\n") { "$continuationIndent${it.trim()}" }
                }
            }

            for (node in itemNodes) {
                if (node is Element && node.normalName() in setOf("ul", "ol")) {
                    flushInlineNodes()
                    renderElementBlock(node, listDepth + 1).takeIf { it.isNotBlank() }?.let(parts::add)
                } else {
                    inlineNodes += node
                }
            }
            flushInlineNodes()
            if (parts.isEmpty()) return@mapIndexedNotNull null
            if (ordered) number++
            parts.joinToString("\n")
        }.joinToString("\n")
    }

    // Browsers show a block misplaced directly inside a list (a closed <li> followed by a <div>)
    // under the item before it, so it joins that item instead of being dropped.
    private fun Element.listItemNodes(): List<List<Node>> {
        val items = mutableListOf<MutableList<Node>>()
        for (child in children()) {
            when {
                child.normalName() == "li" -> items += child.childNodes().toMutableList()
                items.isEmpty() -> items += mutableListOf<Node>(child)
                else -> items.last().add(child)
            }
        }
        return items
    }

    private fun renderListItemInlineNodes(nodes: List<Node>): String {
        if (nodes.hasSignParagraphListItemShape()) {
            return nodes.joinToString("") { node ->
                when (node) {
                    is TextNode -> escapeInline(node.text())

                    is Element -> if (node.isFlattenableSignListBlock()) {
                        renderInline(node).trim()
                    } else {
                        renderInlineElement(node, inLink = false)
                    }

                    else -> ""
                }
            }.replace(inlineWhitespacePattern, " ")
        }
        return renderInlineNodes(nodes, inLink = false)
    }

    private fun renderFigure(element: Element, listDepth: Int): String {
        if (element.hasArticleBodyWrapper()) {
            return renderChildBlocks(element, listDepth)
        }
        val imageMarkdown = element.select("img")
            .distinctBy(::imageDedupKey)
            .joinToString("\n") { renderImage(it, baseUrl) }
            .trim()
        val caption = element.selectFirst("figcaption")
        if (imageMarkdown.isBlank() && caption != null && element.hasTextBlockOutsideCaption()) {
            // A captioned list, table or code block: the caption stays where the page puts it.
            textFigureCaptions.add(caption)
            return renderChildBlocks(element, listDepth)
        }
        return listOfNotNull(imageMarkdown, caption?.let(::renderFigcaption))
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .ifBlank { renderChildBlocks(element, listDepth) }
    }

    private fun renderFigcaption(element: Element): String =
        renderCaptionInline(element).trim().let { if (it.isBlank()) "" else "*$it*" }

    private fun Element.hasTextBlockOutsideCaption(): Boolean =
        select("p, ul, ol, blockquote, pre, table").any { it.closest("figcaption") == null }

    private fun Element.hasArticleBodyWrapper(): Boolean = children().any { child ->
        child.classNames().contains("content-wrapper") &&
            child.select("p, ul, ol, blockquote, pre, table, figure").isNotEmpty()
    }

    private fun renderTable(element: Element): String {
        if (element.select("th, td").all { it.text().trim().isBlank() }) return ""
        val hasNestedTable = element.selectFirst(NESTED_TABLE_EVALUATOR) != null
        if (hasNestedTable || element.select("th, td").any { it.hasComplexSpan() }) {
            // Only this table's rows and cells: a nested table's text is already in its enclosing cell.
            return element.select("tr").filter { it.closest("table") === element }.joinToString("\n") { row ->
                row.children().filter { it.normalName() == "th" || it.normalName() == "td" }
                    .joinToString(" ") { it.text().trim().escapeTagLikeOpeners() }
            }.trim()
        }
        return renderRowHeaderTable(element) ?: renderGfmTable(element)
    }

    private fun renderGfmTable(element: Element): String {
        val rows = element.select("tr").map { row -> row.select("th, td").map { renderInline(it).escapeTableCell() } }
        if (rows.isEmpty()) return element.text()
        // A markdown table's width is fixed by its separator row; parsers drop body
        // cells beyond it and pad rows that fall short. Source tables can be ragged,
        // so size every row to the widest one instead of dropping trailing columns.
        // A hostile ragged table (one very wide row, many short ones) would grow to
        // rows × widest cells, so past a cap only the header is widened and parsers
        // pad the short body rows themselves.
        val columnCount = rows.maxOf { it.size }
        if (columnCount == 0) return element.text()
        val padBody = rows.size.toLong() * columnCount <= MAX_PADDED_TABLE_CELLS
        fun padRow(row: List<String>): List<String> =
            if (row.size < columnCount) row + List(columnCount - row.size) { "" } else row
        val header = padRow(rows.first())
        val body = rows.drop(1).let { if (padBody) it.map(::padRow) else it }
        return buildString {
            append("| ${header.joinToString(" | ")} |\n")
            append("| ${header.joinToString(" | ") { "---" }} |")
            for (row in body) {
                append("\n| ${row.joinToString(" | ")} |")
            }
        }
    }

    // A table with no header row whose rows each open with a <th> (a label/value metadata table) has no
    // GFM form: GFM always styles the first row as the column header. Each row becomes a list item instead.
    private fun renderRowHeaderTable(element: Element): String? {
        if (element.selectFirst("thead") != null) return null
        val rows = element.select("tr").map { it.select("th, td") }
        val isRowHeaderTable = rows.isNotEmpty() && rows.all { cells ->
            cells.size > 1 && cells[0].normalName() == "th" && cells.drop(1).all { it.normalName() == "td" }
        }
        if (!isRowHeaderTable) return null
        return rows.mapNotNull { cells ->
            val label = renderInline(cells[0]).toSingleLine()
            val value = cells.drop(1).map { renderInline(it).toSingleLine() }.filter { it.isNotBlank() }
                .joinToString(" · ")
            when {
                label.isBlank() && value.isBlank() -> null
                label.isBlank() -> "- $value"
                value.isBlank() -> "- **$label**"
                else -> "- **$label**: $value"
            }
        }.joinToString("\n")
    }

    private fun String.toSingleLine(): String = lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")

    private fun renderCallout(element: Element, listDepth: Int): String {
        // Page markup: keep only characters a callout type can hold, so "]" or a newline cannot end the marker.
        val type = element.attr("data-callout").lowercase()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .ifBlank { "note" }
        val fold = element.attr("data-callout-fold").trim().takeIf { it == "-" || it == "+" }.orEmpty()
        val title = (element.selectFirst(".callout-title-inner") ?: element.selectFirst(".callout-title"))
            ?.text()
            ?.trim()
            ?.ifBlank { null }
        val content = element.selectFirst(".callout-content") ?: element
        val body = renderBlocks(content.childNodes(), listDepth)
        return blockquote(
            listOf(
                "[!$type]$fold${title?.let { " $it" }.orEmpty()}",
                body,
            ).filter { it.isNotBlank() }.joinToString("\n"),
        )
    }

    private fun collectFootnotes(root: Element) {
        footnoteHeading = root.select("section[data-footnotes]").firstOrNull()
            ?.directFootnoteHeadingMarkdown()

        val items = root.select(FOOTNOTE_ITEM_EVALUATOR)
        val reservedIds = items.map { cleanFootnoteId(it.id()) }
            .filter { it.matches(footnoteNumberPattern) }.toSet()
        items.forEachIndexed { index, item ->
            val rawId = item.id()
            val cleanedId = cleanFootnoteId(rawId)
            val id = cleanedId.takeIf { it.matches(footnoteNumberPattern) }
                ?: footnoteTargets[rawId]
                ?: run {
                    var candidate = index + 1
                    while (candidate.toString() in reservedIds || candidate.toString() in footnotes) candidate++
                    candidate.toString()
                }
            footnoteTargets[rawId] = id
            footnoteTargets[cleanedId] = id
            if (id !in footnotes) {
                footnotes[id] = renderFootnoteDefinition(item)
            }
        }
    }

    private fun Element.directFootnoteHeadingMarkdown(): String? {
        val heading = children().firstOrNull { it.normalName().matches(headingTagPattern) } ?: return null
        val text = renderInline(heading).trim().ifBlank { return null }
        val level = heading.normalName().removePrefix("h").toIntOrNull() ?: return null
        return "${"#".repeat(level)} $text"
    }

    private fun renderFootnoteReference(element: Element): String? {
        val href = element.selectFirst("a[href^=#]")?.attr("href")
        if (href != null) {
            val target = href.removePrefix("#")
            if (target in footnoteTargets || element.isFootnoteReferenceLike(href)) {
                return "[^${footnoteTargets[target] ?: cleanFootnoteId(target)}]"
            }
        }

        if (element.normalName() == "sup") {
            val id = cleanFootnoteId(element.text())
            if (id in footnotes) return "[^$id]"
        }
        return null
    }

    private fun renderFootnoteDefinition(item: Element): String {
        val clone = item.deepCopy()
        clone.cleanupFootnoteDefinition()
        val hasBlockContent = clone.children().any { it.normalName() in footnoteBlockTags }
        val rendered = if (hasBlockContent) {
            renderBlocks(clone.childNodes(), listDepth = 0).trim()
        } else {
            renderInline(clone).trim()
        }
        return rendered.stripTerminalInlineElementPeriod()
    }

    private fun Element.hasComplexSpan(): Boolean = hasComplexSpan("rowspan") || hasComplexSpan("colspan")

    private fun Element.hasComplexSpan(name: String): Boolean {
        if (!hasAttr(name)) return false
        return attr(name).trim().toIntOrNull() != 1
    }
}

// Above this many cells a ragged table keeps its short body rows unpadded.
private const val MAX_PADDED_TABLE_CELLS = 100_000L

// Parsed once: see ParsedSelectors for why selectors with combinators are not parsed per call.
private val NESTED_TABLE_EVALUATOR = QueryParser.parse("table table")
private val FOOTNOTE_ITEM_EVALUATOR = QueryParser.parse(
    "section[data-footnotes] li[id], ol.footnotes li[id], ol[class*=footnote] li[id], ol.references li[id]",
)
