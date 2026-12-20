package com.prof18.klead.internal.markdown

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode
import com.prof18.klead.internal.dom.deepCopy

internal fun renderSvg(element: Element): String {
    if (!element.hasRenderableSvgContent()) return ""
    val clone = element.deepCopy()
    clone.applySvgStyleFallbacks()
    clone.select("[class]").removeAttr("class")
    return clone.outerHtml()
        .trim()
        .replace(tagGapWhitespacePattern, "><")
        .replace(svgTextLabelGroupSpacingPattern, "</text> $1")
        .replace(svgTextLabelPathSpacingPattern, "</text> $1")
        .replace(svgSelfClosingTagPattern) { match ->
            "<${match.groupValues[1]}${match.groupValues[2]}></${match.groupValues[1]}>"
        }
}

internal fun Element.applySvgStyleFallbacks() {
    select("*").forEach { element ->
        element.applySvgAttributeValueFallbacks()
        element.applySvgClassFallbacks()
    }
    select("line.gridline").forEach { line ->
        line.prependMissingSvgAttributes(
            "stroke-opacity" to "0.2",
            "stroke" to "currentColor",
        )
    }
    select("path.path-area").forEach { path ->
        path.prependMissingSvgAttributes("fill" to "none")
    }
    select("path.path-line").forEach { path ->
        path.prependMissingSvgAttributes(
            "stroke" to "currentColor",
            "fill" to "none",
        )
    }
}

internal fun Element.applySvgAttributeValueFallbacks() {
    for (attributeName in svgColorAttributes) {
        val fallback = svgAttributeValueFallbacks[attr(attributeName)] ?: continue
        attr(attributeName, fallback)
    }
}

internal fun Element.applySvgClassFallbacks() {
    val classes = classNames()
    svgClassAttributeFallbacks.forEach { (className, fallback) ->
        if (className in classes) {
            prependMissingSvgAttributes(fallback)
        }
    }

    val styleFallbacks = buildList {
        if ("text-[14px]" in classes) add("font-size:14px")
        if ("font-semibold" in classes) add("font-weight:600")
    }
    if (styleFallbacks.isNotEmpty()) {
        prependMissingSvgAttributes("style" to styleFallbacks.joinToString(";"))
    }
}

internal fun Element.prependMissingSvgAttributes(vararg defaults: Pair<String, String>) {
    val missing = defaults.filterNot { (name, _) -> hasAttr(name) }
    if (missing.isEmpty()) return

    val existing = attributes().asList().map { attribute -> attribute.key to attribute.value }
    clearAttributes()
    missing.forEach { (name, value) -> attr(name, value) }
    existing.forEach { (name, value) -> attr(name, value) }
}

internal fun Element.hasRenderableSvgContent(): Boolean =
    !isSmallIconSvg() && (select(svgRenderableElementSelector).isNotEmpty() || text().isNotBlank())

internal fun Element.isSmallIconSvg(): Boolean {
    if (text().isNotBlank()) return false
    val viewBox = attr("viewBox")
        .trim()
        .split(svgNumberDelimiter)
        .mapNotNull { it.toDoubleOrNull() }
    if (viewBox.size == 4 && viewBox[2] <= SVG_ICON_MAX_SIZE && viewBox[3] <= SVG_ICON_MAX_SIZE) return true

    val width = attr("width").svgLengthValue()
    val height = attr("height").svgLengthValue()
    return width != null && height != null && width <= SVG_ICON_MAX_SIZE && height <= SVG_ICON_MAX_SIZE
}

internal fun String.svgLengthValue(): Double? {
    val trimmed = trim().lowercase()
    val numeric = trimmed.removeSuffix("px").removeSuffix("em").toDoubleOrNull() ?: return null
    return if (trimmed.endsWith("em")) numeric * CSS_EM_SIZE else numeric
}

private const val SVG_ICON_MAX_SIZE = 33.0
private const val CSS_EM_SIZE = 16.0

