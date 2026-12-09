package com.prof18.klead.internal.standardize

import com.fleeksoft.ksoup.nodes.Element

/** Removes publisher styling that can override the reader's theme from cleaned HTML output. */
internal object HtmlPresentationNormalizer {
    fun normalize(content: Element, checkCancelled: () -> Unit = {}) {
        for (element in content.select("*").toList()) {
            checkCancelled()
            if (isVisualMarkup(element)) continue

            element.removeAttr("bgcolor")
            element.removeAttr("color")
            element.removeAttr("face")
            if (element.tagName().equals("font", ignoreCase = true)) element.removeAttr("size")

            val resetListWhitespace = element.normalName() in LIST_CONTAINERS && element.children().any { child ->
                child.normalName() == "li" && child.attr("style").contains("white-space", ignoreCase = true)
            }
            if (!element.hasAttr("style") && !resetListWhitespace) continue
            val original = element.attr("style")
            val declarations = CssDeclarations.split(original)
            val properties = declarations.map { declaration ->
                CssDeclarations.withoutComments(declaration).substringBefore(':').trim().lowercase()
            }
            val retained = declarations.zip(properties).flatMap { (declaration, property) ->
                when {
                    property == "font" -> semanticFontProperties(declaration)

                    property in READER_OWNED_PROPERTIES -> emptyList()

                    property in LAYOUT_CONTEXT_PROPERTIES -> emptyList()

                    isUnfittingHeight(element, declaration, property, properties) -> emptyList()

                    property in LIST_WHITESPACE_PROPERTIES && element.normalName() in LIST_TAGS ->
                        listOf("white-space: normal")

                    else -> listOf(declaration)
                }
            }.toMutableList()
            // Reset the container too: inherited preservation can turn serialized
            // newlines between list items into visible blank lines.
            if (resetListWhitespace) {
                retained += "white-space: normal"
            }
            if (retained != declarations) {
                if (retained.isEmpty()) {
                    element.removeAttr("style")
                } else {
                    element.attr("style", retained.distinct().joinToString("; "))
                }
            }
        }
    }

    /**
     * A fixed height no longer fits once the reader restyles the box, so it is dropped:
     * - Script-driven layouts (masonry grids, virtualized lists) ship `height: 0` and let their
     *   stylesheet or JavaScript size the box. Without them, the content is clipped away.
     * - A fixed length on a text block was sized for the publisher's fonts and floats. With the
     *   reader's typography and full-width images the content outgrows it and overflows onto
     *   whatever follows.
     * Empty spacers, padding-based ratio boxes for embeds, media elements, boxes sized for
     * absolutely positioned content and percentage heights keep their value.
     */
    private fun isUnfittingHeight(
        element: Element,
        declaration: String,
        property: String,
        properties: List<String>,
    ): Boolean {
        if (property !in HEIGHT_PROPERTIES) return false
        val value = CssDeclarations.withoutComments(declaration).substringAfter(':', "").trim()
        if (value.length > MAX_LENGTH_CHARS) return false
        return when {
            ZERO_LENGTH.matches(value) -> properties.none { it in RATIO_PADDING_PROPERTIES } &&
                (element.hasText() || element.selectFirst(VISIBLE_MEDIA) != null)

            FIXED_LENGTH.matches(value) -> element.normalName() !in MEDIA_TAGS && element.hasText() &&
                element.selectFirst(OUT_OF_FLOW) == null

            else -> false
        }
    }

    private fun isVisualMarkup(element: Element): Boolean {
        val isVisualTag = element.tagName().equals("svg", ignoreCase = true) ||
            element.tagName().equals("math", ignoreCase = true)
        if (isVisualTag) return true

        return element.parents().any { ancestor ->
            ancestor.tagName().equals("svg", ignoreCase = true) ||
                ancestor.tagName().equals("math", ignoreCase = true)
        }
    }

    private fun semanticFontProperties(declaration: String): List<String> {
        val value = CssDeclarations.withoutComments(declaration).substringAfter(':', "").trim()
        val sizeMatch = FONT_SIZE_TOKEN.find(value) ?: return emptyList()
        val prefix = value.substring(0, sizeMatch.range.first).trim()
        val tokens = prefix.split(WHITESPACE).filter(String::isNotBlank)
        val important = if (value.endsWith("!important", ignoreCase = true)) " !important" else ""
        val properties = mutableListOf<String>()
        tokens.firstOrNull { it.equals("italic", ignoreCase = true) || it.equals("oblique", ignoreCase = true) }
            ?.let { properties += "font-style: $it$important" }
        tokens.firstOrNull {
            it.equals("bold", ignoreCase = true) || it.equals("bolder", ignoreCase = true) ||
                it.equals("lighter", ignoreCase = true) || it.toIntOrNull() in 100..900
        }?.let { properties += "font-weight: $it$important" }
        return properties
    }

    private val FONT_SIZE_TOKEN = Regex(
        """(?i)(?:^|\s)(?:xx-small|x-small|small|medium|large|x-large|xx-large|xxx-large|larger|smaller|[+-]?(?:\d*\.)?\d+(?:px|pt|pc|em|rem|ex|ch|vw|vh|vmin|vmax|cm|mm|in|q|%))(?:/[^\s]+)?(?=\s|$)""",
    )

    private val WHITESPACE = Regex("\\s+")

    private val LIST_TAGS = setOf("ul", "ol", "li")
    private val LIST_CONTAINERS = setOf("ul", "ol")
    private val LIST_WHITESPACE_PROPERTIES = setOf("white-space", "white-space-collapse")

    // Container queries live in the publisher stylesheet; size containment alone gives the box
    // zero height and lets an overflow-clipping ancestor hide everything inside it.
    private val LAYOUT_CONTEXT_PROPERTIES = setOf("container", "container-type")

    private val HEIGHT_PROPERTIES = setOf("height", "max-height")
    private val RATIO_PADDING_PROPERTIES = setOf("padding-top", "padding-bottom")

    // No overlapping zero runs: "0*\.?0+" backtracked polynomially over a long run of zeros.
    private val ZERO_LENGTH = Regex("""(?i)[+-]?(?:0+(?:\.0+)?|\.0+)(?:[a-z]+|%)?\s*(?:!important)?""")
    private val FIXED_LENGTH = Regex("""(?i)(?:\d+(?:\.\d+)?|\.\d+)[a-z]+\s*(?:!important)?""")
    private const val MAX_LENGTH_CHARS = 64
    private const val VISIBLE_MEDIA = "img, picture, video, iframe, svg, canvas"
    private val MEDIA_TAGS = setOf(
        "img", "picture", "video", "audio", "iframe", "svg", "canvas", "object", "embed", "textarea", "select",
    )

    // Absolutely positioned content takes no space, so the fixed height is all that sizes the box.
    private const val OUT_OF_FLOW = "[style~=(?i)position\\s*:\\s*(absolute|fixed)]"

    private val READER_OWNED_PROPERTIES = setOf(
        "color",
        "background",
        "background-color",
        "font-family",
        "font-size",
        "line-height",
    )
}
