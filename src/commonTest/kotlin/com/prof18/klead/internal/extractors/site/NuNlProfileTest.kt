package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NuNlProfileTest {
    @Test
    fun `lead photo is kept without the repeated title and author card`() {
        val markdown = parseHtmlForTest(pageHtml(), "https://www.nu.nl/voetbal/1/story.html").content.requireMarkdown()

        assertEquals(1, Regex("lead-photo.jpg").findAll(markdown).count())
        assertFalse(markdown.contains("Header title sentinel"))
        assertFalse(markdown.contains("author-portrait.jpg"))
        assertFalse(markdown.contains("Author role sentinel"))
        assertTrue(markdown.contains("Lead sentinel"))
        assertTrue(markdown.contains("Body sentinel"))
        assertTrue(markdown.contains("inline-photo.jpg"))
        assertTrue(markdown.contains("Inline caption sentinel"))
        assertFalse(markdown.contains("decoration.jpg"))
    }

    @Test
    fun `cleanup is domain scoped`() {
        val markdown = parseHtmlForTest(pageHtml(), "https://example.com/story.html").content.requireMarkdown()

        assertFalse(markdown.contains("lead-photo.jpg"))
        assertTrue(markdown.contains("Author role sentinel"))
    }

    private fun pageHtml(): String =
        """
        <html><head><title>Header title sentinel | NU.nl</title></head><body>
        <article class="blocks-container-article article container-block">
          <div class="block-wrapper" data-block="ImageBlock">
            <figure class="app-figure image-header-block">
              <div class="app-figure__img"><img src="https://images.nu.nl/lead-photo.jpg" alt="Lead photo" aria-hidden="true"></div>
              <figcaption><h1 class="image-header-block__title">Header title sentinel</h1></figcaption>
            </figure>
          </div>
          <div class="block-wrapper" data-block="TextBlock">
            <div class="text-block text-block--sized-image">
              <div class="text-block__prefix-image"><img src="https://images.nu.nl/author-portrait.jpg" alt="Author"></div>
              <div class="text-block__content author"><strong><a href="/redacteur/author">Author</a></strong><br>Author role sentinel</div>
            </div>
          </div>
          <div class="block-wrapper" data-block="TextBlock">
            <div class="text-block"><div class="text-block__content paragraph paragraph--lead">
              <div>Lead sentinel introduces the story with enough words to read as a real opening paragraph.</div>
            </div></div>
          </div>
          <div class="block-wrapper" data-block="TextBlock">
            <div class="text-block"><div class="text-block__content paragraph">
              <p>Body sentinel continues the story with several more words, so that the article is long enough to be
              selected, and it describes what happened before, during and after the match in some detail.</p>
            </div></div>
          </div>
          <div class="block-wrapper" data-block="ImageBlock">
            <figure class="app-figure">
              <img src="https://images.nu.nl/inline-photo.jpg" alt="Inline photo">
              <figcaption>Inline caption sentinel</figcaption>
            </figure>
          </div>
          <img src="https://images.nu.nl/decoration.jpg" alt="" aria-hidden="true">
        </article>
        </body></html>
        """.trimIndent()
}
