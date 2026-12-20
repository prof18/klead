package com.prof18.klead.internal.extractors.site

internal object PolsatNewsProfile : com.prof18.klead.extractors.Extractor {
    override val id: String = "polsatnews"
    override val domains: Set<String> = setOf("polsatnews.pl")
    override val postContentRemoveSelectors: List<String> = listOf(
        ".news__info",
        // A random video from elsewhere on the site, appended after the last paragraph.
        ".news__rndvod",
        ".news__author",
        ".news__read-more-button",
        ".videoPlayer__nosupport",
        ".platform-banner",
        ".app-ad",
    )
}
