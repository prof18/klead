package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object SpiegelProfile : DomExtractor {
    override val id: String = "spiegel"
    override val domains: Set<String> = setOf("spiegel.de")

    // Subscriber-only pages carry so little text that the retries without hidden-element and partial-selector
    // removal win, so the page chrome has to be removed here by name.
    override val preContentRemoveSelectors: List<String> = listOf(
        "[data-area=paywall]",
        "aside:has([data-area=feature-bar])",
        "[data-area=preferred-sources]",
        "[data-sara-component*=gift-box]",
        "[data-is-unsupported-smartarticle-summary-hidden]",
        // "Bild vergrößern" (enlarge image) button over a photo.
        "figure button:not(:has(img))",
        // Phone variant of a photo, next to the wide one.
        "picture:has(> img.md\\:hidden)",
        ".md\\:hidden:has(picture > img[data-image-el])",
    )

    // The wide variant of a photo is only hidden on phones, which still reads as a hidden element. Its `sizes`
    // also asks for a 1px image on phones, which selects the blank placeholder in `srcset`.
    override fun preProcess(content: Element, context: DomExtractorContext) {
        content.select(ParsedSelectors[PHOTO_SELECTOR]).forEach { photo ->
            photo.removeClass(HIDDEN_ON_PHONES_CLASS)
            photo.parents().firstOrNull { it.hasClass(HIDDEN_ON_PHONES_CLASS) }?.removeClass(HIDDEN_ON_PHONES_CLASS)
            photo.removeAttr("sizes")
            photo.siblingElements().forEach { it.removeAttr("sizes") }
        }
    }

    private const val PHOTO_SELECTOR = "picture > img[data-image-el]"
    private const val HIDDEN_ON_PHONES_CLASS = "sm:hidden"
}
