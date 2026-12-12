package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UltimateGuitarProfileTest {
    @Test
    fun `article is read from the store JSON`() {
        val markdown = parse(storePage(articleHtml()))

        assertTrue(markdown.startsWith("Deck sentinel"), markdown)
        assertTrue(markdown.contains("Opening sentinel"), markdown)
        assertTrue(markdown.contains("Closing sentinel"), markdown)
        assertFalse(markdown.contains("Related sentinel"), markdown)
        assertFalse(markdown.contains("Author sentinel"), markdown)
    }

    @Test
    fun `hero image leads the article`() {
        val markdown = parse(storePage(articleHtml()))

        assertTrue(markdown.contains("![Hero](https://www.ultimate-guitar.com/static/hero.jpg)"), markdown)
        assertTrue(markdown.indexOf("hero.jpg") < markdown.indexOf("Opening sentinel"), markdown)
    }

    @Test
    fun `page description and byline are kept as metadata`() {
        val metadata = parseHtmlForTest(storePage(articleHtml()), URL).metadata

        assertEquals("Description sentinel", metadata.description)
        assertEquals("Writer Sentinel", metadata.author)
        assertEquals("Story title", metadata.title)
    }

    @Test
    fun `youtube preview becomes the video embed`() {
        val markdown = parse(storePage(articleHtml(youtubeId = "Lw6_IWYA9vU")))

        assertTrue(markdown.contains("https://www.youtube.com/watch?v=Lw6_IWYA9vU"), markdown)
        assertFalse(markdown.contains("YouTube preview picture"), markdown)
    }

    @Test
    fun `youtube preview with a malformed id is dropped`() {
        val markdown = parse(storePage(articleHtml(youtubeId = "bad id")))

        assertFalse(markdown.contains("youtube"), markdown)
        assertTrue(markdown.contains("Closing sentinel"), markdown)
    }

    @Test
    fun `malformed store leaves the page to the generic pipeline`() {
        val html = """<html><body><div class="js-store" data-content="{not json"></div>$PLAIN_ARTICLE</body></html>"""

        assertTrue(parse(html).contains("Plain sentinel"))
    }

    @Test
    fun `profile is domain scoped`() {
        val markdown = parse(storePage(articleHtml()), "https://example.com/news/story")

        assertFalse(markdown.contains("Opening sentinel"), markdown)
    }

    private fun parse(html: String, url: String = URL): String = parseHtmlForTest(html, url).content.requireMarkdown()

    private fun storePage(content: String): String {
        val data = buildJsonObject { put("content", JsonPrimitive(content)) }
        val store = buildJsonObject {
            put("store", buildJsonObject { put("page", buildJsonObject { put("data", data) }) })
        }.toString()
        val attribute = store.replace("&", "&amp;").replace("\"", "&quot;")
        return """<html><head><title>Story title | Ultimate Guitar</title>
            <meta property="og:description" content="Description sentinel"></head><body>
            <div class="js-store" data-content="$attribute"></div>$PLAIN_ARTICLE</body></html>"""
    }

    private fun articleHtml(youtubeId: String? = null): String {
        val video = youtubeId?.let {
            """<figure><section class="ug-video-preview" data-service="youtube" data-id="$it"><img data-src="/p.jpg" alt="YouTube preview picture"></section></figure>"""
        }
        return """
            <main class="ug-layout"><section class="js-article-container"><section class="ug-layout--content">
              <header class="ug-hero-header"><h1 class="ug-h1">Story title</h1><p>Deck sentinel quotes the story.</p></header>
              <section class="ug-article-info"><div class="right_avatar_user_name">
                <a href="https://www.ultimate-guitar.com/author/x">Writer Sentinel</a><a href="/news/editorial/">Author sentinel</a>
              </div></section>
              <figure class="ug-article--hero-img"><img src="https://www.ultimate-guitar.com/static/hero.jpg" alt="Hero"></figure>
              <div class="ug-article-wrapper"><section class="ug-article ug-article__pre">
                <p>Opening sentinel introduces the story with enough words to read as a real opening paragraph.</p>
                <p>The second paragraph continues the story & describes what was said in an interview "in quotes".</p>
                ${video.orEmpty()}
                <p>Closing sentinel ends the story with a few more words.</p>
              </section></div>
            </section><aside><article class="ug-featured"><p>Related sentinel story.</p></article></aside></section></main>
            """.trimIndent()
    }

    private companion object {
        const val URL = "https://www.ultimate-guitar.com/news/general_music_news/story"
        const val PLAIN_ARTICLE = "<article><h1>Plain title</h1>" +
            "<p>Plain sentinel paragraph has enough words to be read as the body of an ordinary article page.</p>" +
            "<p>A second plain paragraph keeps going with more words so the generic pipeline picks it up.</p></article>"
    }
}
