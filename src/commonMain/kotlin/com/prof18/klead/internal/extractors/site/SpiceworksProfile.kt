package com.prof18.klead.internal.extractors.site

internal object SpiceworksProfile : com.prof18.klead.extractors.Extractor {
    override val id: String = "spiceworks"
    override val domains: Set<String> = setOf("spiceworks.com")
    override val postContentRemoveSelectors: List<String> = listOf(
        // "Categories: …" line, author card and community banner after the article text.
        ".cat-tag-line",
        ".gp-author-info-main",
        ".take-me-to-community",
    )
}
