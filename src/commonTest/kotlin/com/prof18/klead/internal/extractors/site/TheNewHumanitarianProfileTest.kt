package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TheNewHumanitarianProfileTest {
    @Test
    fun `short story keeps its body without the read more box`() {
        val markdown = parseHtmlForTest(
            html = """
                <main><article>
                  <header>
                    <h1>Aid flights resume</h1>
                    <p>Relief flights returned to the region this week, months after fighting closed the only airport.</p>
                    <figure><img src="/plane.jpg" width="1000" height="563" alt="Plane"><figcaption>
                      Workers unload sacks of grain from the first relief plane to land in the town since the spring,
                      while families who walked in from nearby villages wait behind a rope at the edge of the runway
                      for their names to be read out.
                    </figcaption></figure>
                  </header>
                  <section class="article__bulk"><div class="article__body">
                    <aside><div class="read-more-block">
                      <h4>Read more about...</h4><a href="/tags/aid-flights">Aid flights</a>
                    </div></aside>
                    <div>
                      <p>Two cargo planes landed on Monday, the first since the airport closed in early spring.</p>
                      <p>Agencies said the <a href="/report">food on board</a> would last the town about a week.</p>
                    </div>
                  </div></section>
                </article></main>
            """.trimIndent(),
            url = "https://www.thenewhumanitarian.org/news/2026/12/01/aid-flights-resume",
        ).content.requireMarkdown()

        assertTrue(markdown.contains("Two cargo planes landed on Monday"), markdown)
        assertTrue(markdown.contains("would last the town about a week"), markdown)
        assertFalse(markdown.contains("Read more about"), markdown)
    }
}
