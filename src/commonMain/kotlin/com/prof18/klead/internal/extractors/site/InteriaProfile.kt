package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.nodes.Element
import com.prof18.klead.internal.dom.ParsedSelectors
import com.prof18.klead.internal.dom.deepCopy
import com.prof18.klead.internal.dom.removeAllBatched
import com.prof18.klead.internal.extractors.DomExtractor
import com.prof18.klead.internal.extractors.DomExtractorContext

internal object InteriaProfile : DomExtractor {
    override val id: String = "interia"
    override val domains: Set<String> = setOf("interia.pl")

    // Runs before sanitizing and the removal pipeline, so the prepended lead goes through both.
    override fun preProcess(content: Element, context: DomExtractorContext) {
        removeRelatedCardSections(content)
        prependLead(content, context)
    }

    // Interia renders the article lead as a sibling just before the <article> that holds the body.
    private fun prependLead(content: Element, context: DomExtractorContext) {
        val lead = context.document.selectFirst(ParsedSelectors[LEAD_SELECTOR]) ?: return
        val leadText = lead.text().trim()
        if (leadText.isBlank() || content.text().containsBounded(leadText)) return
        content.prependChild(lead.deepCopy())
    }

    // A page-supplied needle must not make the lookup O(page * lead): compare bounded anchors of a long lead.
    private fun String.containsBounded(needle: String): Boolean = if (needle.length <= LEAD_ANCHOR_LENGTH) {
        contains(needle)
    } else {
        contains(needle.take(LEAD_ANCHOR_LENGTH)) && contains(needle.takeLast(LEAD_ANCHOR_LENGTH))
    }

    // A section headed by a subheader ("Więcej odcinków") that holds only teaser cards: outside its subheaders and
    // cards there is no text and no media.
    private fun removeRelatedCardSections(content: Element) {
        val sections = content.select(ParsedSelectors[SUBHEADER_SELECTOR])
            .groupBy { it.parent() }
            .mapNotNull { (section, subheaders) ->
                section?.takeIf { it !== content && it.isTeaserOnly(subheaders.toHashSet()) }
            }
        removeAllBatched(sections)
    }

    private fun Element.isTeaserOnly(subheaders: Set<Element>): Boolean {
        if (ownText().isNotBlank()) return false
        var hasCard = false
        val pending = ArrayDeque(children())
        while (pending.isNotEmpty()) {
            val element = pending.removeLast()
            when {
                element in subheaders -> Unit
                element.isTeaserCard() -> hasCard = true
                element.ownText().isNotBlank() || element.normalName() in MEDIA_TAGS -> return false
                else -> pending.addAll(element.children())
            }
        }
        return hasCard
    }

    // A marked card, or a linked teaser: the later cards of a list are a link that wraps only an <article>.
    private fun Element.isTeaserCard(): Boolean = attr("data-component-0") == "card" || isLinkedArticle()

    private fun Element.isLinkedArticle(): Boolean = normalName() == "a" && hasAttr("href") && ownText().isBlank() &&
        children().singleOrNull()?.normalName() == "article"

    private const val LEAD_SELECTOR = """p.ids-paragraph--lead[data-component-0="paragraph"]"""
    private const val SUBHEADER_SELECTOR = """[data-component-0="article-subheader"]"""
    private const val LEAD_ANCHOR_LENGTH = 120
    private val MEDIA_TAGS = setOf("img", "picture", "video", "audio", "iframe", "embed", "object", "svg")
}
