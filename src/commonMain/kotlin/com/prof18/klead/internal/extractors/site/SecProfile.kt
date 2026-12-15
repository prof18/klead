package com.prof18.klead.internal.extractors.site

/** EDGAR filing index pages. The banner heading is positioned over the page and would cover the reader's own header. */
internal object SecProfile : com.prof18.klead.extractors.Extractor {
    override val id: String = "sec"
    override val domains: Set<String> = setOf("sec.gov")
    override val postContentRemoveSelectors: List<String> = listOf(
        "#header > div[style*=absolute]:has(> h1, > h2)",
        "#seriesDiv > #interactiveDataBtn",
    )
}
