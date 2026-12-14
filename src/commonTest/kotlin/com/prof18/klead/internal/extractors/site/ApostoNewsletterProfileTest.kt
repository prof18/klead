package com.prof18.klead.internal.extractors.site

import com.prof18.klead.KleadOutput
import com.prof18.klead.parseHtmlForTest
import com.prof18.klead.testOptions
import kotlin.test.Test
import kotlin.test.assertTrue

class ApostoNewsletterProfileTest {
    @Test
    fun `mentions of sponsor content inside an editorial card are not filtered`() {
        val result = parseHtmlForTest(
            html = """
                <table class="channel-card">
                  <tr><td class="card-content">
                    <a href="https://link.apos.to/story">Publisher evidence</a>
                    <p>This editorial analysis has enough detail for the extractor to identify it as newsletter content.</p>
                    <p>The article explains the SPONSORLU: label used by other cards and why readers should recognize the distinction.</p>
                  </td></tr>
                </table>
            """.trimIndent(),
            url = "https://kill-the-newsletter.com/feeds/example/entries/editorial.html",
            options = testOptions(outputs = setOf(KleadOutput.HTML, KleadOutput.MARKDOWN), debug = true),
        )

        assertTrue(result.content.requireMarkdown().contains("SPONSORLU: label used by other cards"))
        assertTrue((result.debug["extractorIds"] as List<*>).contains("aposto-newsletter"))
    }
}
