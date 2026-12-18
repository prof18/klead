package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KommersantProfileTest {
    @Test
    fun `one paragraph news item keeps its body without the market ticker`() {
        val ticker = (1..20).joinToString("") { """<li><span>Index $it</span><div>1 0$it,5</div></li>""" }
        val html = """
            <html><body><main><div class="doc-main">
              <div class="financial-index-block"><a href="/indices"><ul>$ticker</ul></a></div>
              <div class="doc-body"><div class="doc-body__content">
                <div class="doc-text-block"><p class="doc-text-block__paragraph">$SHORT_ITEM</p></div>
              </div></div>
            </div></main></body></html>
        """.trimIndent()

        val markdown = parseHtmlForTest(html, "https://www.kommersant.ru/doc/1").content.requireMarkdown()

        assertEquals(SHORT_ITEM, markdown.trim())
    }

    private companion object {
        const val SHORT_ITEM = "Short sentinel is the whole news item, a single sentence about a court ruling in Moscow today."
    }
}
