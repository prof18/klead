package com.prof18.klead.internal.extractors.site

import com.fleeksoft.ksoup.Ksoup
import com.prof18.klead.internal.dom.selectSafe
import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpiegelProfileTest {
    @Test
    fun `subscriber page keeps the photo and teaser without offers or share menu`() {
        val markdown = parse(pageHtml(body = ""))

        assertEquals(1, Regex("""!\[""").findAll(markdown).count())
        assertTrue(markdown.contains("opener-wide"))
        assertTrue(markdown.contains("Teaser sentinel"))
        assertFalse(markdown.contains("Offer sentinel"))
        assertFalse(markdown.contains("Share sentinel"))
        assertFalse(markdown.contains("Gift sentinel"))
        assertFalse(markdown.contains("Summary sentinel"))
    }

    @Test
    fun `photo has no phone placeholder or enlarge button`() {
        val html = parseHtmlForTest(pageHtml(body = BODY), SPIEGEL_URL).content.requireHtml()

        assertTrue(html.contains("opener-wide"))
        assertFalse(html.contains("sizes="))
        assertFalse(html.contains("Enlarge sentinel"))
    }

    @Test
    fun `article body and inline photo are kept once`() {
        val markdown = parse(pageHtml(body = BODY))

        assertTrue(markdown.contains("Body sentinel"))
        assertTrue(markdown.contains("inline-wide.jpg"))
        assertFalse(markdown.contains("inline-phone.jpg"))
        assertTrue(markdown.contains("Caption sentinel"))
        assertFalse(markdown.contains("Offer sentinel"))
    }

    @Test
    fun `photo inside a button is kept`() {
        val figure = """<figure><button><img src="https://cdn.example/zoom.jpg" width="960"></button></figure>"""

        assertTrue(parse(pageHtml(body = BODY + figure)).contains("zoom.jpg"))
    }

    @Test
    fun `phone variant selectors match their markup`() {
        val document = Ksoup.parse(pageHtml(body = BODY))

        val removed = SpiegelProfile.preContentRemoveSelectors.filter { "md" in it }.flatMap { document.selectSafe(it) }

        assertEquals(2, removed.size)
        assertTrue(removed.all { "-phone.jpg" in it.outerHtml() && "-wide" !in it.outerHtml() })
    }

    @Test
    fun `cleanup is domain scoped`() {
        val markdown = parse(pageHtml(body = BODY), url = "https://example.com/story")

        assertFalse(markdown.contains("inline-wide.jpg"))
        assertTrue(markdown.contains("Offer sentinel"))
    }

    private fun parse(html: String, url: String = SPIEGEL_URL): String =
        parseHtmlForTest(html, url).content.requireMarkdown()

    private fun pageHtml(body: String): String =
        """
        <html><head><title>Story - DER SPIEGEL</title></head><body><main>
        <article>
          <div data-area="presentation_element>highlight-intro-image">
            <div class="sm:hidden"><picture>
              <source srcset="https://cdn.example/opener-wide.webp 1024w" sizes="(max-width: 719px) 1px" type="image/webp">
              <img data-image-el="img" src="https://cdn.example/opener-wide.jpg" width="1024" height="683" alt="">
            </picture></div>
            <div class="lg:hidden md:hidden"><picture>
              <img data-image-el="img" src="https://cdn.example/opener-phone.jpg" width="520" height="391" alt="">
            </picture></div>
          </div>
          <header data-area="intro"><h2>Teaser sentinel asks the reader a question</h2></header>
          <div data-article-el="body">
            <aside><div data-area="feature-bar">
              <ul><li><a href="https://social.example/">Share sentinel</a></li></ul>
            </div></aside>
            <section>
              <section data-is-unsupported-smartarticle-summary-hidden><p>Summary sentinel</p></section>
              <div data-sara-component='{"name":"gift-box"}' aria-hidden="true"><p>Gift sentinel</p></div>
              <div data-area="body">
                $body
                <div data-area="paywall">
                  <h3>Offer sentinel</h3><p>Four weeks of access to every article for one euro.</p>
                </div>
              </div>
            </section>
          </div>
        </article>
        </main></body></html>
        """.trimIndent()

    private companion object {
        const val SPIEGEL_URL = "https://www.spiegel.de/kultur/story-a-1"

        val BODY =
            """
            <p>Body sentinel opens the story with enough words to be read as a real paragraph, and it goes on to
            describe the people involved, the place where they met and what they decided to do afterwards.</p>
            <figure>
              <picture><img data-image-el="img" class="w-full sm:hidden" alt="Inline"
                src="https://cdn.example/inline-wide.jpg" width="960" height="640"></picture>
              <picture><img data-image-el="img" class="w-full md:hidden lg:hidden" alt="Inline"
                src="https://cdn.example/inline-phone.jpg" width="520" height="391"></picture>
              <button type="button"><span class="sr-only">Enlarge sentinel</span></button>
              <figcaption>Caption sentinel</figcaption>
            </figure>
            <p>The second paragraph continues with more detail, so that the article is long enough to be selected
            as the main content of the page without any help from the surrounding navigation or the footer.</p>
            """.trimIndent()
    }
}
