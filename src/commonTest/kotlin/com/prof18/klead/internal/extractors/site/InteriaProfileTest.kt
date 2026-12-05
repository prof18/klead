package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InteriaProfileTest {
    @Test
    fun `lead before the article is kept and teaser card sections are removed`() {
        val markdown = parseHtmlForTest(pageHtml(), "https://swiatseriali.interia.pl/seriale/x,nId,1").content
            .requireMarkdown()

        assertTrue(markdown.startsWith("Lead sentinel"))
        assertEquals(1, Regex("Lead sentinel").findAll(markdown).count())
        assertTrue(markdown.contains("Body section sentinel"))
        assertTrue(markdown.contains("Card inside body sentinel"))
        assertFalse(markdown.contains("More episodes sentinel"))
        assertFalse(markdown.contains("Teaser card sentinel"))
        assertFalse(markdown.contains("Second group sentinel"))
        assertFalse(markdown.contains("Linked teaser sentinel"))
        assertTrue(markdown.contains("Editorial update sentinel"))
        assertTrue(markdown.contains("Placeholder anchor sentinel"))
        assertTrue(markdown.contains("Linked prose sentinel"))
        assertTrue(markdown.contains("Wrapper text sentinel"))
        assertTrue(markdown.contains("https://example.com/editorial.jpg"))
    }

    @Test
    fun `prepended lead is sanitized`() {
        val html = pageHtml().replace(
            "Lead sentinel introduces the episode.",
            """Lead sentinel <a href="javascript:alert(1)" onclick="alert(2)">introduces</a> the episode.""",
        )
        val output = parseHtmlForTest(html, "https://swiatseriali.interia.pl/seriale/x,nId,1").content.requireHtml()

        assertTrue(output.contains("Lead sentinel"))
        assertFalse(output.contains("javascript:"))
        assertFalse(output.contains("onclick"))
    }

    @Test
    fun `cleanup is domain scoped`() {
        val markdown = parseHtmlForTest(pageHtml(), "https://example.com/story/").content.requireMarkdown()

        assertFalse(markdown.contains("Lead sentinel"))
        assertTrue(markdown.contains("Teaser card sentinel"))
    }

    private fun pageHtml() = """
        <html><head><title>Episode</title></head><body><main>
          <h1>Episode</h1>
          <p data-component-0="paragraph" class="ids-paragraph ids-paragraph--lead">Lead sentinel introduces the episode.</p>
          <article class="wrapper">
            <p class="ids-paragraph ids-paragraph--default">The first body paragraph describes the episode in enough detail to be the main article content of the page, with several sentences of plot.</p>
            <p class="ids-paragraph ids-paragraph--default">The second body paragraph continues the plot summary and adds more context about the characters and the hospital ward.</p>
            <div class="wrapper">
              <div data-component-0="article-subheader"><h2>Body section sentinel</h2></div>
              <p class="ids-paragraph ids-paragraph--default">A paragraph that belongs to the article body section and stays in the reader output.</p>
              <div data-component-0="card"><h3>Card inside body sentinel</h3></div>
            </div>
            <div class="wrapper">
              <div data-component-0="article-subheader"><h2>More episodes sentinel</h2></div>
              <div data-component-0="card"><article><h3>Teaser card sentinel</h3><span>Another episode teaser.</span></article></div>
              <div data-component-0="article-subheader"><h2>Second group sentinel</h2></div>
              <div data-component-0="card"><article><h3>Second teaser</h3></article></div>
              <div><div><a href="/odcinek-1"><article><h3>Linked teaser sentinel</h3></article></a></div></div>
            </div>
            <div class="wrapper">
              <div data-component-0="article-subheader"><h2>Update</h2></div>
              <article><p>Editorial update sentinel in a nested article.</p></article>
              <div data-component-0="card"><h3>Linked story</h3></div>
            </div>
            <div class="wrapper">
              <div data-component-0="article-subheader"><h2>Placeholder</h2></div>
              <a><article><p>Placeholder anchor sentinel</p></article></a>
              <a href="/story"><article><h3>Story</h3></article><p>Linked prose sentinel</p></a>
              <div data-component-0="card"><h3>Placeholder card</h3></div>
            </div>
            <div class="wrapper">Wrapper text sentinel
              <div data-component-0="article-subheader"><h2>Wrapper</h2></div>
              <div data-component-0="card"><h3>Wrapper card</h3></div>
            </div>
            <div class="wrapper">
              <div data-component-0="article-subheader"><h2>Gallery</h2></div>
              <figure><img src="https://example.com/editorial.jpg" alt=""></figure>
              <div data-component-0="card"><h3>Gallery card</h3></div>
            </div>
          </article>
        </main></body></html>
        """.trimIndent()
}
