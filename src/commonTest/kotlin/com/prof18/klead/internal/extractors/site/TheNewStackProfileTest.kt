package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TheNewStackProfileTest {
    private val filler = "The paragraph goes on with enough plain words to read as a real part of the story. ".repeat(4)

    @Test
    fun `article column is kept without site chrome and sponsor blocks`() {
        val markdown = parseHtmlForTest(pageHtml(), "https://thenewstack.io/story/").content.requireMarkdown()

        assertTrue(markdown.contains("Excerpt sentinel"))
        assertTrue(markdown.contains("lead-photo.jpg"))
        assertTrue(markdown.contains("Body sentinel"))
        assertTrue(markdown.contains("Closing sentinel"))
        listOf(
            "Newsletter form sentinel",
            "Breadcrumb sentinel",
            "Byline sentinel",
            "Sponsor note sentinel",
            "Trending sentinel",
            "Roadmap sentinel",
            "Channel sentinel",
            "Author bio sentinel",
            "Sidebar sentinel",
        ).forEach { chrome -> assertFalse(markdown.contains(chrome), chrome) }
    }

    private fun pageHtml(): String =
        """
        <html><head><title>Story title - The New Stack</title></head><body>
        <div id="tns-subscribe"><p>Newsletter form sentinel. $filler</p></div>
        <div id="tns-post">
          <div class="content-column content-column-post-body">
            <div id="tns-post-headline">
              <div id="tns-post-headline-breadcrumb"><span class="breadcrumb">Breadcrumb sentinel</span></div>
              <div id="tns-post-headline-title">
                <h1 class="title">Story title</h1>
                <div class="post-excerpt">Excerpt sentinel sums up the story in one sentence.</div>
              </div>
              <div id="tns-post-headline-byline"><span class="date">Byline sentinel</span></div>
            </div>
            <div id="tns-post-key-media">
              <img src="https://cdn.thenewstack.io/lead-photo.jpg" alt="Lead" width="1024" height="683">
            </div>
            <div id="tns-post-body"><div class="row">
              <div class="copy-column"><div id="tns-post-body-content">
                <p>Body sentinel. $filler</p>
                <p>Closing sentinel. $filler</p>
                <div class="tns-sponsor-note injected">Sponsor note sentinel</div>
                <div class="tns-trending-stories-block inline">Trending sentinel</div>
                <a class="tns-roadmap-card" href="https://roadmap.sh/x">Roadmap sentinel</a>
                <template class="youtube-subscribe-block-template"><a href="/yt">Channel sentinel</a></template>
                <div class="tns-post-body-content-author">Author bio sentinel</div>
              </div></div>
              <div class="sidebar-column"><div id="tns-post-body-sidebar">Sidebar sentinel</div></div>
            </div></div>
          </div>
        </div>
        </body></html>
        """.trimIndent()
}
