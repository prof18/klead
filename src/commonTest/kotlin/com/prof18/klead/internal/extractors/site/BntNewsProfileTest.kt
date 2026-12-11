package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BntNewsProfileTest {
    @Test
    fun `lead video becomes its poster linked to the page`() {
        val markdown = parse("""<div class="top-news"><video><source src="https://bntnews.bg/v.mp4"></video></div>""")

        assertTrue(markdown.startsWith("[![Story title](https://bntnews.bg/lead.jpg)]($URL)"), markdown)
    }

    @Test
    fun `lead poster survives an article address that reads like page chrome`() {
        val lead = """<div class="top-news"><video></video></div>"""

        listOf("sponsor", "promo", "heroin").forEach { word ->
            val markdown = parse(lead, "https://bntnews.bg/news/$word-v-sofiya-1news.html")

            assertTrue(markdown.contains("https://bntnews.bg/lead.jpg"), "$word: $markdown")
        }
    }

    @Test
    fun `lead poster is not linked to an unsafe address`() {
        val html = pageHtml("""<div class="top-news"><video></video></div>""")
            .replace("<head>", """<head><link rel="canonical" href="$URL">""")

        val cleaned = parseHtmlForTest(html, "javascript:alert(1)").content.html.orEmpty()

        assertTrue(cleaned.contains("""<p><img src="https://bntnews.bg/lead.jpg" alt="Story title"></p>"""), cleaned)
        assertFalse(cleaned.contains("javascript:"), cleaned)
    }

    @Test
    fun `lazy lead video becomes its poster linked to the page`() {
        val markdown = parse(
            """<div class="top-news"><button data-video-src="https://bntnews.bg/v.mp4"><img src="/lead.jpg"></button></div>""",
        )

        assertTrue(markdown.startsWith("[![Story title](https://bntnews.bg/lead.jpg)]($URL)"), markdown)
    }

    @Test
    fun `lead photo is kept without a link`() {
        val markdown = parse("""<div class="top-news"><img src="https://bntnews.bg/lead.jpg"></div>""")

        assertTrue(markdown.startsWith("![Story title](https://bntnews.bg/lead.jpg)"), markdown)
    }

    @Test
    fun `article without lead media gets no image`() {
        val markdown = parse("""<div class="top-news"></div>""")

        assertTrue(markdown.startsWith("Opening sentinel"), markdown)
    }

    @Test
    fun `page chrome and related articles are dropped`() {
        val markdown = parse("""<div class="top-news"></div>""")

        assertTrue(markdown.contains("Closing sentinel"))
        assertFalse(markdown.contains("Save sentinel"))
        assertFalse(markdown.contains("Related sentinel"))
        assertFalse(markdown.contains("Most read sentinel"))
    }

    @Test
    fun `one sentence article keeps its lead and drops the page chrome`() {
        val html = """
            <html><head><meta property="og:image" content="https://bntnews.bg/lead.jpg"></head><body><main>
              <h1>Story title</h1>
              <div><span>Save sentinel</span></div>
              <div class="top-news"><video></video></div>
              <div class="txt-news"><p>Short sentinel is the whole story.</p></div>
              <h2>Most read sentinel</h2>
              ${"<p>A popular story listed below the article that is not part of it at all.</p>".repeat(8)}
            </main></body></html>
        """.trimIndent()

        val markdown = parseHtmlForTest(html, URL).content.requireMarkdown()

        assertEquals("[![](https://bntnews.bg/lead.jpg)]($URL)\n\nShort sentinel is the whole story.", markdown.trim())
    }

    @Test
    fun `lead image is domain scoped`() {
        val markdown = parse("""<div class="top-news"><video></video></div>""", "https://example.com/story.html")

        assertEquals(0, Regex("lead.jpg").findAll(markdown).count())
    }

    private fun parse(lead: String, url: String = URL): String =
        parseHtmlForTest(pageHtml(lead), url).content.requireMarkdown()

    private fun pageHtml(lead: String): String =
        """
        <html><head>
          <meta property="og:title" content="Story title">
          <meta property="og:image" content="https://bntnews.bg/lead.jpg">
        </head><body><main><div class="left-column">
          <h1>Story title</h1>
          <div class="under-title-info"><span>Save sentinel</span></div>
          $lead
          <div class="text-images-container txt-news"><div class="text-container">
            <p>Opening sentinel introduces the story with enough words to read as a real opening paragraph of news.</p>
            <p>The second paragraph continues the story with several more words, and it describes what happened
            before, during and after the press conference in some detail for the readers.</p>
            <p>Closing sentinel ends the story with a few more words about the questions that were asked.</p>
            <div class="connected-section"><h2>Related sentinel</h2><a href="/other.html">Other story</a></div>
          </div></div>
          <h2>Most read sentinel</h2>
          <p>A popular story listed below the article that is not part of it at all.</p>
        </div></main></body></html>
        """.trimIndent()

    private companion object {
        const val URL = "https://bntnews.bg/news/story-1news.html"
    }
}
