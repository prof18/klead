package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

internal object DvadesetCetiriSataProfile : Extractor {
    override val id: String = "24sata"
    override val domains: Set<String> = setOf("24sata.hr")
    override val postContentRemoveSelectors: List<String> = listOf(
        ".article_navigation",
        ".article_keywords_container",
        ".engagement_bar_wrapper",
        ".article__thread",
    )
}
