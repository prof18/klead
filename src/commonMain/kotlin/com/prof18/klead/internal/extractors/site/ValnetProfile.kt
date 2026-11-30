package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

internal object ValnetProfile : Extractor {
    override val id: String = "valnet"
    override val domains: Set<String> = setOf("screenrant.com", "androidpolice.com", "polygon.com", "gamerant.com")
    override val postContentRemoveSelectors: List<String> = listOf(
        ".display-card.article-card",
        ".display-card[data-include-community-rating]",
        ".display-card[data-show-streamrentbuy-links]",
        "div.article-card[data-nosnippet]",
        ".article-options",
        ".article-tags",
        ".follow-container",
        "[data-is-follow-choice-button]",
        "[data-is-followed-choice-button]",
        ".w-article-header-comp",
        ".w-heading-options",
        ".w-sharing-copy",
        "#sharingCopyAlertDiv",
        ".w-article-header-author-img",
        ".article-header-author-img",
        ".w-tag-interaction-popup-menu",
        ".article-header > p",
        ".article-header-title",
        ".gallery-thumbnails",
        ".w-gallery-carousel-fullscreen",
        ".bc-complement",
        ".bc-listing-categories",
        ".w-display-card-vignette",
        "[data-ig-vignette]",
    )
}
