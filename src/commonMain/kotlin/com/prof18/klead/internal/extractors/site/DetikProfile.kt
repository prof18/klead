package com.prof18.klead.internal.extractors.site

import com.prof18.klead.extractors.Extractor

internal object DetikProfile : Extractor {
    override val id: String = "detik"
    override val domains: Set<String> = setOf("detik.com")
    override val postContentRemoveSelectors: List<String> = listOf(
        // Like, comment, share and bookmark bar, with the bordered box around it.
        "div:has(> .sa-actions)",
        "div:has(> social-actions)",
        // Ad slots between paragraphs, labelled "ADVERTISEMENT" and "SCROLL TO CONTINUE WITH CONTENT".
        ".parallaxindetail",
        ".staticdetail_container",
        // Inline "Baca juga" (read also) links.
        "table.linksisip",
        // Next-page button and "Halaman 2 dari 2" counter; every page is already in the document.
        "#box-simplified",
        // "Anda menyukai artikel ini" and "Artikel disimpan" confirmations.
        ".wrap-toast",
    )
}
