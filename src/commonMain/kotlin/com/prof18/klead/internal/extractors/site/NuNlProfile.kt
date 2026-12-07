package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object NuNlProfile : DomExtractor {
    override val id: String = "nu-nl"
    override val domains: Set<String> = setOf("nu.nl")

    override val postContentRemoveSelectors: List<String> = listOf(
        ".image-header-block__title",
        ".text-block:has(> .text-block__content.author)",
    )

    // The visible lead photo is aria-hidden because its alt text repeats the title in the caption.
    override fun preProcess(content: Element, context: DomExtractorContext) {
        content.select(ParsedSelectors[LEAD_PHOTO_SELECTOR]).forEach { it.removeAttr("aria-hidden") }
    }

    private const val LEAD_PHOTO_SELECTOR = ".image-header-block img[aria-hidden=true]"
}
