package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.RemovalRecord
import com.prof18.klead.internal.dom.appendChildNodesFrom
import com.prof18.klead.internal.dom.deepCopy
import com.prof18.klead.internal.dom.resolveUrl
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

// blog.google renders its hero video and collection cards as custom elements that carry everything in
// attributes and have no children, so they are rebuilt as plain HTML.
internal object GoogleBlogProfile : DomExtractor {
    override val id: String = "blog-google"
    override val domains: Set<String> = setOf("blog.google")
    override val postContentRemoveSelectors: List<String> = listOf(
        // Topic eyebrow ("Google Ads") above the title.
        ".uni-article-hero__primary-tag-wrapper",
        // "|" divider and the reading time filled in by script.
        ".uni-article-hero__meta-aside",
        ".uni-article-hero__divider",
        // Author name, role and share actions.
        ".uni-article-hero__authors-actions",
        // "Listen to article" text-to-speech player with its "[[duration]] minutes" template.
        ".audio-player-tts",
        ".uni-collection-hero__meta",
    )

    override fun preProcess(content: Element, context: DomExtractorContext) {
        content.select("uni-youtube-player-hero[video-id]").forEach { player ->
            val videoId = player.attr("video-id").trim()
            if (!YOUTUBE_ID.matches(videoId)) return@forEach
            val iframe = Element("iframe")
                .attr("src", "https://www.youtube.com/embed/$videoId")
                .attr("title", player.attr("component-title").trim())
            player.replaceWith(iframe)
        }
        // Analytics JSON on the grid and its cards repeats the titles and URLs, which cleanup would read as
        // clutter hints and use to drop the whole collection.
        content.select(".collection-detail__articles, uni-flex-card").forEach { element ->
            element.attributes().map { it.key }.filter { it.startsWith("data-") }.forEach(element::removeAttr)
        }
        appendFootnotes(content, context)
    }

    // Footnote texts sit in <uni-footnotes>, usually outside the article, each in a div the generic merger
    // does not recognize. They are rebuilt as the id-numbered list the footnote normalizer reads: in place
    // when the component is inside the content, appended to it otherwise.
    private fun appendFootnotes(content: Element, context: DomExtractorContext) {
        val inside = content.select("uni-footnotes")
        if (inside.isNotEmpty()) {
            inside.forEach { component -> component.replaceWith(footnoteSection(component) ?: Element("div")) }
            return
        }
        val section = context.document.select("uni-footnotes").firstNotNullOfOrNull(::footnoteSection) ?: return
        content.appendChild(section)
    }

    private fun footnoteSection(component: Element): Element? {
        val list = Element("ol")
        component.select(".uni-footnotes__text[id]").forEach { note ->
            val id = note.id()
            if (!FOOTNOTE_ID.matches(id)) return@forEach
            val text = note.selectFirst(".rich-text") ?: return@forEach
            list.appendElement("li").attr("id", id).appendChildNodesFrom(text.deepCopy())
        }
        if (list.childrenSize() == 0) return null
        return Element("section").addClass("footnotes").attr("data-footnotes", "true").appendChild(list)
    }

    // A collection page is a grid of linked cards. They are rebuilt after cleanup: as bare linked
    // headings they would trip the link-density, clutter-URL and recommendation-heading heuristics.
    override fun postProcess(content: Element, context: DomExtractorContext, debug: MutableList<RemovalRecord>) {
        content.select("ul.collection-detail__articles-wrapper").forEach { list ->
            val cards = list.select("uni-flex-card[cta-url][headline]")
            if (cards.isEmpty()) return@forEach
            val rebuilt = Element("div")
            cards.forEach { it.rebuildInto(rebuilt) }
            list.replaceWith(rebuilt)
        }
    }

    private fun Element.rebuildInto(target: Element) {
        // The sanitizer has already run, so only values that resolve to http(s) URLs are kept.
        val href = webUrl("cta-url") ?: return
        val headline = attr("headline").trim().ifBlank { return }
        val image = webUrl("image-src")
        if (image != null) {
            target.appendElement("p").appendElement("img")
                .attr("src", image)
                .attr("alt", attr("image-alt").trim())
        }
        target.appendElement("h2").appendElement("a").attr("href", href).text(headline)
    }

    private fun Element.webUrl(attribute: String): String? {
        val value = attr(attribute).trim().ifBlank { return null }
        return resolveUrl(baseUri(), value).takeIf { it.startsWith("https://") || it.startsWith("http://") }
    }

    private val FOOTNOTE_ID = Regex("""footnote-\d{1,4}""")

    private val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")
}
