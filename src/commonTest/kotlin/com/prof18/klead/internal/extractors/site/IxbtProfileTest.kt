package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals

class IxbtProfileTest {
    @Test
    fun `one paragraph news item keeps its body without the comments and news feed`() {
        val comments = (1..6).joinToString("") {
            """<div class="space-y-4"><p>Reader comment number $it says the news is great and adds more words.</p></div>"""
        }
        val feed = (1..20).joinToString("") {
            """<div class="group"><span>08:0$it</span><a href="/news/$it">Other headline number $it about chips</a></div>"""
        }
        val html = """
            <html><body><main><section><div class="main-content"><div class="publication-container">
              <article class="pubcontainer" itemscope itemtype="https://schema.org/NewsArticle"><div>
                <header><h1 itemprop="headline">Title</h1></header>
                <div id="publication-1" itemprop="articleBody" class="prose"><p>$SHORT_ITEM</p></div>
              </div></article>
              <section class="comment-tone"><div id="comments1"></div>$comments</section>
            </div><div id="newsBlock"><div>$feed</div></div></div></section></main></body></html>
        """.trimIndent()

        val markdown = parseHtmlForTest(html, "https://www.ixbt.com/news/2026/12/20/x.html").content.requireMarkdown()

        assertEquals(SHORT_ITEM, markdown.trim())
    }

    private companion object {
        const val SHORT_ITEM = "Short sentinel is the whole news item, a single sentence about a satellite operator in Sudan."
    }
}