internal fun largestSrcsetUrl(srcset: String): String? = srcset.split(srcsetDelimiter)
    .mapNotNull { candidate ->
        val parts = candidate.trim().split(srcsetWhitespacePattern)
        val url = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val width = parts.getOrNull(1)?.removeSuffix("w")?.toIntOrNull() ?: 0
        url to width
    }
    .maxByOrNull { it.second }
    ?.first

internal fun Element.isPlaceholderImage(src: String): Boolean {
    val normalized = src.trimStart().lowercase()
    if (
        normalized.startsWith("data:image/png") &&
        attr("data-lqip").equals("true", ignoreCase = true) &&
        attr("alt").isNotBlank()
    ) {
        return false
    }
    return normalized.startsWith("data:image/")
}

internal fun imageDedupKey(element: Element): String {
    val alt = element.attr("alt").trim()
    val source = largestSrcsetUrl(element.attr("srcset")) ?: element.attr("src")
    val family = source.normalizedImageFamily()
    return if (alt.isBlank()) "src:$family" else "alt:$alt|src:$family"
}

internal fun String.normalizedImageFamily(): String = substringBefore('?')
    .substringBefore('#')
    .replace(imageDimensionSuffixPattern, "")
    .replace(imageFileExtensionPattern, "")

internal fun codeSpan(content: String, keepLines: Boolean): String {
    // An inline code line that would open a block on its own ("- flag" as a list item) is read as that block first, so
    // it joins the line above. CommonMark shows the break as a space anyway. Preformatted code keeps its lines, except
    // around a details tag, which would open or close an HTML block.
    val text = when {
        content.hasDetailsTagLine() -> content.lines().joinToString(" ")
        keepLines -> content
        else -> content.joinBlockOpeningLines()
    }
    val maxTicks = backtickRunPattern.findAll(text).maxOfOrNull { it.value.length } ?: 0
    val ticks = "`".repeat(maxTicks + 1)
    return if ("`" in text) "$ticks $text $ticks" else "$ticks$text$ticks"
}

private fun String.hasDetailsTagLine(): Boolean = "details" in this &&
    lineSequence().drop(1).map(String::trimStart).any { it.startsWith("<details") || it.startsWith("</details") }

private fun String.joinBlockOpeningLines(): String {
    val lines = lines()
    if (lines.drop(1).none { it.escapeLineStart() != it }) return this
    return lines.drop(1).fold(StringBuilder(lines.first())) { text, line ->
        text.append(if (line.escapeLineStart() != line) " " else "\n").append(line)
    }.toString()
}

internal fun renderCodeSpanContent(element: Element): String = element.childNodes().joinToString("") { node ->
    when (node) {
        is TextNode -> node.getWholeText()
        is Element -> renderCodeSpanElement(node)
        else -> ""
    }
}

internal fun renderCodeSpanElement(element: Element): String {
    val content = renderCodeSpanContent(element)
    return when (element.normalName()) {
        "strong", "b" -> "**$content**"
        "em", "i" -> "*$content*"
        "del", "s" -> "~~$content~~"
        "br" -> " "
        else -> content
    }
}

internal fun codeFence(text: String): String {
    val maxTicks = backtickRunPattern.findAll(text).maxOfOrNull { it.value.length } ?: 0
    return "`".repeat((maxTicks + 1).coerceAtLeast(3))
}

internal fun languageFrom(element: Element?): String? {
    if (element == null) return null
    val languageClass = element.classNames().firstOrNull { it.startsWith("language-") }
    if (languageClass != null) return languageClass.removePrefix("language-")
    return if (element.hasClass("hl")) {
        element.classNames().firstOrNull { className ->
            className !in highlightCodeClassNoise && codeLanguageClass.matches(className)
        }
    } else {
        null
    }
}

// Paragraph text that opens a line with "- ", "+ ", "2026. ", "# " or ">" would turn into a list, heading or
// quote, as with the dialogue dash that opens quotes in Polish or Italian news. A backslash keeps it text.
internal fun String.escapeParagraphLineStarts(): String =
    if ('\n' in this) lineSequence().joinToString("\n") { it.escapeLineStart() } else escapeLineStart()

