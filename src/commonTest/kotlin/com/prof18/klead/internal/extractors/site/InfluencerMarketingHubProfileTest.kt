package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InfluencerMarketingHubProfileTest {
    @Test
    fun `callout that shares the promo box id keeps its text`() {
        val markdown = parseHtmlForTest(
            html = """
                <main><article><div class="entry-content">
                  <h1>Fake follower checker</h1>
                  <p>Brands that work with creators want to know whether an audience is real before they pay for a post.</p>
                  <p>A checker looks at engagement, growth and account age, then gives the whole audience a single score.</p>
                  <div id="etpp_text">
                    <div class="etpp_text-mark"><p><strong>Common warning signals</strong></p></div>
                    <div class="etpp_text-content">
                      <p>Low-quality accounts often follow thousands of profiles while having very few followers.</p>
                    </div>
                  </div>
                  <div id="etpp_text" class="action">
                    <div class="etpp_ac-title etpp_ac-mobileText">Read also:</div>
                    <div class="etpp_action-content">
                      <div class="etpp_ac-title">Read also:</div>
                      <div class="etpp_ac-text"><p>Check out the <a href="/trackers/">Best Follower Trackers</a></p></div>
                      <a href="/trackers/">Check it out</a>
                    </div>
                  </div>
                  <p>Reviewing an account by hand still helps, because a score alone does not prove that followers were bought.</p>
                </div></article></main>
            """.trimIndent(),
            url = "https://influencermarketinghub.com/fake-follower-checker/",
        ).content.requireMarkdown()

        assertTrue(markdown.contains("often follow thousands of profiles"), markdown)
        assertFalse(markdown.contains("Read also"), markdown)
    }
}
