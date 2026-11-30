package com.prof18.klead.internal.extractors.site

internal object IPhoneItaliaProfile : com.prof18.klead.extractors.Extractor {
    override val id: String = "iphoneitalia"
    override val domains: Set<String> = setOf("iphoneitalia.com")

    // The shared removal pipeline drops the AAWP product widget, so its heading goes first.
    override val preContentRemoveSelectors: List<String> = listOf("h4:has(+ .aawp)")
    override val postContentRemoveSelectors: List<String> = listOf(
        ".ipit-native-comments-alert",
        ".ipit-ac-remove-ads",
        ".ipit-tts-player",
        ".ipit-tldr-box",
        ".ipit-source-pill-wrap",
        ".amazon-disclaimer",
        "#article-widget-area",
        ".social-sharing",
    )
}
