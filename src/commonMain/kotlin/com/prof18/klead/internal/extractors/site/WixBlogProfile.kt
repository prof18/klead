package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode
import com.fleeksoft.ksoup.select.QueryParser
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

/** Wix Blog posts, on wixsite.com and custom domains. Class names are hashed; `data-hook` is stable. */
internal object WixBlogProfile : DomExtractor {
    // Probed against the document's <meta> elements only (see DocumentSignals).
    private val WIX_GENERATOR = QueryParser.parse("meta[name=generator][content^=Wix.com]")

    override val id: String = "wix-blog"
    override val postContentRemoveSelectors: List<String> = listOf(
        // Title, avatar, author, dates and reading time.
        "[data-hook=post] header",
        // Inside the figure, where the shared button removal does not reach.
        "[data-hook=image-expand-button]",
    )

    override fun matches(context: DomExtractorContext): Boolean = context.signals.firstMeta(WIX_GENERATOR) != null &&
        context.document.selectFirst("[data-hook=post-description]") != null

    override fun preProcess(content: Element, context: DomExtractorContext) {
        // The server renders a tiny blurred placeholder that a script replaces; the Pinterest attribute
        // already holds the full-size image.
        content.select("wow-image img[data-pin-media]").forEach { image ->
            image.attr("src", image.attr("data-pin-media"))
        }
        // A GIF is a paused video without controls that a script plays. Giphy also serves it as an image.
        content.select("[data-hook=figure-GIF] video[src*=giphy.com/media/]").forEach { video ->
            val gif = video.attr("src").substringBefore('?').substringBeforeLast('/') + "/giphy.gif"
            video.replaceWith(Element("img").attr("src", gif))
        }
        // The rich text is styled with `white-space: break-spaces`, so its newlines are line breaks.
        content.select("[data-ricos-paragraph], [data-ricos-paragraph] *").textNodes()
            .filter { '\n' in it.getWholeText() }
            .forEach { it.replaceWith(it.withLineBreaks()) }
    }

    private fun TextNode.withLineBreaks(): Element {
        val lines = Element("span")
        getWholeText().split('\n').forEachIndexed { index, line ->
            if (index > 0) lines.appendElement("br")
            lines.appendText(line)
        }
        return lines
    }
}
