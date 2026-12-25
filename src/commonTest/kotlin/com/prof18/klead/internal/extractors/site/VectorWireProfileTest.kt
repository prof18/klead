package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VectorWireProfileTest {
    @Test
    fun `citations link to their sources and the lead image is kept without the source notes`() {
        val markdown = parseHtmlForTest(
            html = """
                <main><article class="vw-article">
                  <h1 class="vw-article-headline">Chip maker plans its own models</h1>
                  <figure class="vw-article-figure"><img src="/lead.jpg" alt="Lead" aria-hidden="true" width="1600" height="800"></figure>
                  <div class="vw-article-body"><div>
                    <div class="vw-mnote" id="mnote-1"><span>1</span>
                      <a class="vw-mnote-t" href="https://example.com/interview">Interview with the founder</a><span>Medium</span></div>
                    <p>The chip maker will train its own models, its founder said in a long interview on Tuesday<sup class="src-tag"><a href="#source-1">1</a>,<a href="#source-7">7</a></sup>.</p>
                    <p>The company already publishes open models for robotics and biology, and partners adapt them for their own products.</p>
                  </div></div>
                </article></main>
            """.trimIndent(),
            url = "https://vectorwire.ai/article/chip-maker-plans-its-own-models",
        ).content.requireMarkdown()

        assertTrue(markdown.contains("https://vectorwire.ai/lead.jpg"), markdown)
        assertTrue(markdown.contains("[1](https://example.com/interview"), markdown)
        assertTrue(markdown.contains("[7](#source-7"), markdown)
        assertFalse(markdown.contains("Interview with the founder"), markdown)
    }
}
