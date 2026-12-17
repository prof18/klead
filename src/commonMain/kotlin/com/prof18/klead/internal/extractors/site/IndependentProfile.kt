package com.prof18.klead.internal.extractors.site

internal object IndependentProfile : com.prof18.klead.extractors.Extractor {
    override val id: String = "independent"
    override val domains: Set<String> = setOf("independent.co.uk")
    override val postContentRemoveSelectors: List<String> = listOf(
        // Share, bookmark and comments icons under the date.
        """[data-component="EngagementButtons"]""",
        // "open image in gallery" button on each article photo.
        """[data-component="AutoGalleryButton"]""",
    )
}
