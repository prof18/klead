package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

internal object InfluencerMarketingHubProfile : Extractor {
    override val id: String = "influencer-marketing-hub"
    override val domains: Set<String> = setOf("influencermarketinghub.com")
    override val postContentRemoveSelectors: List<String> = listOf(
        // Inline "Read also" promo box with a large megaphone drawing. Editorial callouts use the same id
        // without the "action" class.
        "#etpp_text.action",
    )
}
