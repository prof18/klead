package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object IxbtProfile : DomExtractor {
    override val id: String = "ixbt"
    override val domains: Set<String> = setOf("ixbt.com")

    // iXBT nests its lone article deep inside <main> next to the comment thread and a long news feed, with no
    // navigation header that would let the shared detector narrow <main> to it. Pinned rather than preferred,
    // because one-paragraph news items fall under the preferred-selector word floor.
    override fun extract(context: DomExtractorContext): ExtractorResult? {
        val article = context.document.selectFirst(ParsedSelectors[ARTICLE]) ?: return null
        val hasText = article.selectFirst(ParsedSelectors[ARTICLE_BODY])?.hasText() == true
        return if (hasText) ExtractorResult(contentSelector = ARTICLE) else null
    }

    private const val ARTICLE = "article.pubcontainer"
    private const val ARTICLE_BODY = "[itemprop=articleBody]"
}