private fun String.escapeLineStart(): String {
    val indent = indexOfFirst { it != ' ' }
    if (indent !in 0..MAX_PARAGRAPH_INDENT || this[indent] !in BLOCK_START_CHARACTERS) return this
    val rest = substring(indent)
    if (rest[0] == '>' || BULLET_OR_HEADING_START.containsMatchIn(rest)) return take(indent) + "\\" + rest
    val number = ORDERED_LIST_START.find(rest) ?: return this
    return take(indent) + rest.substring(0, number.range.last + 1) + "\\" + rest.substring(number.range.last + 1)
}

private const val MAX_PARAGRAPH_INDENT = 3
internal const val NESTED_BLOCK_SELECTOR =
    "p, div, section, figure, details, ul, ol, blockquote, h1, h2, h3, h4, h5, h6, pre, table"
private const val BLOCK_START_CHARACTERS = "-+#>0123456789"
private val BULLET_OR_HEADING_START = Regex("""^(?:[-+]|#{1,6})(?=[ \t]|$)""")
private val ORDERED_LIST_START = Regex("""^\d{1,9}(?=[.)](?:[ \t]|$))""")

internal fun escapeInline(text: String): String = text
    .let { if ('\uFEFF' in it) it.replace("\uFEFF", "") else it }
    .normalizePlaceholderDots()
    .normalizeSpacedEllipses()
    .escapeInlineCharacters()
    .let { if ('<' in it) it.escapeTagLikeOpeners() else it }

// One pass for what were eight replace() calls: no-break spaces become spaces and Markdown's inline
// punctuation gets a backslash. Escaping each character once in order equals escaping the backslash
// first and the rest after it.
private fun String.escapeInlineCharacters(): String {
    if (none { it in INLINE_ESCAPED_CHARACTERS || it == '\u00A0' || it == '\u202F' }) return this
    val builder = StringBuilder(length + length / 8)
    for (char in this) {
        when (char) {
            '\u00A0', '\u202F' -> builder.append(' ')
            in INLINE_ESCAPED_CHARACTERS -> builder.append('\\').append(char)
            else -> builder.append(char)
        }
    }
    return builder.toString()
}

private const val INLINE_ESCAPED_CHARACTERS = "\\`*_[]"

// Escape "<" that opens an HTML-tag-like sequence (e.g. a title "Monte<video>") so
// CommonMark renderers such as Obsidian don't parse it as raw HTML and swallow the
// following content. Only "<" directly followed by an (optional "/") tag name and
// then whitespace, "/", or ">" is escaped \u2014 autolinks like <a@b.com> or <https://x>
// have "@"/":" after the name and "a < b" has a space, so both are left intact.
internal fun String.escapeTagLikeOpeners(): String = tagLikeOpenerPattern.replace(this) { "\\<" }

private val tagLikeOpenerPattern = Regex("""<(?=/?[A-Za-z][A-Za-z0-9-]*(?:\s|/?>))""")

internal fun String.normalizePlaceholderDots(): String = placeholderDotsPattern.replace(this) { match ->
    "${match.groupValues[1]}.."
}

internal fun String.normalizeSpacedEllipses(): String = spacedEllipsisPattern.replace(this, "...")

internal fun escapeDestination(url: String): String {
    val escaped = url.replace("(", "\\(").replace(")", "\\)")
    return if (escaped.any { it.isWhitespace() }) "<$escaped>" else escaped
}

internal fun escapeTitle(title: String): String = title
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

internal fun String.normalizedLinkTitleText(): String = replace(linkTitleWhitespacePattern, " ").trim()

internal fun String.withRootSlashForBareOrigin(): String = if (bareOriginUrl.matches(this)) "$this/" else this

internal fun escapeHtmlAttribute(value: String): String = value
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")

internal fun String.escapeTableCell(): String = replace("|", "\\|").replace("\n", " ").trim()
