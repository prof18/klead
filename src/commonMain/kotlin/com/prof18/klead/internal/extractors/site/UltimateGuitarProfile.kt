package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.extractors.ExtractorMetadata
import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext
import com.prof18.klead.internal.json.parseToJsonElementOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

// Ultimate Guitar renders its pages with script: the served HTML is an empty shell, and the article
// markup ships as an HTML string inside the JSON of the `.js-store` element's data-content attribute.
internal object UltimateGuitarProfile : DomExtractor {
    override val id: String = "ultimate-guitar"
    override val domains: Set<String> = setOf("ultimate-guitar.com")

    override fun extract(context: DomExtractorContext): ExtractorResult? {
        val storeJson = context.document.selectFirst(".js-store[data-content]")?.attr("data-content") ?: return null
        val store = JSON.parseToJsonElementOrNull(storeJson) as? JsonObject ?: return null
        val pageHtml = store.stringAt("store", "page", "data", "content") ?: return null
        val page = Ksoup.parseBodyFragment(pageHtml, context.url.orEmpty())
        val body = page.selectFirst(ARTICLE_BODY)?.takeIf { it.hasText() } ?: return null
        body.select(VIDEO_PREVIEW).forEach { preview ->
            val videoId = preview.attr("data-id").trim()
            if (YOUTUBE_ID.matches(videoId)) {
                preview.replaceWith(Element("iframe").attr("src", "https://www.youtube.com/embed/$videoId"))
            } else {
                preview.remove()
            }
        }

        val article = Element("article")
        page.selectFirst(HERO_DECK)?.let { deck -> article.appendChild(deck) }
        page.selectFirst(HERO_IMAGE)?.let { image -> article.appendChild(image) }
        article.appendChild(body)
        return ExtractorResult(
            contentHtml = article.outerHtml(),
            metadata = ExtractorMetadata(
                title = page.selectFirst("h1.ug-h1")?.text()?.trim()?.ifBlank { null },
                // Metadata is read from the returned fragment, so the page's own tags are passed on here.
                author = page.selectFirst(AUTHOR)?.text()?.trim()?.ifBlank { null },
                site = "Ultimate Guitar",
                description = context.document.metaContent("og:description"),
            ),
        )
    }

    private const val ARTICLE_BODY = ".ug-article-wrapper > section.ug-article"
    private const val HERO_DECK = "header.ug-hero-header > p"
    private const val HERO_IMAGE = "figure.ug-article--hero-img"
    private const val AUTHOR = ".ug-article-info .right_avatar_user_name a[href*=/author/]"
    private const val VIDEO_PREVIEW = "section.ug-video-preview[data-service=youtube]"
    private val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")

    private val JSON = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
}
