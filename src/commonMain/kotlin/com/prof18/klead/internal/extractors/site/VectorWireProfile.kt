package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object VectorWireProfile : DomExtractor {
    override val id: String = "vector-wire"
    override val domains: Set<String> = setOf("vectorwire.ai")

    override val postContentRemoveSelectors: List<String> = listOf(
        // Date, reading time, daily edition and section links above the headline.
        ".vw-article-dateline",
        // The page title metadata is worded differently, so the headline is not dropped as a repeated title.
        ".vw-article-headline",
        // Two copies of the byline, with the comment count, category chips and number of sources.
        ".vw-rec-byline",
        ".vw-article-metabar",
        // "In this story" list of companies and people.
        ".vw-rec-rail",
        // Source cards between paragraphs. The citations link to the same sources.
        ".vw-mnote",
        // "Was this useful?" votes, newsletter form and "Preferred source" promo after the story.
        ".vw-rec-rate",
        ".vw-article-subscribe",
        ".vw-g-stack",
    )

    override fun preProcess(content: Element, context: DomExtractorContext) {
        // The visible lead image is aria-hidden because its alt text repeats the headline.
        content.select(ParsedSelectors[LEAD_IMAGE_SELECTOR]).forEach { it.removeAttr("aria-hidden") }
        // "SINGLE SOURCE" label, which only a CSS margin separates from the fact before it.
        content.select(ParsedSelectors[".vw-af-v"]).forEach { it.before(" ") }
        linkCitationsToSources(content)
    }

    // Citations point at a source panel outside the article, so their links would lead nowhere.
    private fun linkCitationsToSources(content: Element) {
        val sourceUrls = content.select(ParsedSelectors[".vw-mnote[id] > a.vw-mnote-t[href]"])
            .associate { link -> link.parent()?.id()?.removePrefix("mnote-") to link.attr("href") }
        content.select(ParsedSelectors["sup.src-tag > a[href^=#source-]"]).forEach { citation ->
            sourceUrls[citation.attr("href").removePrefix("#source-")]?.let { citation.attr("href", it) }
        }
    }

    private const val LEAD_IMAGE_SELECTOR = ".vw-article-figure img[aria-hidden=true]"
}
