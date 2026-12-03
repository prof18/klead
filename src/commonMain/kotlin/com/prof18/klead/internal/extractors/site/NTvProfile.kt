package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

// n-tv.de class names are CSS-module hashes, so match on their stable prefixes.
internal object NTvProfile : Extractor {
    override val id: String = "n-tv"
    override val domains: Set<String> = setOf("n-tv.de")
    override val postContentRemoveSelectors: List<String> = listOf(
        // Section label ("Politik") above the article.
        "div[class*=Title_title__][title]",
        // Kicker + headline, date, author, "Artikel anhören" audio player.
        "[class*=article-detail-head_head__]",
        // Inline "read also" teaser cards between paragraphs.
        "[class*=widget-teaser-inline_teaser__]",
    )
}
