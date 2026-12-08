package com.prof18.klead.internal.extractors.site

import com.prof18.klead.internal.extractors.DomExtractor

internal object TheNewStackProfile : DomExtractor {
    override val id: String = "the-new-stack"
    override val domains: Set<String> = setOf("thenewstack.io")

    // The theme has no article or main landmark; this column holds the headline, lead image and body.
    override val contentSelectors: List<String> = listOf("#tns-post .content-column-post-body")

    override val preContentRemoveSelectors: List<String> = listOf(
        "#tns-post-headline-breadcrumb",
        "#tns-post-headline-byline",
        "#tns-post .sidebar-column",
        ".tns-sponsor-note",
        ".tns-trending-stories-block",
        ".tns-roadmap-card",
        ".youtube-subscribe-block-template",
        ".tns-logo-slug",
        ".tns-post-body-content-author",
    )
}
