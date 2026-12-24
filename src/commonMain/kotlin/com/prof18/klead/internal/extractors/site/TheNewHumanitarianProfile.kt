package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

internal object TheNewHumanitarianProfile : Extractor {
    override val id: String = "thenewhumanitarian"
    override val domains: Set<String> = setOf("thenewhumanitarian.org")
    override val preContentRemoveSelectors: List<String> = listOf(
        // "Read more about..." tag links. They open the body, which would make a short story look like a
        // block of recommended stories.
        ".read-more-block",
    )
    override val postContentRemoveSelectors: List<String> = listOf(
        // Site-wide webinar and event strip above the headline.
        ".alerts-strip",
        // Author cards, repeated for the mobile layout.
        ".article__authors",
        // "Share & more" toggle left behind by the removed share links.
        ".article__user-actions-accordion",
        // Teasers for other stories placed between paragraphs.
        ".wysiwyg--article-cards",
    )
}
