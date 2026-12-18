package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.RemovalRecord
import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object KommersantProfile : DomExtractor {
    override val id: String = "kommersant"
    override val domains: Set<String> = setOf("kommersant.ru")

    override val postContentRemoveSelectors: List<String> = listOf(
        ".doc-tag-group",
        ".doc-authors-block",
        // The photo's fullscreen button sits inside the figure, where the shared button removal does not reach.
        ".image-block__expand",
        ".photo-description__purchase",
    )

    // A market-index ticker (a link wrapping ~20 currency and index quotes) sits in the same column above the
    // article, so generic scoring picks the shared wrapper and the ticker leads the reader. Pinned rather than
    // preferred, because one-paragraph news items fall under the preferred-selector word floor.
    override fun extract(context: DomExtractorContext): ExtractorResult? {
        val body = context.document.selectFirst(ParsedSelectors[ARTICLE_BODY]) ?: return null
        val hasText = body.select(ParsedSelectors[TEXT_BLOCK]).any { it.hasText() }
        return if (hasText) ExtractorResult(contentSelector = ARTICLE_BODY) else null
    }

    // The photo wrapper opens the publisher's lightbox; without its script it is a focusable control that does nothing.
    override fun postProcess(content: Element, context: DomExtractorContext, debug: MutableList<RemovalRecord>) {
        content.select(ParsedSelectors[".image-block__wrap"]).forEach { wrap ->
            wrap.removeAttr("role")
            wrap.removeAttr("tabindex")
        }
    }

    private const val ARTICLE_BODY = ".doc-body__content"
    private const val TEXT_BLOCK = ".doc-text-block"
}
