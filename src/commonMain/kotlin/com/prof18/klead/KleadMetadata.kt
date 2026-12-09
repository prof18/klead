package com.prof18.klead

data class KleadMetadata(
    val title: String?,
    val description: String?,
    val favicon: String?,
    val image: String?,
    val author: String?,
    val site: String?,
    val language: String? = null,
    /**
     * True when the content is known to be the complete story, so a short result is not page chrome:
     * a site extractor chose it, or a short generic result contains the page's full schema.org `articleBody`.
     */
    val fromSiteProfile: Boolean = false,
)
