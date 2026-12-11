package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.RemovalRecord
import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.dom.isDangerousUrl
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object BntNewsProfile : DomExtractor {
    override val id: String = "bntnews"
    override val domains: Set<String> = setOf("bntnews.bg")
    override val postContentRemoveSelectors: List<String> = listOf(".connected-section")

    // Pins the body even when it is too short for a preferred selector: video news can be a single sentence.
    override fun extract(context: DomExtractorContext): ExtractorResult? {
        val body = context.document.selectFirst(ParsedSelectors[ARTICLE_BODY]) ?: return null
        return if (body.hasText()) ExtractorResult(contentSelector = ARTICLE_BODY) else null
    }

    // The lead photo or video sits above the article body. A video is replaced by its poster.
    override fun preProcess(content: Element, context: DomExtractorContext) {
        if (!content.`is`(ParsedSelectors[ARTICLE_BODY])) return
        context.document.selectFirst(ParsedSelectors[LEAD_MEDIA]) ?: return
        val imageUrl = context.document.metaContent("og:image") ?: return
        val image = Element("img").attr("src", imageUrl).attr("alt", context.document.metaContent("og:title").orEmpty())
        content.prependChild(Element("p").appendChild(image))
    }

    // The poster links to the page, where the video plays. Linked any earlier, an address with a word like "promo"
    // would get it removed as page chrome.
    override fun postProcess(content: Element, context: DomExtractorContext, debug: MutableList<RemovalRecord>) {
        val pageUrl = context.url?.takeUnless { isDangerousUrl(it, allowDataImage = false) } ?: return
        context.document.selectFirst(ParsedSelectors[LEAD_VIDEO]) ?: return
        val poster = content.selectFirst(ParsedSelectors[LEAD_IMAGE]) ?: return
        val link = Element("a").attr("href", pageUrl)
        poster.replaceWith(link)
        link.appendChild(poster)
    }

    private const val ARTICLE_BODY = ".txt-news"
    private const val LEAD_MEDIA = ".top-news:has(img, video)"
    private const val LEAD_VIDEO = ".top-news:has(video, [data-video-src])"
    private const val LEAD_IMAGE = "$ARTICLE_BODY > p:first-child > img"
}
