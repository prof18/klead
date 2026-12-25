package com.prof18.klead.internal.removal

import com.fleeksoft.ksoup.Ksoup
import com.prof18.klead.RemovalRecord
import com.prof18.klead.extractors.Extractor
import com.prof18.klead.parseHtmlForTest
import com.prof18.klead.testOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RemovalPipelineTest {
    @Test
    fun `icon-only share and script links are removed while labelled and navigating icon links stay`() {
        val document = Ksoup.parse(
            """
            <article>
              <div class="ind-social-ul">
                <span><a href="https://api.whatsapp.com/send?text=Story"><svg viewBox="0 0 52 52"><path d="M0 0" /></svg></a></span>
                <span><a href="https://twitter.com/intent/tweet?url=https%3A%2F%2Fexample.com"><svg viewBox="0 0 24 24"><path d="M0 0" /></svg></a></span>
                <span><a href="javascript:void(0)" aria-label="link"><svg viewBox="0 0 425 425"><path d="M0 0" /></svg></a></span>
                <span><a aria-label="Copy link"><svg viewBox="0 0 425 425"><path d="M0 0" /></svg></a></span>
                <div role="button" aria-label="Copy"><svg viewBox="0 0 16 16"><path d="M0 0" /></svg></div>
              </div>
              <p>The court said the age limit needs review. Read the <a href="https://twitter.com/intent/tweet?text=Quote">quote on X</a> for context.</p>
              <p><a href="https://example.com/chart"><svg viewBox="0 0 100 100"><path d="M0 0" /></svg></a></p>
              <div role="button" aria-label="Enlarge chart" class="chart"><svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" /></svg></div>
              <a href="javascript:void(0)" class="lightbox"><svg viewBox="0 0 100 100"><rect width="10" height="40" /></svg></a>
              <p>The case is posted to November 24 for further consideration.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select("""a[href*="whatsapp.com/send"]""").isEmpty())
        assertTrue(article.select("""a[href^="javascript:"][aria-label], [aria-label*="Copy"]""").isEmpty())
        assertTrue(article.select("""a[href*="intent/tweet?url"]""").isEmpty())
        assertNotNull(article.selectFirst("""a[href*="intent/tweet?text=Quote"]"""))
        assertNotNull(article.selectFirst("""a[href="https://example.com/chart"] svg"""))
        assertNotNull(article.selectFirst("""[aria-label="Enlarge chart"] circle"""))
        assertNotNull(article.selectFirst("a.lightbox rect"))
        assertTrue(article.text().contains("The case is posted to November 24 for further consideration."))
    }

    @Test
    fun `toggle switch labels are removed with their switch while other control labels stay`() {
        val document = Ksoup.parse(
            """
            <article>
              <div class="transcript-toggle">
                <label for="transcript-toggle">Display dialogue text</label>
                <input id="transcript-toggle" type="checkbox" role="switch">
              </div>
              <label class="theme">Dark mode <input type="checkbox" role="switch"></label>
              <p>Lions wrote a commentary on the Unix kernel source.<label for="sn-1" class="margin-toggle">1</label><input type="checkbox" id="sn-1" class="margin-toggle"></p>
              <label for="missing-control">Volume 2</label>
              <p>Sixth Edition source<label for="fr-1" class="footref">2</label><input type="checkbox" role="switch" id="fr-1"></p>
              <p>The notes circulated among universities for two decades.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertFalse(article.text().contains("Display dialogue text"))
        assertFalse(article.text().contains("Dark mode"))
        assertNotNull(article.selectFirst("""label[for="sn-1"]"""))
        assertNotNull(article.selectFirst("""label[for="missing-control"]"""))
        assertNotNull(article.selectFirst("""label[for="fr-1"]"""))
        assertTrue(article.text().contains("The notes circulated among universities for two decades."))
    }

    @Test
    fun `favorite post widget is removed without matching article text or similar classes`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Use Add to favorites to save an article for later reading.</p>
              <div class="mbfp-btn active" data-add="Add to favorites">
                <svg><path d="M0 0" /></svg>
                <div class="mbfp-text"><span>Salva nei preferiti</span><span>12</span></div>
              </div>
              <div class="mbfp-btn-description">An explanation of the favorites feature.</div>
              <p>The article conclusion remains after the widget.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select(".mbfp-btn").isEmpty())
        assertFalse(article.text().contains("Salva nei preferiti"))
        assertTrue(article.text().contains("Use Add to favorites to save an article for later reading."))
        assertTrue(article.text().contains("An explanation of the favorites feature."))
        assertTrue(article.text().contains("The article conclusion remains after the widget."))
    }

    @Test
    fun `skip links preferred source buttons and text role buttons are removed while prose links and media stay`() {
        val document = Ksoup.parse(
            """
            <article>
              <div><a href="https://www.google.com/preferences/source?q=example.com"><svg viewBox="0 0 20 20"><path d="M0 0" /></svg>Prefer Example on Google</a></div>
              <section>
                <a href="#post-1"><span>Skip next section Merz to nominate Aigner</span></a>
                <h2>Merz to nominate Aigner</h2>
                <p>Live update prose stays. See the <a href="#post-2">second update</a> for more.</p>
                <p>Pick us as a preferred source by <a href="https://www.google.com/preferences/source?q=example.com">clicking here</a> today.</p>
              </section>
              <div role="button" tabindex="0">Show more posts</div>
              <div role="button" tabindex="0"><span>View image in full size</span><picture><img src="https://example.com/photo.jpg" alt="Photo"></picture></div>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        val text = article.text()
        assertFalse(text.contains("Prefer Example on Google"))
        assertFalse(text.contains("Skip next section"))
        assertFalse(text.contains("Show more posts"))
        assertTrue(article.select("svg").isEmpty())
        assertTrue(text.contains("Merz to nominate Aigner"))
        assertNotNull(article.selectFirst("a[href=#post-2]"))
        assertNotNull(article.selectFirst("p a[href*=preferences/source]"))
        assertNotNull(article.selectFirst("img[src=https://example.com/photo.jpg]"))
    }

    @Test
    fun `google news follow buttons are removed while a follow link inside a sentence stays`() {
        val document = Ksoup.parse(
            """
            <article>
              <div class="google-actions">
                <a href="https://news.google.com/publications/CAAqKQ?ceid=FR:fr"><svg viewBox="0 0 48 48"><path d="M0 0" /></svg><span>Suivre sur Google Actualités</span></a>
              </div>
              <p>The article body stays in place after the follow button.</p>
              <p>You can also <a href="https://news.google.com/publications/CAAqKQ">follow Example on Google News</a> for updates.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        val text = article.text()
        assertFalse(text.contains("Suivre sur Google Actualités"))
        assertTrue(article.select("svg").isEmpty())
        assertTrue(text.contains("The article body stays in place after the follow button."))
        assertNotNull(article.selectFirst("p a[href*=news.google.com/publications]"))
    }

    @Test
    fun `wordpress reply count link is removed while a comments link inside a sentence stays`() {
        val document = Ksoup.parse(
            """
            <article>
              <header>
                <div class="comments-link"><a href="https://example.com/post/#comments">9 Replies</a></div>
              </header>
              <p>The article body stays in place after the reply count.</p>
              <p>A reader explained the map in <a href="https://example.com/older-post/#comments">the comments</a> last year.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        val text = article.text()
        assertFalse(text.contains("9 Replies"))
        assertTrue(text.contains("The article body stays in place after the reply count."))
        assertNotNull(article.selectFirst("p a[href=https://example.com/older-post/#comments]"))
    }

    @Test
    fun `interactive quiz block is removed without taking surrounding article prose`() {
        val document = Ksoup.parse(
            """
            <article>
              <div class="content-block-regular">
                <p>Introductory article prose remains before the embedded widget.</p>
                <div class="w-display-card-vignette">
                  <div class="vq">
                    <input type="radio" id="answer-a" name="answer">
                    <input type="radio" id="answer-b" name="answer">
                    <div class="vq-intro">
                      <h2>Phone history trivia challenge</h2>
                    </div>
                    <section>
                      <p>In what year was the phone released?</p>
                      <label for="answer-a">2009</label>
                      <label for="answer-b">2010</label>
                    </section>
                  </div>
                </div>
                <h2>Article specifications</h2>
                <p>Closing article prose remains after the embedded widget.</p>
              </div>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Introductory article prose remains"))
        assertTrue(article.text().contains("Article specifications"))
        assertTrue(article.text().contains("Closing article prose remains"))
        assertFalse(article.text().contains("Phone history trivia challenge"))
        assertFalse(article.text().contains("In what year was the phone released?"))
    }

    @Test
    fun `empty quiz embed placeholder does not take the article body with a nearby form`() {
        val document = Ksoup.parse(
            """
            <article>
              <div id="article-body">
                <p>Introductory article prose remains before the consent form.</p>
                <form class="newsletter-form">
                  <input type="checkbox" name="CONTACT_OTHER_BRANDS">
                  <input type="checkbox" name="CONTACT_PARTNERS">
                </form>
                <div id="embed-slot"><div class="kwizly-quiz kwizly-abc123"></div></div>
                <p>Closing article prose remains after the quiz placeholder.</p>
              </div>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")
        val removals = mutableListOf<RemovalRecord>()

        RemovalPipeline.apply(article, removals)

        assertTrue(article.text().contains("Introductory article prose remains"))
        assertTrue(article.text().contains("Closing article prose remains"))
        assertTrue(removals.none { it.step == "removeInteractiveQuizBlocks" })
    }

    @Test
    fun `quiz container that holds its own answer controls is removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Introductory article prose remains before the embedded widget.</p>
              <div class="quiz-widget">
                <p>Which year was the first game released?</p>
                <label><input type="radio" name="year"> 2007</label>
                <label><input type="radio" name="year"> 2008</label>
              </div>
              <p>Closing article prose remains after the embedded widget.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Introductory article prose remains"))
        assertTrue(article.text().contains("Closing article prose remains"))
        assertFalse(article.text().contains("Which year was the first game released?"))
    }

    @Test
    fun `inline prose link is kept when only its url slug contains a clutter token`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Studios went in different directions after the launch, and
                <a href="https://example.com/news/developers-share-the-moment"
                  data-url="https://example.com/news/developers-share-the-moment">some of them</a>
                spent the following weeks mourning the cancelled sequel together.</p>
              <p>A <a href="/news/radiation-related-cancer-study">study this month</a> found a clear link.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")
        val removals = mutableListOf<RemovalRecord>()

        RemovalPipeline.apply(article, removals)

        assertTrue(article.text().contains("directions after the launch, and some of them spent"))
        assertTrue(article.text().contains("A study this month found a clear link."))
        assertTrue(removals.none { it.step == "removePartialSelectors" })
    }

    @Test
    fun `article list item link is kept when only its slug contains a clutter token`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>An index of every post in the series, sorted by publication date.</p>
              <ul>
                <li>(Jan. 2013) <a href="/2013/01/01/fortuna-maior">Fortuna Maior</a></li>
                <li>(Jan. 2013) <a href="/2013/01/08/caput-draconis-someone-to-share-in-an-adventure">Caput Draconis</a></li>
                <li>(Jan. 2013) <a href="/2013/01/15/cauda-draconis">Cauda Draconis</a></li>
                <li>(Jan. 2013) <a href="/2013/01/29/rubeus">Rubeus</a></li>
              </ul>
              <ul>
                <li><a href="https://x.com/intent/share?url=a">X</a></li>
                <li><a href="https://reddit.com/share?url=a">Reddit</a></li>
                <li><a href="https://bsky.app/intent/share?url=a">Bluesky</a></li>
                <li><a href="https://mastodon.social/share?url=a">Mastodon</a></li>
              </ul>
              <p>The article conclusion remains after the lists.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertNotNull(article.selectFirst("a[href*=caput-draconis]"))
        assertTrue(article.select("a[href*=reddit.com]").isEmpty())
        assertTrue(article.select("a[href*=mastodon.social]").isEmpty())
    }

    @Test
    fun `last labeled link list of an index page is kept`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Here is an index of my posts on the topic, loosely grouped by subject, for ease of access.</p>
              <p><strong>Posts on the figures:</strong></p>
              <ul><li><a href="/figures-one">Figures one</a></li><li><a href="/figures-two">Figures two</a></li></ul>
              <p><strong>Posts on generating figures:</strong></p>
              <ul><li><a href="/generating-one">Generating one</a></li><li><a href="/generating-two">Generating two</a></li></ul>
              <p><strong>Other posts about divination:</strong></p>
              <ul><li><a href="/divination-one">Divination one</a></li><li><a href="/divination-two">Divination two</a></li></ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Divination one"))
        assertTrue(article.text().contains("Divination two"))
    }

    @Test
    fun `trailing related posts list after an index series is still removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Here is an index of my posts on the topic, loosely grouped by subject, for ease of access.</p>
              <p><strong>Posts on the figures:</strong></p>
              <ul><li><a href="/figures-one">Figures one</a></li><li><a href="/figures-two">Figures two</a></li></ul>
              <p><strong>Posts on generating figures:</strong></p>
              <ul><li><a href="/generating-one">Generating one</a></li><li><a href="/generating-two">Generating two</a></li></ul>
              <p><strong>Related posts:</strong></p>
              <ul><li><a href="/related-one">Unrelated one</a></li><li><a href="/related-two">Unrelated two</a></li></ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Generating two"))
        assertFalse(article.text().contains("Unrelated one"))
    }

    @Test
    fun `inline prose link is kept when its aria label only repeats a url with a clutter token`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Jamie Dimon talked about the fortress balance sheet. His
                <a aria-label="Go to https://example.com/documents/ar2015-ceolettershareholders.pdf"
                  href="https://example.com/documents/ar2015-ceolettershareholders.pdf">2015 letter</a>
                set aside a section to answer the question.</p>
              <p>Readers can follow the story as it develops, and
                <a aria-label="Share on X" href="https://x.com/intent/post">post it</a>
                to their followers from the article page.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("His 2015 letter set aside a section"))
        assertFalse(article.text().contains("post it"))
    }

    @Test
    fun `standalone links whose url names a clutter token are still removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Body paragraph with enough words to clearly be the article content and remain present here.</p>
              <p class="button-wrapper"><a href="https://example.com/p/post?action=share"><span>Share</span></a></p>
              <ul><li><a href="/wiki/Related_topic_A">Topic A</a></li></ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Body paragraph with enough words"))
        assertFalse(article.text().contains("Share"))
        assertFalse(article.text().contains("Topic A"))
    }

    @Test
    fun `standalone document download is kept when only its file name contains a clutter token`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Body paragraph with enough words to clearly be the article content and remain present here.</p>
              <ul>
                <li><a href="https://files.example.com/2026/10/Advertisement2_October_2026.pdf">Notice PDF</a></li>
              </ul>
              <ul><li><a href="https://example.com/advertise-with-us/">Advertise</a></li></ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Notice PDF"))
        assertFalse(article.text().contains("Advertise"))
    }

    @Test
    fun `link list under a heading pointing at several sites is kept as article content`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Body paragraph with enough words to clearly be the article content and remain present here.</p>
              <h3>Essential Links for the Recruitment</h3>
              <ul>
                <li><a href="https://apply.example.org/form">Apply Online for all posts</a></li>
                <li><a href="https://www.institute.example.gov/">Visit the Official Website</a></li>
                <li><a href="https://whatsapp.example.com/channel/1">Join our WhatsApp Channel</a></li>
              </ul>
              <p>Apply before the last day and keep your documents ready for the interview.</p>
              <h3>Related Articles</h3>
              <ul>
                <li><a href="https://one.example.com/a">First related story headline here</a></li>
                <li><a href="https://two.example.com/b">Second related story headline here</a></li>
                <li><a href="https://three.example.com/c">Third related story headline here</a></li>
              </ul>
              <h3>More from the site</h3>
              <ul>
                <li><a href="/jobs/one">Bank jobs this week listed</a></li>
                <li><a href="/jobs/two">Railway jobs this week listed</a></li>
                <li><a href="/jobs/three">Teaching jobs this week listed</a></li>
              </ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Apply Online for all posts"))
        assertTrue(article.text().contains("Visit the Official Website"))
        assertTrue(article.text().contains("Join our WhatsApp Channel"))
        assertFalse(article.text().contains("First related story headline"))
        assertFalse(article.text().contains("Bank jobs this week"))
    }

    @Test
    fun `download link lists are kept while an ordinary link-heavy list is still removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Body paragraph with enough words to clearly be the article content and remain present here.</p>
              <ul>
                <li><a href="https://index.example.org/item/1">Index</a> | [<a href="magnet:?xt=urn:btih:0000">magnet</a>]</li>
                <li><a href="https://forum.example.net/topic/1">Forum</a></li>
              </ul>
              <div class="parts">
                <a href="https://files.example.com/a1/Example_Archive.part01.rar">Example_Archive.part01.rar</a><br>
                <a href="https://files.example.com/a2/Example_Archive.part02.rar">Example_Archive.part02.rar</a><br>
                <a href="https://other.example.com/b3#Example_Archive.part03.rar">Example_Archive.part03.rar</a><br>
              </div>
              <div class="site-links">
                <a href="/news">News</a> <a href="/reviews">Reviews</a> <a href="/about">About us</a>
              </div>
              <p>Closing paragraph with enough words to clearly be the article content and remain here.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertNotNull(article.selectFirst("""a[href^="magnet:"]"""))
        assertTrue(article.text().contains("Forum"))
        assertEquals(3, article.select("div.parts a").size)
        assertTrue(article.select("div.site-links").isEmpty())
    }

    @Test
    fun `delimiter-less anchor id is kept even when it contains a clutter token`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Intro paragraph with enough words to clearly be the article content and remain present here.</p>
              <div id="correlatedvariables"><span>Kept marker text</span></div>
              <div id="related-section"><span>Removed marker text</span></div>
              <p>Outro paragraph with enough words to clearly be the article content and remain present too.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        // "correlatedvariables" contains "related" but has no delimiter, so it must not be stripped.
        assertTrue(article.text().contains("Kept marker text"))
        // "related-section" is delimited, so the substring match still removes it.
        assertFalse(article.text().contains("Removed marker text"))
    }

    @Test
    fun `link-heavy block inside a table cell is not removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <table>
                <tr>
                  <td>
                    <div><a href="/1">L1</a><a href="/2">L2</a><a href="/3">L3</a><a href="/4">L4</a></div>
                  </td>
                  <td>Data cell</td>
                </tr>
              </table>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("L1"))
        assertTrue(article.text().contains("Data cell"))
    }

    @Test
    fun `link list introduced by a body paragraph is kept even when a slug looks like clutter`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Since some people like things made easy, here is every post in the series.</p>
              <p>The posts on the geomantic figures:</p>
              <ol>
                <li><a href="https://example.com/2013/01/populus/">Populus</a></li>
                <li><a href="https://example.com/2013/01/via/">Via</a></li>
                <li><a href="https://example.com/2013/01/caput-looking-to-share-in-an-adventure/">Caput Draconis</a></li>
              </ol>
              <p>Feel free to share this or any of the other posts in the series.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertEquals(listOf("Populus", "Via", "Caput Draconis"), article.select("ol li").map { it.text() })
    }

    @Test
    fun `article body embedding a recommendation module mid-text is not a trailing recommendation block`() {
        val document = Ksoup.parse(
            """
            <div id="body">
              <p>A three-way meeting between the leaders has begun on the sidelines of the summit this week.</p>
              <p>The meeting has drawn comparisons with an earlier conference, though analysts are cautious.</p>
              <section class="more-on">
                <h2>Recommended Stories</h2>
                <ul>
                  <li><a href="/a">Leader pitches free trade at the summit</a></li>
                  <li><a href="/b">What do the leaked documents reveal?</a></li>
                  <li><a href="/c">Leader arrives ahead of the summit</a></li>
                </ul>
              </section>
              <p>Each leader arrives with different goals, and few concrete outcomes are expected from the talks.</p>
              <h2>What is this meeting about?</h2>
              <p>The trilateral meeting is taking place over two days, with trade and security on the agenda.</p>
              <p>Officials said the talks would cover trade, arms control and the wars in the region in detail.</p>
            </div>
            <div id="trailing">
              <a href="/video/1">Coach says the pitch will be the judge of the transfer window</a>
              <h3>More stories</h3>
              <a href="/story/2">Worker held hostage for days, three arrested</a>
              <a href="/story/3">Moving abroad improved my life, but work was hard</a>
            </div>
            """.trimIndent(),
        )
        val body = document.selectFirst("#body") ?: error("missing body")
        val trailing = document.selectFirst("#trailing") ?: error("missing trailing wrapper")

        assertFalse(isTrailingRecommendationBlock(BlockScan(body)))
        assertTrue(isTrailingRecommendationBlock(BlockScan(trailing)))
    }

    @Test
    fun `article body opening with a read-more aside stays while teasers with long summaries are removed`() {
        val prose = "Officials in the camp said that years of ration cuts had left most families in debt, " +
            "and that the few people who found work were paid far less than the local market rate."
        val document = Ksoup.parse(
            """
            <article>
              <header><h1>Life in the camp</h1></header>
              <div id="body">
                <aside><h4>Read more about...</h4><a href="/tags/camp">Camp voices</a></aside>
                <div><p>$prose</p><p>$prose See <a href="/report">the report</a>.</p><p>$prose</p><p>$prose</p></div>
              </div>
              <div id="teasers">
                <h3>Read more</h3>
                <h4><a href="/one">Aid groups warn of a second year of cuts</a></h4><p>$prose</p>
                <h4><a href="/two">The teachers who stayed behind in the camp</a></h4><p>$prose</p>
                <h4><a href="/three">What resettlement delays mean for families</a></h4><p>$prose</p>
              </div>
              <div id="excerpts">
                <h3>Read more</h3>
                <p><a href="/a">News update</a></p><p>$prose</p>
                <p><a href="/b">Opinion</a></p><p>$prose</p>
                <p><a href="/c">In depth</a></p><p>$prose</p>
              </div>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select("#teasers").isEmpty(), "teasers should be removed")
        assertTrue(article.select("#excerpts").isEmpty(), "excerpts should be removed")
        assertEquals(4, article.select("#body p").size, "article body should stay")
    }

    @Test
    fun `placeholder image keeps its picture when the sources declare a large width`() {
        val pixel = "data:image/gif;base64,R0lGODlhAQABAIABAP///wAAACH5BAEKAAEALAAAAAABAAEAAAICTAEAOw=="
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Article body text long enough to be treated as the main content of the page.</p>
                  <figure><picture>
                    <source srcset="/market.webp 1x, /market-2x.webp 2x" width="1000" height="563">
                    <img width="1" height="1" src="$pixel" alt="Market">
                  </picture><figcaption>A market in the camp.</figcaption></figure>
                  <picture><source srcset="/icon.webp 1x, /icon-2x.webp 2x" width="24" height="24">
                    <img width="1" height="1" src="$pixel" alt="Icon"></picture>
                </article>
            """.trimIndent(),
            url = "https://example.com/story",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("![Market](https://example.com/market"), markdown)
        assertFalse(markdown.contains("Icon"), markdown)
    }

    @Test
    fun `colon-introduced link list is removed when it is a recommendation or ends the content`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Article body text long enough to be treated as the main content of the page.</p>
              <p>You may also like these stories:</p>
              <ul id="recommended">
                <li><a href="/a">Story A</a></li><li><a href="/b">Story B</a></li><li><a href="/c">Story C</a></li>
              </ul>
              <p>More article prose follows the recommendation block here.</p>
              <p>Find us on these sites:</p>
              <ul id="trailing">
                <li><a href="/x">Site X</a></li><li><a href="/y">Site Y</a></li><li><a href="/z">Site Z</a></li>
              </ul>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select("#recommended").isEmpty())
        assertTrue(article.select("#trailing").isEmpty())
        assertTrue(article.text().contains("More article prose follows"))
    }

    @Test
    fun `button wrapping an image keeps the image when the button is removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Article body text long enough to be treated as the main content of the page.</p>
              <button type="button"><img src="https://example.com/photo.jpg" alt="Zoomable photo"><span>Zoom</span></button>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select("button").isEmpty(), "button should be removed")
        assertNotNull(article.selectFirst("img[src=https://example.com/photo.jpg]"), "image should survive")
    }

    @Test
    fun `WordPress lightbox trigger inside a figure is removed without removing figure content`() {
        val document = Ksoup.parse(
            """
            <article>
              <figure class="wp-block-image wp-lightbox-container">
                <img src="https://example.com/photo.jpg" alt="Article photo">
                <button class="lightbox-trigger" type="button" aria-haspopup="dialog">
                  <svg viewBox="0 0 12 12"><path d="M2 0h2v1.5H2z"></path></svg>
                </button>
                <figcaption>Article photo caption</figcaption>
              </figure>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select("button.lightbox-trigger").isEmpty(), "lightbox trigger should be removed")
        assertNotNull(article.selectFirst("img[src=https://example.com/photo.jpg]"), "figure image should survive")
        assertTrue(article.text().contains("Article photo caption"), "figure caption should survive")
    }

    @Test
    fun `hidden inline styles and attributes are removed`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Visible article text with enough ordinary prose to avoid the short-page retry that intentionally disables hidden-element removal for sparse pages. This paragraph keeps the default removal attempt as the selected parse result while still leaving hidden clutter nearby for the removal pipeline to clean up. Additional visible sentences provide stable article length, realistic punctuation, and enough words for the retry controller to trust the cleaned default result.</p>
                  <p hidden>Hidden attribute text.</p>
                  <p aria-hidden="true">Aria hidden text.</p>
                  <p style="display:none">Display hidden text.</p>
                  <p style="visibility:hidden">Visibility hidden text.</p>
                  <p style="opacity:0">Opacity hidden text.</p>
                  <p class="hidden md:block">Class hidden text.</p>
                  <p class="sm:invisible">Variant invisible text.</p>
                  <div class="white-popup-block mfp-hide td-login-modal-wrap"><p>Popup login text.</p></div>
                  <p class="mfp-with-anim">Popup-styled visible text.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/hidden",
        )

        assertTrue(result.content.requireMarkdown().contains("Visible article text"))
        assertFalse(result.content.requireMarkdown().contains("Hidden attribute text."))
        assertFalse(result.content.requireMarkdown().contains("Aria hidden text."))
        assertFalse(result.content.requireMarkdown().contains("Display hidden text."))
        assertFalse(result.content.requireMarkdown().contains("Visibility hidden text."))
        assertFalse(result.content.requireMarkdown().contains("Opacity hidden text."))
        assertFalse(result.content.requireMarkdown().contains("Class hidden text."))
        assertFalse(result.content.requireMarkdown().contains("Variant invisible text."))
        assertFalse(result.content.requireMarkdown().contains("Popup login text."))
        assertTrue(result.content.requireMarkdown().contains("Popup-styled visible text."))
    }

    @Test
    fun `adsense slots are removed with the wrappers that reserve their height`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Opening article paragraph with enough ordinary prose to be trusted as the body of this page, describing the recruitment drive and who can apply for it.</p>
                  <div class="code-block-center">
                    <div style="min-height:250px; text-align:center; margin:16px auto;">
                      <ins class="adsbygoogle" style="display:block" data-ad-client="ca-pub-1" data-ad-slot="2"></ins>
                    </div>
                  </div>
                  <p>Closing article paragraph with enough ordinary prose to keep the default removal attempt, explaining the application window and the documents to upload.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/recruitment",
        )

        val html = result.content.requireHtml()
        assertTrue(html.contains("Opening article paragraph"))
        assertTrue(html.contains("Closing article paragraph"))
        assertFalse(html.contains("adsbygoogle"))
        assertFalse(html.contains("min-height"))
    }

    @Test
    fun `hidden floating alerts are removed while inline alerts and article diagrams survive`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Article body remains.</p>
              <div id="copy-alert" class="hidden fixed">
                <div role="alert"><svg><path d="M0 0"></path><polyline points="0 0 1 1"></polyline></svg>
                  Link copied
                </div>
              </div>
              <div class="alert" style="position: fixed; display: none;">Saved notification</div>
              <div class="alert"><div hidden>Collapsed article warning stays.</div></div>
              <svg aria-hidden="true"><circle cx="10" cy="10" r="5"></circle><text>Article diagram</text></svg>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")
        val debug = mutableListOf<RemovalRecord>()

        HiddenElementRemoval.apply(article, debug)

        assertFalse(article.text().contains("Link copied"))
        assertFalse(article.text().contains("Saved notification"))
        assertTrue(article.text().contains("Collapsed article warning stays."))
        assertTrue(article.text().contains("Article diagram"))
        assertEquals(1, article.select("svg").size)
        assertTrue(debug.any { it.selector == "#copy-alert" && it.reason == "hidden class" })
    }

    @Test
    fun `responsive desktop svg diagrams are kept while mobile duplicates are removed`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Visible article text with enough ordinary prose, punctuation, and stable sentence structure to keep the normal parser result after responsive visual cleanup. This paragraph intentionally has enough words for the retry controller to trust the cleaned output, so hidden responsive variants are removed by the normal policy instead of being preserved by a sparse-page fallback.</p>
                  <div class="sm:hidden">
                    <svg viewBox="0 0 100 300" aria-hidden="true">
                      <circle cx="50" cy="50" r="30"></circle>
                      <text x="50" y="50">Mobile diagram</text>
                    </svg>
                  </div>
                  <div class="hidden sm:flex">
                    <svg viewBox="0 0 400 100" aria-hidden="true">
                      <circle cx="50" cy="50" r="30"></circle>
                      <path d="M80 50 L320 50"></path>
                      <text x="350" y="50">Desktop diagram</text>
                    </svg>
                  </div>
                  <p class="hidden md:block">Class hidden text.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/responsive-svg",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("Desktop diagram"))
        assertFalse(markdown.contains("Mobile diagram"))
        assertFalse(markdown.contains("Class hidden text."))
    }

    @Test
    fun `picture whose lazy attribute repeats the spacer src is not a duplicate of an earlier spacer image`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Opening paragraph with enough ordinary prose, punctuation, and stable sentence structure to keep the normal parser result. It intentionally carries enough words for the retry controller to trust the cleaned output instead of falling back to a sparse-page policy.</p>
                  <a href="https://example.com/author/"><img src="https://example.com/1x1_spacer.png" alt=""></a>
                  <picture>
                    <source srcset="https://cdn.example.com/lead-1200.jpg">
                    <img src="https://example.com/1x1_spacer.png" data-original="https://example.com/1x1_spacer.png" alt="Lead photo">
                  </picture>
                  <p>Closing paragraph that keeps the selected content stable after image cleanup, with enough words and punctuation to stay part of the article body.</p>
                  <img src="https://cdn.example.com/chart.png" alt="Chart">
                  <img src="https://cdn.example.com/chart.png" alt="Chart">
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/lazy-spacer-picture",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("![Lead photo](https://cdn.example.com/lead-1200.jpg)"), markdown)
        assertEquals(1, Regex("""!\[Chart]""").findAll(markdown).count(), markdown)
    }

    @Test
    fun `lazy pictures sharing one inline placeholder are distinct images`() {
        val placeholder = "data:image/svg+xml;base64,PHN2Zz48L3N2Zz4="
        fun picture(name: String) = "<picture>" +
            """<source data-srcset="https://cdn.example.com/$name.jpg" srcset="$placeholder">""" +
            """<img src="https://cdn.example.com/$name.jpg" data-src="https://cdn.example.com/$name.jpg" alt="$name">""" +
            "</picture>"
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Opening paragraph with enough ordinary prose, punctuation, and stable sentence structure to keep the normal parser result. It intentionally carries enough words for the retry controller to trust the cleaned output instead of falling back to a sparse-page policy.</p>
                  ${picture("first")}
                  <p>Middle paragraph that separates the two photos with enough ordinary words and punctuation to stay part of the article body after cleanup.</p>
                  ${picture("second")}
                  <p>Closing paragraph that keeps the selected content stable after image cleanup, with enough words and punctuation to stay part of the article body.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/lazy-placeholder-pictures",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("![first]"), markdown)
        assertTrue(markdown.contains("![second]"), markdown)
    }

    @Test
    fun `hidden section bodies remove orphan headings`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Visible article text with enough ordinary prose to avoid the short-page retry that intentionally disables hidden-element removal for sparse pages. This paragraph keeps the default removal attempt as the selected parse result while still leaving hidden sections nearby for the removal pipeline to clean up. Additional visible sentences provide stable article length, realistic punctuation, and enough words for the retry controller to trust the cleaned default result.</p>
                  <h2>Secondary header</h2>
                  <p style="display: none;">Hidden secondary section body.</p>
                  <h2>Third header</h2>
                  <p hidden>Hidden third section body.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/hidden-section-headings",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("Visible article text"))
        assertFalse(markdown.contains("Secondary header"))
        assertFalse(markdown.contains("Third header"))
        assertFalse(markdown.contains("Hidden secondary section body."))
        assertFalse(markdown.contains("Hidden third section body."))
    }

    @Test
    fun `hidden parent section body keeps heading when visible child section follows`() {
        val document = Ksoup.parse(
            """
            <article>
              <h1>Parent section</h1>
              <div style="visibility: hidden;">
                <p>Hidden parent section body.</p>
              </div>
              <h2>Visible child section</h2>
              <p>Visible article text remains.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Parent section"))
        assertTrue(article.text().contains("Visible child section"))
        assertFalse(article.text().contains("Hidden parent section body."))
    }

    @Test
    fun `social comment widgets and explicit author footer are removed while body bios remain`() {
        val document = Ksoup.parse(
            """
            <article>
              <div class="author-bio">
                <h3>About The Author</h3>
                <p>This discussion of the author belongs to the story and has enough ordinary prose to remain in the article.</p>
              </div>
              <section class="social-comments"><h3>Loading Bluesky comments…</h3></section>
              <div class="post-footer">
                <h3>About The Author</h3>
                <p>This promotional biography contains enough words to look like prose but belongs to the explicitly marked author footer.</p>
                <h3>Free Playbook</h3><p>Drop your email to receive a book.</p>
              </div>
              <section class="footnotes"><p>A useful note.</p></section>
              <blockquote><div class="social-comments">Quoted widget example stays.</div></blockquote>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("This discussion of the author belongs to the story"))
        assertTrue(article.text().contains("A useful note."))
        assertTrue(article.text().contains("Quoted widget example stays."))
        assertFalse(article.text().contains("Loading Bluesky"))
        assertFalse(article.text().contains("This promotional biography"))
        assertFalse(article.text().contains("Free Playbook"))
    }

    @Test
    fun `plain author bio blocks are not removed by global exact selectors`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Article body remains.</p>
              <div class="author-bio">
                <p>Author Name</p>
                <p>Author bio goes here.</p>
              </div>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("Article body remains."))
        assertTrue(article.text().contains("Author Name"))
        assertTrue(article.text().contains("Author bio goes here."))
    }

    @Test
    fun `math hidden wrappers are preserved`() {
        val document = Ksoup.parse(
            """
            <article>
              <span aria-hidden="true" class="katex">
                <math><mi>x</mi></math>
              </span>
              <p>Visible prose.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        val debug = mutableListOf<RemovalRecord>()
        RemovalPipeline.apply(article, debug)

        assertTrue(article.outerHtml().contains("<math>"))
        assertTrue(article.text().contains("Visible prose."))
    }

    @Test
    fun `hidden collapsed callout content is preserved`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Introductory article prose with enough words, punctuation, and sentence structure to keep the default parser result selected.</p>
                  <div data-callout-fold="-" data-callout="faq" class="callout">
                    <div class="callout-title"><div class="callout-title-inner">Is this foldable?</div></div>
                    <div class="callout-content" style="display: none;"><p>Hidden answer stays.</p></div>
                  </div>
                  <p>Closing article prose remains after the collapsed callout.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/callout",
        )

        assertTrue(result.content.requireMarkdown().contains("> Hidden answer stays."))
    }

    @Test
    fun `obsidian callout dividers are preserved`() {
        val result = parseHtmlForTest(
            html = """
                <article class="markdown-preview-section">
                  <p>Introductory article prose with enough words, punctuation, and sentence structure to keep the default parser result selected.</p>
                  <div class="el-div">
                    <div data-callout="note" class="callout">
                      <div class="callout-title"><div class="callout-title-inner">Note</div></div>
                      <div class="callout-content"><p>First body.</p></div>
                    </div>
                  </div>
                  <div class="el-hr"><hr></div>
                  <div class="el-div">
                    <div data-callout="tip" class="callout">
                      <div class="callout-title"><div class="callout-title-inner">Tip</div></div>
                      <div class="callout-content"><p>Second body.</p></div>
                    </div>
                  </div>
                  <p>Closing article prose remains after the collapsed callout.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/obsidian-callouts",
        )

        assertTrue(result.content.requireMarkdown().contains("\n---\n"), result.content.requireMarkdown())
    }

    @Test
    fun `debug records identify hidden removals`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Visible debug text with enough ordinary prose to avoid the short-page retry that disables hidden-element removal. This keeps the removal record from the default parse attempt in the final result and makes the debug assertion deterministic. Additional visible sentences provide stable article length, realistic punctuation, and enough words for the retry controller to trust the cleaned default result.</p>
                  <aside hidden>Hidden debug text.</aside>
                </article>
            """.trimIndent(),
            url = "https://example.com/debug-hidden",
            options = testOptions(debug = true),
        )

        val removals = result.debug["removals"] as? List<*>
        assertNotNull(removals)
        assertTrue(removals.any { it.toString().contains("removeHiddenElements") })
        assertTrue(removals.any { it.toString().contains("Hidden debug text") })
    }

    @Test
    fun `exact selectors remove obvious nav footer and ad blocks but preserve notes`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <nav>Navigation should go</nav>
                  <p>Main prose stays with enough words to avoid short-page retry and make removal deterministic for this fixture.</p>
                  <p>Inline <span class="cursor-pointer"><button type="button"><em>keyword</em></button></span> text should stay.</p>
                  <button class="nav-menu-toggle">Menu should go</button>
                  <aside class="ad">Advertisement should go</aside>
                  <section class="footnotes"><p>Footnote should stay.</p></section>
                  <footer>Footer should go</footer>
                  <div id="site-footer">Div footer should go</div>
                  <div id="fps">FPS debug chrome should go</div>
                  <div id="alert-for-comment">Comment moderation notice should go</div>
                </article>
            """.trimIndent(),
            url = "https://example.com/exact",
        )

        assertFalse(result.content.requireMarkdown().contains("Navigation should go"))
        assertFalse(result.content.requireMarkdown().contains("Advertisement should go"))
        assertFalse(result.content.requireMarkdown().contains("Footer should go"))
        assertFalse(result.content.requireMarkdown().contains("Div footer should go"))
        assertFalse(result.content.requireMarkdown().contains("FPS debug chrome should go"))
        assertFalse(result.content.requireMarkdown().contains("Comment moderation notice should go"))
        assertFalse(result.content.requireMarkdown().contains("Menu should go"))
        assertTrue(result.content.requireMarkdown().contains("Inline *keyword* text should stay."))
        assertTrue(result.content.requireMarkdown().contains("Footnote should stay."))
    }

    @Test
    fun `content cleanup removes table of contents with paired dividers`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The introduction stays because it is useful article prose with enough detail, punctuation, and ordinary sentence structure for the parser to keep this as real content.</p>
                  <hr>
                  <ul class="table-of-contents">
                    <li><a href="#install">Install</a></li>
                    <li><a href="#configure">Configure</a></li>
                    <li><a href="#run">Run</a></li>
                    <li><a href="#debug">Debug</a></li>
                  </ul>
                  <hr>
                  <h2 id="install">Installation Guide</h2>
                  <p>The installation section stays because it contains the article body that readers need after navigation chrome has been removed from the cleaned output.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/table-of-contents",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The introduction stays"))
        assertTrue(markdown.contains("## Installation Guide"))
        assertFalse(markdown.contains("Configure"), markdown)
        assertFalse(markdown.contains("---"), markdown)
    }

    @Test
    fun `content cleanup keeps a list whose only links are footnote citations`() {
        val markdown = parseHtmlForTest(
            html = """
                <article>
                  <p>The introduction stays because it is useful article prose with enough detail, punctuation, and ordinary sentence structure for the parser to keep this as real content.</p>
                  <ul>
                    <li>The council approved the budget on Monday<sup><a href="#source-1">1</a></sup>.</li>
                    <li>Work on the bridge starts in the spring<sup><a href="#source-2">2</a></sup>.</li>
                    <li>The old crossing closes for two months<sup><a href="#source-1">1</a>,<a href="#source-3">3</a></sup>.</li>
                  </ul>
                  <p>The closing paragraph stays because it contains the article body that readers need after the list of facts has been shown in the cleaned output.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/cited-facts",
        ).content.requireMarkdown()

        assertTrue(markdown.contains("The council approved the budget on Monday"), markdown)
        assertTrue(markdown.contains("The old crossing closes for two months"), markdown)
    }

    @Test
    fun `exact selectors remove table based table of contents`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The introduction stays because it is useful article prose with enough detail, punctuation, and ordinary sentence structure for the parser to keep this as real content.</p>
                  <table id="toc" class="toc"><tr><td>
                    <h2>Contents</h2>
                    <ul>
                      <li><a href="#install">1 Installation Guide</a></li>
                      <li><a href="#configure">2 Configure</a></li>
                      <li><a href="#run">3 Run</a></li>
                      <li><a href="#debug">4 Debug</a></li>
                    </ul>
                  </td></tr></table>
                  <h2 id="install">Installation Guide</h2>
                  <p>The installation section stays because it contains the article body that readers need after navigation chrome has been removed from the cleaned output.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/table-toc",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The introduction stays"))
        assertTrue(markdown.contains("## Installation Guide"))
        assertFalse(markdown.contains("## Contents"), markdown)
        assertFalse(markdown.contains("Configure"), markdown)
    }

    @Test
    fun `image cleanup keeps placeholder images with distinct resolved lazy sources`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>This article tests lazy placeholder images with enough useful prose, punctuation, and sentence structure for the default parser result to remain stable.</p>
                  <img src="data:image/gif;base64,placeholder" alt="Unresolved placeholder.">
                  <figure>
                    <picture>
                      <source srcset="https://www.example.com/images/resolved.webp 2x, https://www.example.com/images/resolved-small.webp 1x">
                      <img src="data:image/gif;base64,placeholder" alt="Resolved from picture.">
                    </picture>
                    <figcaption>Resolved from picture. Photo credit.</figcaption>
                  </figure>
                  <img src="data:image/gif;base64,placeholder" data-image-loader="https://www.example.com/images/lazy-loaded.jpg" alt="Resolved from loader.">
                  <p>The final paragraph stays so the article has enough meaningful body content after placeholder cleanup finishes.</p>
                </article>
            """.trimIndent(),
            url = "https://www.example.com/article/image-placeholders",
        )

        val markdown = result.content.requireMarkdown()
        assertFalse(markdown.contains("Unresolved placeholder"))
        assertTrue(markdown.contains("![Resolved from picture.](https://www.example.com/images/resolved.webp)"))
        assertTrue(markdown.contains("![Resolved from loader.](https://www.example.com/images/lazy-loaded.jpg)"))
    }

    @Test
    fun `small aspect ratio img keeps large picture source but removes small icon`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>This article has enough meaningful prose to retain the responsive picture and its surrounding content during extraction.</p>
                  <picture>
                    <source srcset="https://example.com/photo-small.webp 213w, https://example.com/photo-large.webp 889w">
                    <img src="https://example.com/static/16x9.png" width="16" height="9" alt="Article photo">
                  </picture>
                  <img src="https://example.com/icon.png" width="16" height="16" alt="Small icon">
                  <p>The article continues with more prose after the photo and icon so its body remains a stable extraction candidate.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/article/responsive-picture",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("![Article photo](https://example.com/photo-large.webp)"), markdown)
        assertFalse(markdown.contains("Small icon"), markdown)
        assertFalse(result.content.requireHtml().contains("""width="16" height="9"""))
    }

    @Test
    fun `image cleanup preserves repeated inline prose images`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>This article has enough meaningful prose before the inline image examples to keep the normal cleaned parser result selected.</p>
                  <p>Here is a formula: <img src="https://www.example.com/latex/formula.png" alt="E equals mc squared"> in context.</p>
                  <p>The same formula <img src="https://www.example.com/latex/formula.png" alt="E equals mc squared"> appears again here.</p>
                  <p>The closing paragraph adds ordinary text so this fixture stays above sparse-content retry thresholds.</p>
                </article>
            """.trimIndent(),
            url = "https://www.example.com/article/repeated-inline-images",
        )

        val markdown = result.content.requireMarkdown()
        val imageCount = Regex(
            """!\[E equals mc squared]\(https://www\.example\.com/latex/formula\.png\)""",
        ).findAll(markdown).count()
        assertEquals(2, imageCount)
    }

    @Test
    fun `opening head div before body is removed with leading divider`() {
        val result = parseHtmlForTest(
            html = """
                <article class="post">
                  <div class="head">
                    <h1>Article Title</h1>
                    <div class="meta"><span>July 13, 2023</span><span>5 min read</span></div>
                  </div>
                  <hr>
                  <div class="body">
                    <p>The web browser is the most used program on any desktop. This paragraph should stay as the first real body paragraph after the opening article header chrome is removed.</p>
                    <p>A second paragraph keeps the selected content stable and verifies that the body wrapper itself remains readable after cleanup.</p>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://example.com/post",
        )

        val markdown = result.content.requireMarkdown()
        assertFalse(markdown.contains("Article Title"))
        assertFalse(markdown.contains("July 13, 2023"))
        assertFalse(markdown.startsWith("---"))
        assertTrue(markdown.startsWith("The web browser is the most used program"))
    }

    @Test
    fun `exact selectors remove enfold hero caption and entry metadata`() {
        val result = parseHtmlForTest(
            html = """
                <main role="main">
                  <article>
                    <div class="big-preview single-big">
                      <a href="/cover.jpg" title="CC0_https://images.example/photo.jpeg">
                        <small class="avia-copyright">CC0_https://images.example/photo.jpeg</small>
                      </a>
                    </div>
                    <div class="entry-content-wrapper">
                      <header class="entry-content-header">
                        <span class="post-meta-infos">
                          <time class="date-container">12 Giugno 2026</time>
                          <span class="text-sep">/</span>
                          <span class="blog-categories">in <a href="/category/cronaca">Cronaca</a></span>
                          <span class="text-sep">/</span>
                          <span class="blog-author">da <a rel="author" href="/author">katherina ricchi</a></span>
                        </span>
                      </header>
                      <div class="entry-content">
                        <h2>Important article subtitle</h2>
                        <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result. This makes Enfold metadata cleanup deterministic while preserving legitimate article content.</p>
                      </div>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://example.com/enfold",
        )

        assertTrue(result.content.requireMarkdown().contains("Important article subtitle"))
        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertFalse(result.content.requireMarkdown().contains("CC0_https"))
        assertFalse(result.content.requireMarkdown().contains("12 Giugno 2026"))
        assertFalse(result.content.requireMarkdown().contains("Cronaca"))
        assertFalse(result.content.requireMarkdown().contains("katherina ricchi"))
        assertFalse(result.content.requireMarkdown().contains("\n/\n"))
    }

    @Test
    fun `exact selectors remove WordPress category chip wrappers`() {
        val result = parseHtmlForTest(
            html = """
                <main role="main">
                  <article class="post-content">
                    <header class="entry-header-outer">
                      <div class="entry-header">
                        <span class="post-cat-wrap">
                          <a class="post-cat tie-cat-1" href="/category/apertura/">Apertura</a>
                          <a class="post-cat tie-cat-2" href="/category/politica/">Politica</a>
                          <a class="post-cat tie-cat-3" href="/category/politica-tedesca/">Politica Tedesca</a>
                        </span>
                      </div>
                    </header>
                    <div class="entry-content">
                      <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result while category chips are removed from the opening article chrome.</p>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://www.ilmitte.com/category-chips",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertFalse(result.content.requireMarkdown().contains("Apertura"))
        assertFalse(result.content.requireMarkdown().contains("Politica"))
        assertFalse(result.content.requireMarkdown().contains("Politica Tedesca"))
    }

    @Test
    fun `content patterns remove opening article header chrome before hinted body`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article id="post">
                    <header>
                      <div class="block-header hide-mobile"><h2>News</h2></div>
                      <h1>Example title duplicated from metadata</h1>
                      <div class="article-aux">
                        <time datetime="2026-06-15T13:38:00+00:00">Mon Jun 15 2026, 09:38 AM EDT · 2 minute read</time>
                      </div>
                      <div class="hero">
                        <p class="image-caption hero-caption">Hero caption duplicated from the cover image.</p>
                      </div>
                      <div class="river-score-wrap">
                        <div class="rumor-head"><span>Rumor Score</span></div>
                        <div class="rumor-foot">Possible</div>
                      </div>
                    </header>
                    <div class="article-body">
                      <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result instead of invoking short-page retries.</p>
                      <p>A second paragraph keeps the selected content stable and confirms that body paragraphs survive after opening article chrome is removed.</p>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://example.com/opening-header-chrome",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(result.content.requireMarkdown().contains("News"))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("2 minute read"))
        assertFalse(result.content.requireMarkdown().contains("Hero caption duplicated from the cover image"))
        assertFalse(result.content.requireMarkdown().contains("Rumor Score"))
        assertFalse(result.content.requireMarkdown().contains("Possible"))
    }

    @Test
    fun `content patterns remove mega article header chrome before article content`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <header class="mega-header">
                      <div class="tags">
                        <a href="/tag/charts/" rel="tag">charts</a>
                        <a href="/tag/data-visualization/" rel="tag">data visualization</a>
                      </div>
                      <h1 class="article-title">Example title duplicated from metadata</h1>
                      <div class="author-row">
                        <img src="https://example.com/avatar.png" width="80" height="80">
                        <a class="author-name" href="/author/example/">Example Author</a>
                        <span>on</span>
                        <time datetime="2026-06-04T13:14:49Z">Jun 4, 2026</time>
                      </div>
                    </header>
                    <div class="article-content">
                      <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result.</p>
                      <p>A second paragraph keeps the selected content stable and confirms that CSS-Tricks style article headers can be removed without losing the post body.</p>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://example.com/mega-header",
        )

        val lines = result.content.requireMarkdown().lines().map { it.trim() }

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(lines.any { it == "charts" || it == "data visualization" || it == "on" || it == "Jun 4, 2026" })
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireHtml().contains("mega-header"))
        assertFalse(result.content.requireHtml().contains("author-row"))
    }

    @Test
    fun `content patterns remove trailing product manager author bio`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <p>The article body should stay because it contains useful prose with enough detail, punctuation, and sentence structure for the normal cleaned parser result to remain stable.</p>
                    <p>A second paragraph keeps the post body substantial while the trailing author profile module is removed from the final reader output.</p>
                  </article>
                  <div class="fig-opaque-footer">
                    <img src="https://example.com/author.png" alt="">
                    <div>
                      <p>Yarden is a Product Manager at Figma focused on developer tools across design, code, and AI.</p>
                    </div>
                    <a href="https://www.linkedin.com/in/example/">LinkedIn</a>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://www.figma.com/blog/example",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article body should stay"))
        assertFalse(markdown.contains("Product Manager at Figma"))
        assertFalse(markdown.contains("LinkedIn"))
    }

    @Test
    fun `content patterns remove publisher header controls and author mini bio around post content`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article class="h-entry">
                    <header>
                      <div class="upper-deck"><span>THE FALLOUT BEGINS</span></div>
                      <h1>Example title duplicated from metadata</h1>
                      <p>Deck text duplicated from the article description.</p>
                      <div class="byline">
                        <a href="/author/example">Example Author</a>
                        <time datetime="2026-06-12T19:26:47+00:00">Jun 12, 2026 3:26 pm</time>
                        <a href="#comments">47</a>
                      </div>
                    </header>
                    <div class="text-settings-dropdown-story">
                      <div class="text-settings">
                        <span>Story text</span>
                        <label>Size</label>
                        <label>Links</label>
                      </div>
                    </div>
                    <div class="layout-wrapper">
                      <div class="post-content post-content-double">
                        <p>The actual post content should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result instead of invoking short-page retries.</p>
                        <p>A second paragraph keeps the selected content stable and confirms that body paragraphs survive after publisher header and reader control chrome is removed.</p>
                      </div>
                    </div>
                    <div class="author-mini-bio">
                      <img src="/author.jpg" alt="Photo of Example Author">
                      <p>Example Author is a senior editor and this author biography should not be part of the article.</p>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://arstechnica.com/publisher-header-controls",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual post content should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(result.content.requireMarkdown().contains("THE FALLOUT BEGINS"))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Deck text duplicated from the article description"))
        assertFalse(result.content.requireMarkdown().contains("Jun 12, 2026"))
        assertFalse(result.content.requireMarkdown().contains("Story text"))
        assertFalse(result.content.requireMarkdown().contains("Size"))
        assertFalse(result.content.requireMarkdown().contains("Links"))
        assertFalse(result.content.requireMarkdown().contains("Example Author is a senior editor"))
        assertFalse(result.content.requireMarkdown().contains("Photo of Example Author"))
    }

    @Test
    fun `exact selectors remove css module byline and linkback roundup chrome`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <div class="byline--3Eec5bcq">
                      <time datetime="2026-06-15T05:56:50-07:00">Monday June 15, 2026 5:56 am PDT</time>
                      by <a href="/author/example" rel="author">Example Author</a>
                    </div>
                    <div class="content--2u3grYDr js-content">
                      <div class="ugc--2nTu61bm">
                        <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result instead of invoking short-page retries.</p>
                        <p>A second paragraph keeps the selected content stable and confirms that body paragraphs survive after CSS-module byline and roundup footer chrome is removed.</p>
                        <div class="linkback">Related Roundup: <a href="/roundup/example">Example Product</a></div>
                      </div>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://www.macrumors.com/css-module-byline",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(result.content.requireMarkdown().contains("Monday June 15"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("Related Roundup"))
        assertFalse(result.content.requireMarkdown().contains("Example Product"))
    }

    @Test
    fun `exact selectors remove TechCrunch article chrome around entry content`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <div class="article__meta">
                      <span>In Brief</span>
                      <p>Posted:</p>
                      <time datetime="2026-06-15T14:45:03+00:00">7:45 AM PDT · June 15, 2026</time>
                    </div>
                    <figure class="wp-block-post-featured-image">
                      <img src="https://example.com/cover.jpg" alt="Cover image">
                      <figcaption class="wp-block-post-featured-image__caption"><strong>Image Credits:</strong>Example Agency</figcaption>
                    </figure>
                    <div class="wp-block-techcrunch-post-authors-list">
                      <img class="post-authors-list__author-thumb" src="/author.jpg" alt="Example Author">
                      <a class="post-authors-list__author" href="/author/example">Example Author</a>
                    </div>
                    <h1 class="wp-block-post-title">Example title duplicated from metadata</h1>
                    <div class="entry-content">
                      <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result instead of invoking short-page retries.</p>
                      <p>A second paragraph keeps the selected content stable and confirms that body paragraphs survive after TechCrunch article chrome is removed.</p>
                      <div class="wp-block-techcrunch-event-cta"><p class="rightrail-promo__description">Get an inside look at what it takes to scale and succeed from unrelated event sponsors.</p></div>
                      <div class="latest-in-pattern"><h2>Latest in Space</h2></div>
                      <div class="wp-block-query"><a href="/related">Related latest article</a></div>
                    </div>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://techcrunch.com/techcrunch-chrome",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(result.content.requireMarkdown().contains("In Brief"))
        assertFalse(result.content.requireMarkdown().contains("Posted:"))
        assertFalse(result.content.requireMarkdown().contains("7:45 AM PDT"))
        assertFalse(result.content.requireMarkdown().contains("Image Credits"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("Get an inside look"))
        assertFalse(result.content.requireMarkdown().contains("Latest in Space"))
        assertFalse(result.content.requireMarkdown().contains("Related latest article"))
    }

    @Test
    fun `partial selectors do not remove code blocks`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Main prose stays with enough words to avoid short-page retry and make removal deterministic for this fixture.</p>
                  <pre class="related-code"><code>val related = "content"</code></pre>
                  <section class="related-posts">Related posts should go</section>
                </article>
            """.trimIndent(),
            url = "https://example.com/partial",
        )

        assertTrue(result.content.requireMarkdown().contains("""val related = "content""""))
        assertFalse(result.content.requireMarkdown().contains("Related posts should go"))
    }

    @Test
    fun `partial selectors preserve prose wrappers with clutter-looking utility classes`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="[&_.visual-newsletter-fallback-image]:hidden">
                    <p>The actual story body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                    <p>A second paragraph keeps this prose wrapper clearly article-like even though one of its utility classes contains a clutter keyword from nested CSS selector syntax.</p>
                  </div>
                  <section class="related-posts">
                    <a href="/one">Related one</a>
                    <a href="/two">Related two</a>
                    <a href="/three">Related three</a>
                  </section>
                </article>
            """.trimIndent(),
            url = "https://example.com/prose-utility-classes",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps this prose wrapper"))
        assertFalse(result.content.requireMarkdown().contains("Related one"))
    }

    @Test
    fun `breadcrumb wrappers are removed as navigation clutter`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div class="article-breadcrumbs">
                    <a href="/world">World</a>
                    <span>Monday 15 June 2026</span>
                  </div>
                  <article>
                    <p>Main prose stays with enough words to avoid short-page retry and make breadcrumb removal deterministic for this fixture. The text includes useful article context, natural punctuation, and additional words so the cleaned result remains trustworthy.</p>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://example.com/breadcrumbs",
        )

        assertTrue(result.content.requireMarkdown().contains("Main prose stays"))
        assertFalse(result.content.requireMarkdown().contains("World"))
        assertFalse(result.content.requireMarkdown().contains("Monday 15 June 2026"))
    }

    @Test
    fun `low scoring removes link heavy related sections and preserves prose`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <section>
                    <p>This prose section should stay because it has meaningful text, punctuation, and a low link density. It explains the article topic in complete sentences and provides enough substance for the parser to trust the cleaned result.</p>
                    <p>Another prose paragraph gives the block enough substance to avoid being treated as clutter. It adds stable article length, natural punctuation, and more words so short-page retry paths do not disable the low-scoring removal being tested.</p>
                  </section>
                  <section>
                    <a href="/one">Related one</a>
                    <a href="/two">Related two</a>
                    <a href="/three">Related three</a>
                    <a href="/four">Related four</a>
                  </section>
                </article>
            """.trimIndent(),
            url = "https://example.com/low-score",
        )

        assertTrue(result.content.requireMarkdown().contains("This prose section should stay"))
        assertFalse(result.content.requireMarkdown().contains("Related one"))
    }

    @Test
    fun `low scoring preserves nested article link lists`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>This article explains a technical topic in enough detail to avoid sparse-page retries. It includes normal prose, punctuation, and useful context before the nested outline so the cleanup pass should treat the list as article content.</p>
                  <ul>
                    <li>
                      Primary topic
                      <ul>
                        <li><a href="/posts/one">First referenced post</a> by Example Author</li>
                        <li><a href="/posts/two">Second referenced post</a> by Example Author</li>
                        <li><a href="/posts/three">Third referenced post</a> by Example Author</li>
                      </ul>
                    </li>
                  </ul>
                </article>
            """.trimIndent(),
            url = "https://example.com/nested-link-list",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("Primary topic"))
        assertTrue(markdown.contains("First referenced post"))
        assertTrue(markdown.contains("Third referenced post"))
    }

    @Test
    fun `content cleanup preserves linked footnote definitions`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>This article body has enough ordinary prose and punctuation for cleanup to run deterministically while keeping the footnote definition available to the markdown writer.<sup><a href="#fn1">1</a></sup></p>
                  <ol class="footnotes">
                    <li id="fn1" role="doc-endnote" class="footnote-item">
                      <div class="footnote-content">
                        <p>they are not <a href="/posts/fixed-goals">wrapper</a> <a href="/posts/wrapper-minds">minds</a></p>
                      </div>
                    </li>
                  </ol>
                </article>
            """.trimIndent(),
            url = "https://example.com/footnote-links",
        )

        assertTrue(
            result.content.requireMarkdown().contains(
                "[^1]: they are not [wrapper](https://example.com/posts/fixed-goals) " +
                    "[minds](https://example.com/posts/wrapper-minds)",
            ),
        )
    }

    @Test
    fun `content patterns remove trailing subscribe blocks but preserve final prose`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing subscription pattern removal deterministic while preserving the legitimate article ending. One more sentence keeps the cleaned article comfortably above the retry threshold.</p>
                  <p>Subscribe to our newsletter for weekly updates and product announcements.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/subscribe",
        )

        assertTrue(result.content.requireMarkdown().contains("The final article paragraph should stay"))
        assertFalse(result.content.requireMarkdown().contains("Subscribe to our newsletter"))
    }

    @Test
    fun `content patterns remove trailing metadata list and marketing cta`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <section class="blog-post-content">
                    <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing metadata and marketing call-to-action cleanup deterministic while preserving the legitimate article ending.</p>
                    <ul class="blog-metadata">
                      <li><svg></svg><span>March 13, 2026</span></li>
                      <li><svg></svg><span>4 min</span></li>
                      <li><svg></svg><span>Share</span></li>
                    </ul>
                  </section>
                  <section class="cta-section">
                    <div class="cta-content">
                      <h2>See how our platform can help your team</h2>
                      <svg></svg>
                      <p>Tips, tutorials, and product updates delivered monthly to your inbox.</p>
                    </div>
                  </section>
                </main>
            """.trimIndent(),
            url = "https://example.com/trailing-cta",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The final article paragraph should stay"))
        assertFalse(markdown.contains("March 13, 2026"))
        assertFalse(markdown.contains("4 min"))
        assertFalse(markdown.contains("Share"))
        assertFalse(markdown.contains("help your team"))
        assertFalse(markdown.contains("delivered monthly"))
    }

    @Test
    fun `content patterns remove nested newsletter signup widgets while preserving prose`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes inline newsletter cleanup deterministic while preserving legitimate article text.</p>
                  <div class="w-promotion-offer promo-article-content-3/4-depth w-promotion-widget" data-nosnippet>
                    <div class="promotion-offer-box">
                      <div class="newsletter-promotion-large">
                        <div class="newsletter-section" data-inview-category="Newsletter Article Content Widget" data-inview-type="loaded_newsletter">
                          <h3>Subscribe to our newsletter for smarter home-screen tips</h3>
                          <div class="form-notes bottom-note">By subscribing, you agree to receive newsletter and marketing emails, and accept our <a href="/terms">Terms of Use</a> and <a href="/privacy">Privacy Policy</a>. You can unsubscribe anytime.</div>
                        </div>
                      </div>
                    </div>
                  </div>
                  <p>The article conclusion should also stay after the newsletter signup is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/newsletter-widget",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Subscribe to our newsletter"))
        assertFalse(result.content.requireMarkdown().contains("marketing emails"))
        assertFalse(result.content.requireMarkdown().contains("Terms of Use"))
        assertFalse(result.content.requireMarkdown().contains("unsubscribe anytime"))
    }

    @Test
    fun `exact selectors remove substack subscription widgets while preserving prose`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the Substack subscription widget removal deterministic while preserving legitimate article text.</p>
                  <div class="subscription-widget-wrap">
                    <div class="subscription-widget show-subscribe">
                      <div class="preamble">
                        <p>Thanks for reading Example Newsletter! Subscribe for free to receive new posts and support my work.</p>
                      </div>
                      <div data-component-name="SubscribeWidget" class="subscribe-widget">
                        <form><input type="email"><button>Subscribe</button></form>
                      </div>
                    </div>
                  </div>
                  <p>The article conclusion should also stay after the subscription widget is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/substack-widget",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article introduction should stay"))
        assertTrue(markdown.contains("The article conclusion should also stay"))
        assertFalse(markdown.contains("Thanks for reading"))
        assertFalse(markdown.contains("Subscribe for free"))
    }

    @Test
    fun `exact selectors remove WordPress Mailchimp newsletter blocks`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes inline Mailchimp cleanup deterministic while preserving legitimate article text.</p>
                  <div class="wp-block-mailchimp-mailchimp">
                    <div class="mc_container">
                      <h2 class="mc_custom_border_hdr">La newsletter del Mitte!</h2>
                      <div class="mc_subheader">
                        <h3>Notizie, novità, eventi dalla Germania</h3>
                      </div>
                    </div>
                  </div>
                  <p>The article conclusion should also stay after the newsletter signup is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://www.ilmitte.com/mailchimp-newsletter",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("La newsletter del Mitte"))
        assertFalse(result.content.requireMarkdown().contains("Notizie, novità"))
    }

    @Test
    fun `content patterns remove trailing recommendation blocks`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing recommendation pattern removal deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so the normal content-pattern cleanup remains the selected result and the recommendation block is evaluated like a real article footer.</p>
                  <section>
                    <h2>Recommended</h2>
                    <a href="/one">First unrelated story</a>
                    <a href="/two">Second unrelated story</a>
                  </section>
                </article>
            """.trimIndent(),
            url = "https://example.com/recommendations",
        )

        assertTrue(result.content.requireMarkdown().contains("The final article paragraph should stay"))
        assertFalse(result.content.requireMarkdown().contains("Recommended"))
        assertFalse(result.content.requireMarkdown().contains("First unrelated story"))
    }

    @Test
    fun `Italian recommendation labels remove nested cards while preserving adjacent prose`() {
        val labels = listOf(
            "POTREBBE INTERESSARTI ANCHE",
            "Potrebbe interessarti",
            "Dalla stessa sezione",
            "I VIDEO PIÙ VISTI",
            "Le più lette",
        )
        for (label in labels) {
            val document = Ksoup.parse(
                """
                <article>
                  <p>Opening article prose with useful information and context should remain here.</p>
                  <div>
                    <div><h3>$label:</h3></div>
                    <div><div>
                      <article><a href="/first"><img src="/first.jpg"><h2>First suggested story</h2></a></article>
                      <article><a href="/second"><img src="/second.jpg"><h2>Second suggested story</h2></a></article>
                    </div></div>
                  </div>
                  <h2>Potrebbe interessarti anche sapere che</h2>
                  <p>Questo dettaglio potrebbe interessarti anche per capire il contesto della notizia.</p>
                  <p>The conclusion contains normal prose and a <a href="/source">source citation</a>.</p>
                </article>
                """.trimIndent(),
            )
            val article = document.selectFirst("article") ?: error("missing article")

            RemovalPipeline.apply(article, mutableListOf())

            assertFalse(article.text().contains("suggested story"), label)
            assertTrue(article.select("img").isEmpty(), label)
            assertTrue(article.text().contains("Opening article prose"), label)
            assertTrue(article.text().contains("Potrebbe interessarti anche sapere che"), label)
            assertTrue(article.text().contains("Questo dettaglio potrebbe interessarti anche"), label)
            assertTrue(article.text().contains("The conclusion"), label)
            assertEquals("/source", article.selectFirst("a")?.attr("href"), label)
        }
    }

    @Test
    fun `content patterns remove inline Polish recommendation cards`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                  <section class="article-list-section">
                    <div class="article-list">
                      <div class="header"><h2>Zobacz również:</h2></div>
                      <div class="card">
                        <a href="/unrelated-story">
                          <article>
                            <img src="/unrelated-story.jpg" alt="Unrelated story">
                            <h2>Unrelated recommended story</h2>
                            <img src="/author.jpg" alt="Unrelated author">
                          </article>
                        </a>
                      </div>
                    </div>
                  </section>
                  <p>The article conclusion should also stay after the inline recommendation card is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/polish-inline-recommendation",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article introduction should stay"), markdown)
        assertTrue(markdown.contains("The article conclusion should also stay"), markdown)
        assertFalse(markdown.contains("Zobacz również"), markdown)
        assertFalse(markdown.contains("Unrelated recommended story"), markdown)
    }

    @Test
    fun `content patterns remove trailing Amazon recommendation heading and product list`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing affiliate recommendation cleanup deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so the normal content-pattern cleanup remains the selected result and the Amazon recommendation block is evaluated like a real article footer.</p>
                  <h4>Worth checking out on Amazon</h4>
                  <ul>
                    <li><a href="https://amzn.to/example-one">First affiliate product</a></li>
                    <li><a href="https://amzn.to/example-two">Second affiliate product</a></li>
                    <li><a href="https://amzn.to/example-three">Third affiliate product</a></li>
                  </ul>
                </article>
            """.trimIndent(),
            url = "https://example.com/amazon-recommendations",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The final article paragraph should stay"))
        assertFalse(markdown.contains("Worth checking out on Amazon"))
        assertFalse(markdown.contains("First affiliate product"))
    }

    @Test
    fun `content patterns remove plain recommendation labels before separator siblings`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                  <div><hr></div>
                  <p>For More on This Topic</p>
                  <div><hr></div>
                  <h2>Second Section</h2>
                  <p>The article conclusion should also stay after the plain recommendation label is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/plain-recommendation-label",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article introduction should stay"))
        assertTrue(markdown.contains("## Second Section"))
        assertTrue(markdown.contains("The article conclusion should also stay"))
        assertFalse(markdown.contains("For More on This Topic"))
    }

    @Test
    fun `content patterns remove recommendation labels wrapped in spans`() {
        val document = Ksoup.parse(
            """
            <div id="root">
              <article>
                <p>The article introduction should stay because it is normal prose with useful information and enough words.</p>
                <p>The article conclusion should also stay after the label is removed. <span><a href="https://example.com/next">Read more</a></span></p>
              </article>
              <div class="container-ft">
                <div class="flex flex-col">
                  <div class="flex items-center"><hr><div><span class="typography-level-2">Recommended For You</span></div></div>
                </div>
              </div>
            </div>
            """.trimIndent(),
        )
        val root = document.selectFirst("#root") ?: error("missing root")

        RemovalPipeline.apply(root, mutableListOf())

        assertTrue(root.text().contains("The article introduction should stay"))
        assertTrue(root.text().contains("Read more"))
        assertFalse(root.text().contains("Recommended For You"))
    }

    @Test
    fun `partial selectors remove prose heavy recommendation footer`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <p>The main article body should stay because it contains useful prose with enough words, punctuation, and sentence structure for the parser to preserve the cleaned result.</p>
                    <p>The final section wraps up the discussion with concluding thoughts and should remain the last reader-visible paragraph.</p>
                  </article>
                  <div class="recommended-footer">
                    <strong>Recommended for You</strong>
                    <div class="recommended-item">
                      <h4><a href="/blog/first-recommended">Understanding Modern Architecture Patterns</a></h4>
                      <p>A comprehensive guide to building scalable distributed systems using modern architectural patterns and best practices for reliability.</p>
                    </div>
                    <div class="recommended-item">
                      <h4><a href="/blog/second-recommended">The Evolution of Enterprise Software</a></h4>
                      <p>Enterprise software has transformed how organizations operate and this summary should not survive as article content.</p>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://example.com/recommendation-footer",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The main article body should stay"))
        assertTrue(markdown.contains("The final section wraps up"))
        assertFalse(markdown.contains("Recommended for You"))
        assertFalse(markdown.contains("A comprehensive guide"))
    }

    @Test
    fun `content patterns remove trailing related link clusters`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <h1>How Coffee Cools</h1>
                  <p>Coffee cools following Newton's law of cooling. The rate of heat loss is proportional to the temperature difference between the coffee and its surroundings.</p>
                  <p>Most models fit two exponential decay terms: a fast rate from heat flow into the mug, and a slow rate from mug to air. This paragraph should remain as the article ending.</p>
                  <section>
                    <p><a href="/pattern/">Maybe there's a pattern here?</a> · <a href="/#science">science</a> <a href="/#ai">AI</a></p>
                    <p><a href="/data-wall/">The real data wall is billions of years of evolution</a> · <a href="/#ai">AI</a> <a href="/#science">science</a></p>
                    <p><a href="/gpt-2/">Why didn't we get GPT-2 in 2005?</a> · <a href="/#science">science</a> <a href="/#economics">economics</a></p>
                  </section>
                  <hr>
                </article>
            """.trimIndent(),
            url = "https://example.com/trailing-related-links",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("Coffee cools following Newton's law"), markdown)
        assertTrue(markdown.contains("This paragraph should remain as the article ending."), markdown)
        assertFalse(markdown.contains("Maybe there's a pattern here?"), markdown)
        assertFalse(markdown.contains("The real data wall"), markdown)
    }

    @Test
    fun `content patterns remove trailing avatar byline date blocks`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <section>
                    <h2>How Acme Corp improved performance with a new architecture</h2>
                    <p>The new architecture delivered significant improvements across all key metrics. Response times dropped by forty percent, deployment frequency increased from weekly to multiple times per day, and the mean time to recovery decreased by seventy percent.</p>
                    <p>The migration story contains enough ordinary article prose to keep the default parser result selected while still leaving a trailing byline block for cleanup. Additional details about rollout phases, deployment safety, operational dashboards, and incident response make the selected article body stable in tests without changing the footer pattern under evaluation.</p>
                    <p>The engineering team also documented the migration process for future platform work. This paragraph keeps the content above the sparse-page retry threshold and ensures the byline cleanup is exercised by the normal removal pipeline.</p>
                  </section>
                  <section>
                    <div>
                      <img alt="Acme avatar" src="/avatar.png" width="32" height="32">
                      <div>
                        <p>By Acme Corp</p>
                        <p>March 4, 2026</p>
                      </div>
                    </div>
                  </section>
                </main>
            """.trimIndent(),
            url = "https://example.com/trailing-byline",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("How Acme Corp improved performance"), markdown)
        assertTrue(markdown.contains("Response times dropped by forty percent"), markdown)
        assertFalse(markdown.contains("By Acme Corp"), markdown)
        assertFalse(markdown.contains("March 4, 2026"), markdown)
    }

    @Test
    fun `content patterns remove orphaned trailing commerce headings after product lists`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article conclusion should remain because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing commerce heading cleanup deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so low scoring product-list cleanup runs before trailing heading cleanup.</p>
                  <h3>Best iPhone accessories</h3>
                  <ul>
                    <li><a href="/one">AirPods Pro discount</a></li>
                    <li><a href="/two">MagSafe car mount</a></li>
                    <li><a href="/three">AirTag battery case</a></li>
                  </ul>
                </article>
            """.trimIndent(),
            url = "https://example.com/product-list-heading",
        )

        assertTrue(result.content.requireMarkdown().contains("The article conclusion should remain"))
        assertFalse(result.content.requireMarkdown().contains("Best iPhone accessories"))
        assertFalse(result.content.requireMarkdown().contains("AirPods Pro discount"))
    }

    @Test
    fun `content patterns remove trailing tag lists`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes the trailing tag-list pattern removal deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so the normal content-pattern cleanup remains the selected result and the tag block is evaluated like a real article footer.</p>
                  <div class="post-tags">
                    <span>Tags:</span>
                    <a href="/tag/kotlin/">Kotlin</a>
                    <strong>-</strong>
                    <a href="/tag/jvm/">JVM</a>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://example.com/tags",
        )

        assertTrue(result.content.requireMarkdown().contains("The final article paragraph should stay"))
        assertFalse(result.content.requireMarkdown().contains("Tags:"))
        assertFalse(result.content.requireMarkdown().contains("/tag/kotlin/"))
        assertFalse(result.content.requireMarkdown().contains("/tag/jvm/"))
    }

    @Test
    fun `content patterns remove nested article footer tags and comment links`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="article-body">
                    <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes nested article-footer cleanup deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so the normal content-pattern cleanup remains the selected result and only footer clutter is removed.</p>
                    <div class="linkback">Tag: <a href="/guide/united-kingdom/">United Kingdom</a></div>
                  </div>
                  <div class="article-footer">
                    <div>[ <a href="https://forums.example.com/threads/story.1/">8 comments</a> ]</div>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://example.com/footer-clutter",
        )

        assertTrue(result.content.requireMarkdown().contains("The final article paragraph should stay"))
        assertFalse(result.content.requireMarkdown().contains("Tag:"))
        assertFalse(result.content.requireMarkdown().contains("United Kingdom"))
        assertFalse(result.content.requireMarkdown().contains("8 comments"))
    }

    @Test
    fun `content patterns remove trailing comment prompt back to top and read more modules`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The final article paragraph should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes trailing comment and recommendation cleanup deterministic while preserving the legitimate article ending. Additional sentences keep this fixture comfortably above the retry threshold, so the normal content-pattern cleanup remains the selected result and only footer clutter is removed.</p>
                  <div class="comments-widget">
                    <p>You must confirm your public display name before commenting</p>
                    <p>Please logout and then login again, you will then be prompted to enter your display name.</p>
                  </div>
                  <div class="scroll-control"><a href="#">Back To Top</a></div>
                  <section>
                    <aside data-mrf-recirculation="article-river-stacked">
                      <div>Read more</div>
                      <a href="/one"><img src="/one.jpg" alt="One">First suggested story</a>
                      <a href="/two"><img src="/two.jpg" alt="Two">Second suggested story</a>
                    </aside>
                  </section>
                </article>
            """.trimIndent(),
            url = "https://example.com/footer-modules",
        )

        assertTrue(result.content.requireMarkdown().contains("The final article paragraph should stay"))
        assertFalse(result.content.requireMarkdown().contains("public display name"))
        assertFalse(result.content.requireMarkdown().contains("Please logout"))
        assertFalse(result.content.requireMarkdown().contains("Back To Top"))
        assertFalse(result.content.requireMarkdown().contains("Read more"))
        assertFalse(result.content.requireMarkdown().contains("First suggested story"))
    }

    @Test
    fun `content patterns keep prose that uses the verb commenting`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article opening should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the story stable while the interview lines are checked.</p>
                  <p><strong>Morgan (on the edit):</strong> You edited your post. I am not commenting on edited posts.</p>
                  <p>She checked the source before commenting on the report.</p>
                  <p>The journalist published an article commenting on the court ruling.</p>
                  <p>I was commenting features out one by one to isolate the crash.</p>
                  <p>The editor cited our commenting on the proposal as a conflict of interest.</p>
                  <p>She was commenting section by section as she reviewed the manuscript.</p>
                  <p>The reviewer was commenting rules out of the configuration to isolate the failure.</p>
                  <p>The article conclusion should stay as well. It contains normal prose, useful punctuation, and enough words to keep the article body stable for this check.</p>
                  <p>Join our commenting forum to share your thoughts.</p>
                  <p>Sign in to enable commenting.</p>
                  <p>Commenting is closed.</p>
                  <p>Article commenting</p>
                  <p>Please log in before commenting.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/interview",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("I am not commenting on edited posts"))
        assertTrue(markdown.contains("The article conclusion should stay"))
        assertTrue(markdown.contains("before commenting on the report"))
        assertTrue(markdown.contains("an article commenting on the court ruling"))
        assertTrue(markdown.contains("commenting features out"))
        assertTrue(markdown.contains("our commenting on the proposal"))
        assertTrue(markdown.contains("commenting section by section"))
        assertTrue(markdown.contains("commenting rules out"))
        assertFalse(markdown.contains("commenting forum"))
        assertFalse(markdown.contains("enable commenting"))
        assertFalse(markdown.contains("Commenting is closed"))
        assertFalse(markdown.contains("Article commenting"))
        assertFalse(markdown.contains("log in before commenting"))
    }

    @Test
    fun `content cleanup removes top comments and trailing product recommendation lists`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article opening should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the story stable while comment and commerce modules are removed.</p>
                  <div class="top-comment">
                    <h2>Top comment by</h2>
                    <span>Liked by 28 people</span>
                    <p>I can't believe they kept this secret until launch day.</p>
                    <a href="#comments">View all comments</a>
                  </div>
                  <p>The article conclusion should stay after the inline comment block is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable.</p>
                  <h3>Best accessories</h3>
                  <ul>
                    <li><a href="https://affiliate.example/product1">Wireless Earbuds</a></li>
                    <li><a href="https://affiliate.example/product2">Battery Case 2-pack</a></li>
                    <li><a href="https://affiliate.example/product3">Car Mount</a></li>
                  </ul>
                </article>
            """.trimIndent(),
            url = "https://example.com/product-announcement",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article opening should stay"))
        assertTrue(markdown.contains("The article conclusion should stay"))
        assertFalse(markdown.contains("Top comment by"))
        assertFalse(markdown.contains("Liked by 28 people"))
        assertFalse(markdown.contains("Best accessories"))
        assertFalse(markdown.contains("Wireless Earbuds"))
    }

    @Test
    fun `content cleanup preserves trailing related links inside blockquote comments`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article body should stay because it contains enough normal prose, punctuation, and context to keep the default cleaned result selected before a trailing quoted social reply.</p>
                  <blockquote>
                    <p><strong>Dave @dave@example.com</strong> · <a href="https://social.example/@dave/1">2026-04-20</a></p>
                    <p><a href="https://social.example/@alice">@alice</a> Related project here</p>
                    <p><a href="https://example.com/related"><img alt="Related Project" src="https://cdn.example.com/related.png"></a></p>
                    <p><a href="https://example.com/related">Related Project</a></p>
                    <p>A similar project with different goals</p>
                  </blockquote>
                </article>
            """.trimIndent(),
            url = "https://social.example/@alice/1",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The article body should stay"))
        assertTrue(markdown.contains("Dave @dave@example.com"), markdown)
        assertTrue(markdown.contains("Related Project"), markdown)
        assertTrue(markdown.contains("A similar project with different goals"), markdown)
    }

    @Test
    fun `exact selectors remove embedded video affiliate and gallery chrome while preserving article content`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes embedded widget cleanup deterministic while preserving legitimate article text. Additional sentences keep this fixture comfortably above the retry threshold, so the normal removal pipeline remains the selected result.</p>
                  <div data-jwp-carousel>
                    <span>Latest Videos From</span>
                    <img src="/video-logo.svg" alt="Video logo">
                  </div>
                  <aside class="hawk-root" data-widget-type="review">
                    <div>Today's best Example Phone deals</div>
                    <div>We check over 250 million products every day for the best prices</div>
                  </aside>
                  <div class="table__instruction">Swipe to scroll horizontally</div>
                  <div class="inline-gallery__count">Image 1 of 9</div>
                  <div class="inline-gallery__arrows">Previous Next</div>
                  <p>The article conclusion should also stay after non-article widget chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://www.androidcentral.com/embedded-widgets",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Latest Videos From"))
        assertFalse(result.content.requireMarkdown().contains("Today's best Example Phone deals"))
        assertFalse(result.content.requireMarkdown().contains("250 million products"))
        assertFalse(result.content.requireMarkdown().contains("Swipe to scroll horizontally"))
        assertFalse(result.content.requireMarkdown().contains("Image 1 of 9"))
        assertFalse(result.content.requireMarkdown().contains("Previous Next"))
        assertFalse(result.content.requireMarkdown().contains("video-logo.svg"))
    }

    @Test
    fun `exact selectors remove embedded audio player chrome while preserving article content`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes embedded audio player cleanup deterministic while preserving legitimate article text.</p>
                  <div id="audioPlayerArticle" data-mp3="/audio.mp3">Caricamento player</div>
                  <div class="audio-player" data-audio-src="/audio.ogg">Loading player</div>
                  <p>The article conclusion should also stay after non-article audio player chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://www.ilpost.it/audio-player",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Caricamento player"))
        assertFalse(result.content.requireMarkdown().contains("Loading player"))
        assertFalse(result.content.requireHtml().contains("audio.mp3"))
        assertFalse(result.content.requireHtml().contains("audio.ogg"))
    }

    @Test
    fun `axios selectors remove social source and read-next chrome while preserving story body`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <span data-cy="time-rubric">17 hours ago - <a href="/technology">Technology</a></span>
                    <ul data-cy="byline-list"><li><a data-cy="byline-author" href="/authors/mcuri">Maria Curi</a></li></ul>
                    <ul data-cy="social-share-top"><li><button>Share</button></li><li><button>Copy</button></li></ul>
                    <div data-vars-event-name="preferred_source_view">
                      <div data-cy="preferred-source-top"><a href="https://google.com/preferences/source?q=example.com">Add Example on Google</a></div>
                      <span role="tooltip">Add Example as your preferred source to see more of our stories on Google.</span>
                    </div>
                    <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes social and source cleanup deterministic while preserving legitimate article text.</p>
                    <p>The article conclusion should also stay after source-preference and recirculation chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    <ul data-cy="social-share-bottom"><li><button>Share</button></li><li><button>Copy</button></li></ul>
                    <div data-vars-event-name="preferred_source_view" data-vars-location="bottom">
                      <div data-cy="preferred-source-bottom"><a href="https://google.com/preferences/source?q=example.com">Add Example on Google</a></div>
                    </div>
                    <section data-cy="what-to-read-next">
                      <h2>What to read next</h2>
                      <a href="/one"><img src="data:image/webp;base64,AAAA" alt="">Suggested story</a>
                    </section>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://www.axios.com/social-source-chrome",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("17 hours ago"))
        assertFalse(result.content.requireMarkdown().contains("Technology"))
        assertFalse(result.content.requireMarkdown().contains("Maria Curi"))
        assertFalse(result.content.requireMarkdown().contains("Add Example on Google"))
        assertFalse(result.content.requireMarkdown().contains("preferred source"))
        assertFalse(result.content.requireMarkdown().contains("What to read next"))
        assertFalse(result.content.requireMarkdown().contains("data:image/webp;base64"))
    }

    @Test
    fun `exact selectors remove embedded top comment module while preserving adjacent prose`() {
        val result = parseHtmlForTest(
            html = """
                <article class="post-content">
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                  <div class="top-comment">
                    <h2 class="h4 top-comment__heading">Top comment by <a href="#comments">Good_ole_pinocchio</a></h2>
                    <span class="top_comment__meta">Liked by 11 people</span>
                    <div class="top-comment__body">
                      <p>"The only negative? I often find myself lifting my left wrist to check the time"</p>
                      <p>This is a reader comment and should not be part of the article body.</p>
                    </div>
                    <a href="#comments">View all comments</a>
                  </div>
                  <p><a href="https://amzn.to/example">At $99</a>, it’s hard to go wrong.</p>
                </article>
            """.trimIndent(),
            url = "https://9to5google.com/top-comment",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(
            result.content.requireMarkdown().contains("[At $99](https://amzn.to/example), it’s hard to go wrong."),
        )
        assertFalse(result.content.requireMarkdown().contains("Top comment by"))
        assertFalse(result.content.requireMarkdown().contains("Liked by 11 people"))
        assertFalse(result.content.requireMarkdown().contains("Good_ole_pinocchio"))
        assertFalse(result.content.requireMarkdown().contains("View all comments"))
    }

    @Test
    fun `exact selectors remove WordPress post thumbnail and social share strip while preserving article body`() {
        val result = parseHtmlForTest(
            html = """
                <html><head>
                  <meta property="og:image" content="https://example.com/cover.webp">
                </head><body>
                  <main>
                    <article class="hentry has-post-thumbnail">
                      <div class="bm-social-top">Share this article:<a class="bm-share" href="/share">Share</a></div>
                      <div class="post-thumbnail">
                        <a class="image-link" href="https://example.com/cover.webp">
                          <img src="https://example.com/cover.webp" alt="Cover">
                        </a>
                      </div>
                      <div class="entry-content">
                        <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                        <p>The article conclusion should also stay after the social share strip and duplicate cover thumbnail are removed. It contains useful article text and stable punctuation.</p>
                      </div>
                    </article>
                  </main>
                </body></html>
            """.trimIndent(),
            url = "https://9to5linux.com/wordpress-cover",
            options = mainSelectorOptions(),
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Share this article"))
        assertFalse(result.content.requireMarkdown().contains("![Cover]"))
        assertFalse(result.content.requireHtml().contains("bm-social-top"))
        assertFalse(result.content.requireHtml().contains("""class="post-thumbnail""""))
    }

    @Test
    fun `content patterns remove ko-fi donation widgets while preserving article body`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                  <div style="margin-top: 20px; display: inline-block; text-align: center;">
                    <p>Enjoyed the article?</p>
                    <a href="https://ko-fi.com/example"><img src="/kofi3.webp" alt="Buy Me a Coffee at ko-fi.com"></a>
                  </div>
                  <p>The article conclusion should also stay after the donation widget is removed. It contains useful article text and stable punctuation.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/donation-widget",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Enjoyed the article"))
        assertFalse(result.content.requireMarkdown().contains("Buy Me a Coffee"))
        assertFalse(result.content.requireMarkdown().contains("ko-fi.com"))
    }

    @Test
    fun `exact selectors remove entry footer sidebar and footer recirculation modules`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <section class="entry">
                    <p>The article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes footer and recirculation cleanup deterministic while preserving legitimate article text.</p>
                    <p>A second paragraph keeps this story body clearly article-like even when sibling story-card, sidebar, and native footer modules are present in the selected main container.</p>
                    <p class="u-text-center u-body-02"><em>ExampleToday is also on Mobile! Download our app to stay updated.</em></p>
                    <section class="l-entry__footer">
                      <p>© Riproduzione riservata</p>
                      <a class="btn-gpsource-bt-article" href="//www.google.com/preferences/source?q=example.com">Add as source</a>
                    </section>
                  </section>
                  <article class="c-story c-story--stack">
                    <span>attualita</span>
                    <h2>Related story should go</h2>
                  </article>
                  <aside class="l-entry__sidebar">
                    <h2>I più letti</h2>
                    <article><h2>Popular story should go</h2></article>
                  </aside>
                  <section data-section-key="article-footer-natives">
                    <h2>In Evidenza</h2>
                    <article><h2>Highlighted story should go</h2></article>
                  </section>
                  <section data-section-key="article-footer-outbrain">
                    <h3>Potrebbe interessarti</h3>
                  </section>
                </main>
            """.trimIndent(),
            url = "https://www.veneziatoday.it/footer-recirculation",
        )

        assertTrue(result.content.requireMarkdown().contains("The article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps this story body"))
        assertFalse(result.content.requireMarkdown().contains("Download our app"))
        assertFalse(result.content.requireMarkdown().contains("Riproduzione riservata"))
        assertFalse(result.content.requireMarkdown().contains("Add as source"))
        assertFalse(result.content.requireMarkdown().contains("Related story should go"))
        assertFalse(result.content.requireMarkdown().contains("I più letti"))
        assertFalse(result.content.requireMarkdown().contains("Popular story should go"))
        assertFalse(result.content.requireMarkdown().contains("In Evidenza"))
        assertFalse(result.content.requireMarkdown().contains("Highlighted story should go"))
        assertFalse(result.content.requireMarkdown().contains("Potrebbe interessarti"))
    }

    @Test
    fun `exact selectors remove article right rail commerce widgets`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="article-body">
                    <p>The article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries.</p>
                    <p>A second paragraph keeps this story body clearly article-like when a commerce sidebar appears as a sibling inside the selected article root.</p>
                  </div>
                  <aside class="single-sidebar right-rail" aria-label="Article sidebar">
                    <div class="widget widget-sidebar widget_block">
                      <div class="widget-decor wp-block-gamespot-blocks-where-to-buy">
                        <h2>Where to Buy</h2>
                        <h3>Loading...</h3>
                        <p>GameSpot may get a commission from retail offers.</p>
                      </div>
                    </div>
                  </aside>
                </article>
            """.trimIndent(),
            url = "https://www.gamespot.com/articles/right-rail-commerce",
        )

        assertTrue(result.content.requireMarkdown().contains("The article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps this story body"))
        assertFalse(result.content.requireMarkdown().contains("Where to Buy"))
        assertFalse(result.content.requireMarkdown().contains("Loading..."))
        assertFalse(result.content.requireMarkdown().contains("GameSpot may get a commission"))
        assertFalse(result.content.requireHtml().contains("right-rail"))
    }

    @Test
    fun `exact selectors remove inline Valnet related article cards while preserving surrounding prose`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The article introduction should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result instead of invoking short-page retries.</p>
                  <div class="display-card article article-card small no-badge active-content" data-nosnippet>
                    <a href="/related-story/"><img src="/related.png" alt="Related story image"></a>
                    <span data-field="label" class="article-card-label"><label>Related</label></span>
                    <div class="w-display-card-content regular article-block">
                      <h5 class="display-card-title"><a href="/related-story/">Related story should go</a></h5>
                      <p class="display-card-excerpt">A recirculated article excerpt should go.</p>
                      <div class="w-display-card-extra"><label class="total-info-label">Posts</label><span>1</span></div>
                      <div class="w-display-card-meta"><span>By </span><a class="article-author" href="/author/example/">Example Author</a></div>
                    </div>
                  </div>
                  <h2>The next real article section should stay</h2>
                  <p>The article body after the inline card should also stay. It contains natural prose, useful punctuation, and enough words to prove the related module can be removed without truncating the story.</p>
                </article>
            """.trimIndent(),
            url = "https://screenrant.com/inline-related-card",
        )

        assertTrue(result.content.requireMarkdown().contains("The article introduction should stay"))
        assertTrue(result.content.requireMarkdown().contains("The next real article section should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article body after the inline card should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Related story should go"))
        assertFalse(result.content.requireMarkdown().contains("A recirculated article excerpt should go"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireHtml().contains("article-card-label"))
    }

    @Test
    fun `exact selectors remove author header and article options chrome while preserving body`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <header>
                    <img src="/cover.jpg" alt="Article cover">
                  </header>
                  <div class="w-article-header-comp">
                    <div class="w-author" data-nosnippet>
                      <span>By</span>
                      <a href="/author">Rahul Naskar</a>
                    </div>
                    <div class="meta_txt article-date">Published Jun 15, 2026, 6:00 AM EDT</div>
                    <div class="with-excerpt" data-nosnippet>
                      I have eight years of experience covering Android, with a focus on apps, features, and platform updates.
                    </div>
                  </div>
                  <section class="article-body">
                    <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result rather than invoking short-page retries. This makes author header and article option cleanup deterministic while preserving legitimate article text.</p>
                    <p>A second paragraph keeps the selected content stable and confirms that body paragraphs survive after surrounding chrome is removed.</p>
                  </section>
                  <aside class="article-options" data-nosnippet>
                    <div class="article-tags">
                      <a href="/utilities/">Utilities</a>
                      <a href="/tag/custom-launcher/">Custom Launcher</a>
                    </div>
                    <div class="follow-container">Follow</div>
                    <div class="follow-container">Followed</div>
                  </aside>
                </article>
            """.trimIndent(),
            url = "https://www.androidpolice.com/author-chrome",
        )

        val lines = result.content.requireMarkdown().lines().map { it.trim() }

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("A second paragraph keeps the selected content stable"))
        assertFalse(lines.any { it == "By" || it == "Follow" || it == "Followed" })
        assertFalse(result.content.requireMarkdown().contains("Rahul Naskar"))
        assertFalse(result.content.requireMarkdown().contains("Published Jun 15"))
        assertFalse(result.content.requireMarkdown().contains("I have eight years of experience covering Android"))
        assertFalse(result.content.requireMarkdown().contains("Utilities"))
        assertFalse(result.content.requireMarkdown().contains("Custom Launcher"))
    }

    @Test
    fun `exact selectors remove author profile boxes while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when the author profile box below the short article is removed from the reader output.</p>
                  <div class="thumbuser row">
                    <img src="/author.jpg" alt="Iacopo De Santis">
                    <div class="upper">autore</div>
                    <div class="serif"><a href="/redazione/iacopo">Iacopo De Santis</a></div>
                    <div>Editore di Pianeta Basket, 26 anni. Sempre connesso con il mondo della palla a spicchi.</div>
                    <a href="https://twitter.example/iacopo">IacopoDeSantis</a>
                  </div>
                  <p>The article conclusion should also stay after the author profile chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://www.pianetabasket.com/author-profile",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("autore"))
        assertFalse(result.content.requireMarkdown().contains("Iacopo De Santis"))
        assertFalse(result.content.requireMarkdown().contains("Editore di Pianeta Basket"))
        assertFalse(result.content.requireMarkdown().contains("IacopoDeSantis"))
    }

    @Test
    fun `exact selectors remove mobile article metadata while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <div role="main">
                  <div class="testo">
                    <div class="data small">
                      15.06.2026 09:05 di
                      <span class="contatta upper"><a href="/redazione/example">Example Author</a></span>
                      <span class="ecc_count_read"><span id="button_letture"><a><span class="box_reading">vedi letture</span></a></span></span>
                    </div>
                    <div class="testo_align">
                      <img src="/story.jpg" alt="Story image">
                      <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when mobile article metadata is removed from the reader output.</p>
                      <p>The article conclusion should also stay after the mobile byline and read-count chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    </div>
                  </div>
                </div>
            """.trimIndent(),
            url = "https://m.pianetabasket.com/mobile-meta",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertTrue(result.content.requireMarkdown().contains("![Story image]"))
        assertFalse(result.content.requireMarkdown().contains("15.06.2026 09:05"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("vedi letture"))
    }

    @Test
    fun `exact selectors remove Citynews event header and byline chrome while preserving body`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article class="l-entry l-entry--infos-square">
                    <header class="l-entry__header">
                      <span class="u-label-02">/</span>
                      <div class="l-grid l-grid--square">
                        <div class="l-grid__item"><span>Dove</span><a href="/eventi/location/piazza-marconi/">Piazza Marconi</a><p><a href="#map">Piazza Guglielmo Marconi</a></p><span>Vigonovo</span></div>
                        <div class="l-grid__item"><span>Quando</span><span>Dal <span>18/06/2026</span></span><span>al <span>21/06/2026</span></span><span>ore 21.00</span></div>
                        <div class="l-grid__item"><span>Prezzo</span><span>Gratis</span></div>
                        <div class="l-grid__item"><span>Altre informazioni</span></div>
                      </div>
                    </header>
                    <section class="l-entry__byline--small">
                      <div class="author">
                        <img alt="Avatar" src="/avatar.png">
                        <span class="author-name">Redazione</span>
                      </div>
                      <time>15 giugno 2026 9:57</time>
                    </section>
                    <section class="c-entry l-entry__body">
                      <p>The actual event article starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when the event metadata grid and byline chrome are removed from the reader output.</p>
                      <p>The event article conclusion should also stay after the event chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                      <p><strong>Dove:</strong> Piazza Marconi, Vigonovo<br><strong>Quando:</strong> dal 18 al 21 giugno 2026<br><strong>Ingresso:</strong> gratuito</p>
                    </section>
                  </article>
                </main>
            """.trimIndent(),
            url = "https://www.veneziatoday.it/event-info-square",
        )

        val lines = result.content.requireMarkdown().lines().map { it.trim() }

        assertTrue(result.content.requireMarkdown().contains("The actual event article starts here"))
        assertTrue(result.content.requireMarkdown().contains("The event article conclusion should also stay"))
        assertTrue(result.content.requireMarkdown().contains("**Dove:** Piazza Marconi, Vigonovo"))
        assertFalse(
            lines.any { it == "/" || it == "Dove" || it == "Quando" || it == "Prezzo" || it == "Altre informazioni" },
        )
        assertFalse(lines.any { it == "Piazza Marconi" || it == "Piazza Guglielmo Marconi" || it == "Redazione" })
        assertFalse(result.content.requireMarkdown().contains("15 giugno 2026 9:57"))
    }

    @Test
    fun `content cleanup removes post footer source follow and promo modules while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <article class="post-content">
                  <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when publisher footer chrome is removed from the reader output.</p>
                  <p>The story conclusion should also stay after source badges, author-follow prompts, affiliate disclaimers, and visitor promos are removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                  <h2>More on Google Pixel:</h2>
                  <ul>
                    <li><a href="/related-one">Related one</a></li>
                    <li><a href="/related-two">Related two</a></li>
                    <li><a href="/related-three">Related three</a></li>
                  </ul>
                  <p><em><strong>Follow Ben:</strong> <a href="/twitter">Twitter/X</a>, <a href="/threads">Threads</a>, and <a href="/instagram">Instagram</a></em></p>
                  <div class="google-preferred-source-badge">
                    <a href="https://google.com/preferences/source?q=https://example.com">
                      <img src="/preferred-source-dark.png" alt="Add Example as a preferred source on Google">
                    </a>
                  </div>
                  <div class="ad-disclaimer-container">
                    <p class="disclaimer-affiliate"><em>FTC: We use income earning auto affiliate links.</em> <a href="/about">More.</a></p>
                  </div>
                  <div id="after_disclaimer_placement">
                    <div class="visitor-promo" data-nosnippet="true">
                      You’re reading Example News, day after day. Be sure to check out our homepage and follow Example on Twitter, Facebook, and LinkedIn to stay in the loop. Don’t know where to start? Check out our exclusive stories, reviews, how-tos, and subscribe to our YouTube channel.
                    </div>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://9to5google.com/footer-chrome",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The story conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("More on Google Pixel"))
        assertFalse(result.content.requireMarkdown().contains("Related one"))
        assertFalse(result.content.requireMarkdown().contains("Follow Ben"))
        assertFalse(result.content.requireMarkdown().contains("preferred source on Google"))
        assertFalse(result.content.requireMarkdown().contains("FTC: We use income earning"))
        assertFalse(result.content.requireMarkdown().contains("You’re reading Example News"))
        assertFalse(result.content.requireMarkdown().contains("subscribe to our YouTube channel"))
    }

    @Test
    fun `exact selectors remove category chips and author latest posts boxes while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="post-cats-list">
                    <span class="category-button"><a href="/category/basketball/">Basketball</a></span>
                    <span class="category-button"><a href="/category/news/">News</a></span>
                  </div>
                  <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when category chips and an author latest-posts box are removed from the reader output.</p>
                  <p>The article conclusion should also stay after author recirculation chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                  <div class="abh_box abh_box_down abh_box_business">
                    <ul class="abh_tabs">
                      <li class="abh_about"><a href="#abh_about">About</a></li>
                      <li class="abh_posts"><a href="#abh_posts">Latest Posts</a></li>
                    </ul>
                    <section class="vcard author abh_about_tab abh_tab">
                      <img src="/author.jpg" alt="Roberto Caporilli">
                      <a href="/author/roberto-caporilli/">Roberto Caporilli</a>
                    </section>
                    <section class="abh_posts_tab abh_tab">
                      <div>Latest posts by Roberto Caporilli <a href="/author/roberto-caporilli/">see all</a></div>
                      <ul>
                        <li><a href="/old-story/">Old recirculated story</a> - 14 Giugno 2026</li>
                      </ul>
                    </section>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.basketuniverso.it/category-author-chrome",
        )

        val lines = result.content.requireMarkdown().lines().map { it.trim() }

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(lines.any { it == "Basketball" || it == "News" || it == "About" || it == "Latest Posts" })
        assertFalse(result.content.requireMarkdown().contains("Roberto Caporilli"))
        assertFalse(result.content.requireMarkdown().contains("Latest posts by"))
        assertFalse(result.content.requireMarkdown().contains("Old recirculated story"))
    }

    @Test
    fun `exact selectors remove future newsletter author bio and popular box slices`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when Future-style newsletter, author bio, and latest-article slices are removed from the reader output.</p>
                  <p>The article conclusion should also stay after recirculation chrome is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                  <div id="slice-container-newsletterForm-example" class="slice-container slice-container-newsletterForm">
                    <div class="newsletter-form__wrapper newsletter-form__wrapper--inbodyContent">
                      <p class="newsletter-form__strapline">Get the latest news from Example, your trusted companion.</p>
                    </div>
                  </div>
                  <div id="slice-container-authorBio-example" class="slice-container slice-author-bio authorBio-example slice-container-authorBio">
                    <div class="author author__default-layout">
                      <img src="/author.jpg" alt="Example Author">
                      <div class="author__name"><a href="/author/example">Example Author</a></div>
                      <div class="author__role">News Writer &amp; Reviewer</div>
                      <div class="author__biography"><p>Example Author has written about consumer tech for years.</p></div>
                    </div>
                  </div>
                  <div id="slice-container-popularBox" class="slice-container popular-box-slice popularBox slice-container-popularBox">
                    <section class="popular-box">
                      <div class="popular-box__label__tab" role="heading">LATEST ARTICLES</div>
                      <ol>
                        <li><a href="/latest-one" data-mrf-recirculation="popular-list">First latest article</a></li>
                        <li><a href="/latest-two" data-mrf-recirculation="popular-list">Second latest article</a></li>
                      </ol>
                    </section>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.androidcentral.com/future-slices",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Get the latest news from Example"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("News Writer & Reviewer"))
        assertFalse(result.content.requireMarkdown().contains("LATEST ARTICLES"))
        assertFalse(result.content.requireMarkdown().contains("First latest article"))
    }

    @Test
    fun `content cleanup removes Vox-style article lede package author and follow modules`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="duet--article--lede">
                    <p>Header summary text should not be part of the reader article.</p>
                    <p>by Example Writer</p>
                    <time>Jun 15, 2026, 3:52 PM UTC</time>
                    <img src="/cover.jpg" alt="Cover image">
                    <cite>Image: Example Photo Desk / Example Site</cite>
                  </div>
                  <div class="duet--layout--entry-body">
                    <div class="story-package-card">
                      <a href="/series/age-checks">
                        <div>Part Of</div>
                        <div>Let me see some ID: age verification is spreading across the internet</div>
                        <div>see all updates</div>
                      </a>
                    </div>
                    <div class="writer-summary">
                      <span id="follow-author-standard_article_details-example">Example Writer</span>
                      <span>is a news writer covering all things consumer tech.</span>
                    </div>
                    <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when The Verge style header, package, author, and follow modules are removed.</p>
                    <p>The article conclusion should also stay after footer follow modules are removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    <div class="duet--article--block-placement duet--article--article-body-component">
                      <div>
                        <div class="duet--article--scorecard" id="product-card-example">
                          <a href="https://example.com/product">
                            <img src="/product.jpg" alt="Product photo" style="position:absolute;height:100%;width:100%">
                          </a>
                          <p>6</p>
                          <p>Verge Score</p>
                          <h3>Sony Xperia 1 VIII</h3>
                          <h4>The Good</h4>
                          <ul><li>Capable cameras</li></ul>
                          <h4>The Bad</h4>
                          <ul><li>Middling battery life</li></ul>
                        </div>
                      </div>
                    </div>
                    <div class="topic-follow-module">
                      <strong>Follow topics and authors</strong>
                      from this story to see more like this in your personalized homepage feed and to receive email updates.
                      <ul><li>Example Writer</li></ul>
                    </div>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.theverge.com/vox-style-article",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Header summary text"))
        assertFalse(result.content.requireMarkdown().contains("Part Of"))
        assertFalse(result.content.requireMarkdown().contains("Let me see some ID"))
        assertFalse(result.content.requireMarkdown().contains("Example Writer"))
        assertFalse(result.content.requireMarkdown().contains("Verge Score"))
        assertFalse(result.content.requireMarkdown().contains("Sony Xperia 1 VIII"))
        assertFalse(result.content.requireMarkdown().contains("Middling battery life"))
        assertFalse(result.content.requireHtml().contains("position:absolute"))
        assertFalse(result.content.requireMarkdown().contains("Follow topics and authors"))
        assertFalse(result.content.requireMarkdown().contains("personalized homepage"))
    }

    @Test
    fun `exact selectors remove Business Insider post chrome while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <main role="main">
                  <section class="post-byline subtle" data-component-type="post-byline">
                    <div class="byline-wrapper as-byline">
                      <span class="sep">By</span>
                      <a class="byline-link byline-author-name" href="/author/example-writer">Example Writer</a>
                      <span class="follow-button rich-tooltip">
                        <span>You're currently following this author! Want to unfollow? Unsubscribe via the link in your email.</span>
                      </span>
                    </div>
                  </section>
                  <section id="post-body" class="post-body grid-area-post-body" data-component-type="post-body">
                    <div class="post-details">
                      <div class="timestamp label-md" data-component-type="timestamp">
                        <time class="timestamp js-date-format" data-timestamp="2026-06-15T17:19:08.464Z">2026-06-15T17:19:08.464Z</time>
                      </div>
                    </div>
                    <section class="post-body-content post-story-body-content" data-component-type="post-body-content">
                      <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when publisher byline, timestamp, related video, and back-home chrome are removed.</p>
                      <section class="post-video-recirc" data-component-type="post-video-recirc">
                        <header class="post-video-recirc-header">Related video</header>
                        <article class="post-video-recirc-article">
                          <div class="post-video-recirc-title">What are the real-life consequences of AI?</div>
                        </article>
                      </section>
                      <p>The article conclusion should also stay after the inline video recirculation unit is removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    </section>
                  </section>
                  <section class="back-to-home-container">
                    <a class="back-to-home-link" href="/"><span class="back-to-home-text">HOME</span></a>
                  </section>
                </main>
            """.trimIndent(),
            url = "https://www.businessinsider.com/post-chrome",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("By"))
        assertFalse(result.content.requireMarkdown().contains("Example Writer"))
        assertFalse(result.content.requireMarkdown().contains("currently following this author"))
        assertFalse(result.content.requireMarkdown().contains("2026-06-15T17:19:08.464Z"))
        assertFalse(result.content.requireMarkdown().contains("Related video"))
        assertFalse(result.content.requireMarkdown().contains("real-life consequences of AI"))
        assertFalse(result.content.requireMarkdown().contains("HOME"))
    }

    @Test
    fun `content cleanup removes Entrepreneur header controls while preserving deck and story`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <header>
                    <div class="tw:text-lg">
                      <p>In some cases, the bonuses amount to more than a teacher's salary for the entire year.</p>
                    </div>
                    <div class="tw:text-sm tw:uppercase tw:mb-6 tw:font-sans tw:border-y tw:border-slate-200">
                      By
                      <span><a href="/author/example-writer">Example Writer</a></span>
                      <span role="separator">|</span>
                      <span>edited by <a href="/author/example-editor">Example Editor</a></span>
                      <span role="separator">|</span>
                      <time datetime="2026-06-15T17:58:02+00:00">Jun 15, 2026</time>
                      <a href="https://www.google.com/preferences/source?q=example.com">Add Example</a>
                      <a href="#ep-comments">Comment</a>
                    </div>
                  </header>
                  <div class="classifai-listen-to-post-wrapper">
                    <div class="classifai-post-audio-heading">Listen to this post</div>
                  </div>
                  <audio id="classifai-post-audio-player" src="/post.mp3"></audio>
                  <h2>Key Takeaways</h2>
                  <ul><li>The useful takeaway should stay in the article output.</li></ul>
                  <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when publisher byline, editor, preferred-source, comment, and audio controls are removed.</p>
                  <p>The article conclusion should also stay after the article header controls are removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                </article>
            """.trimIndent(),
            url = "https://www.entrepreneur.com/entrepreneur-header-controls",
        )

        assertTrue(result.content.requireMarkdown().contains("In some cases, the bonuses amount"))
        assertTrue(result.content.requireMarkdown().contains("Key Takeaways"))
        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertFalse(result.content.requireMarkdown().contains("By"))
        assertFalse(result.content.requireMarkdown().contains("Example Writer"))
        assertFalse(result.content.requireMarkdown().contains("edited by"))
        assertFalse(result.content.requireMarkdown().contains("Example Editor"))
        assertFalse(result.content.requireMarkdown().contains("Jun 15, 2026"))
        assertFalse(result.content.requireMarkdown().contains("Add Example"))
        assertFalse(result.content.requireMarkdown().contains("Comment"))
        assertFalse(result.content.requireMarkdown().contains("Listen to this post"))
    }

    @Test
    fun `content cleanup removes related content card runs after story prose`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div class="page-container tw:border-b">
                    <span class="tw:mx-3 tw:flex">/</span>
                  </div>
                  <article>
                    <header>
                      <p>The article deck should stay because it introduces the actual story with useful context and natural punctuation.</p>
                    </header>
                    <div class="story-body">
                      <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when a publisher related-content card run follows the article body.</p>
                      <p>The article conclusion should also stay after related cards are removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    </div>
                  </article>
                  <div class="tw:mb-2 tw:border-t tw:border-slate-200">
                    <h2>Related Content</h2>
                  </div>
                  <section class="tw:grid tw:sm:grid-cols-2 tw:gap-x-10">
                    <article class="tw:mb-12 is-entire-card-clickable">
                      <img src="/agentic-ai.jpg" alt="">
                      <div>Business Ideas</div>
                      <h3><a href="/related-one">5 Things Companies Get Wrong About Agentic AI</a></h3>
                      <div>By <a href="/author/dean-guida">Dean Guida</a></div>
                    </article>
                    <article class="tw:mb-12 is-entire-card-clickable">
                      <img src="/meta.jpg" alt="">
                      <div>Business News</div>
                      <h3><a href="/related-two">Mark Zuckerberg Admits Meta Made Mistakes</a></h3>
                      <div>By <a href="/author/jonathan-small">Jonathan Small</a></div>
                    </article>
                  </section>
                </main>
            """.trimIndent(),
            url = "https://example.com/related-content-cards",
            options = mainSelectorOptions(),
        )

        assertTrue(result.content.requireMarkdown().contains("The article deck should stay"))
        assertTrue(result.content.requireMarkdown().contains("The actual story starts here"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().lines().map { it.trim() }.any { it == "/" })
        assertFalse(result.content.requireMarkdown().contains("Related Content"))
        assertFalse(result.content.requireMarkdown().contains("5 Things Companies Get Wrong About Agentic AI"))
        assertFalse(result.content.requireMarkdown().contains("Dean Guida"))
        assertFalse(result.content.requireMarkdown().contains("Mark Zuckerberg Admits Meta Made Mistakes"))
        assertFalse(result.content.requireHtml().contains("is-entire-card-clickable"))
    }

    @Test
    fun `content cleanup removes image only publisher article card after story prose`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article>
                    <div data-cy="article-content" class="article-content">
                      <p>The actual story starts here with enough natural language, punctuation, and context to keep the default cleaned parse result selected. It should survive when publisher recirculation cards follow the article body.</p>
                      <p>The article conclusion should also stay after related cards are removed. It contains normal prose, useful punctuation, and enough words to keep the article body stable in the cleaned result.</p>
                    </div>
                  </article>
                  <div class="font-graphik flex-1 group flex flex-col gap-lg relative" data-cy="article-wrapper">
                    <a class="aspect-[3/2] relative" href="/2026/06/15/what-is-us-iran-deal-nuclear-uranium-strait-hormuz-israel/">
                      <img alt="wh" data-cy="article-card-image" src="https://fortune.com/img-assets/wp-content/uploads/2026/06/AP26163613353392.jpg">
                    </a>
                    <div class="flex flex-col gap-sm">
                      <span data-cy="article-card-date">June 15, 2026</span>
                      <span data-cy="time-ago-wrapper">4 hours ago</span>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://fortune.com/2026/06/15/beagle-breeding-farm-wisconsin-protests-closed/",
            options = mainSelectorOptions(),
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("The actual story starts here"))
        assertTrue(markdown.contains("The article conclusion should also stay"))
        assertFalse(markdown.contains("AP26163613353392"))
        assertFalse(markdown.contains("4 hours ago"))
        assertFalse(result.content.requireHtml().contains("article-card-image"))
    }

    @Test
    fun `content cleanup removes trending author bio and skeleton recirculation modules`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div class="container-ft">
                    <div data-cy="trending-top-bar">
                      <h1>Trending</h1>
                      <h1>1</h1>
                      <h1>2</h1>
                      <h1>3</h1>
                    </div>
                  </div>
                  <div data-cy="article-wrapper">
                    <span>
                      <a data-cy="article-section-eyebrow" href="/section/north-america/">North America</a>
                      <a data-cy="article-tag-eyebrow" href="/tag/animals/">Animals</a>
                    </span>
                    <h1 data-cy="article-title">Example title duplicated from metadata</h1>
                    <article data-cy="article-content" class="article-content">
                      <p>The actual article body should stay because it is normal prose with useful information. It includes enough words, punctuation, and context for the parser to keep the default cleaned result.</p>
                      <p>The article conclusion should also stay after publisher top bars, author cards, and skeleton recirculation sections are removed from the broad main selection.</p>
                    </article>
                    <div id="author-bio" data-cy="authors-bio-cards">
                      <span>About the Author</span>
                      <div data-cy="author-bio">By <a href="/author/ap">The Associated Press</a></div>
                      <a data-cy="author-see-full-bio" href="/author/ap">See full bio<span>Right Arrow Button Icon</span></a>
                    </div>
                  </div>
                  <div class="container-ft flex flex-col min-h-[1100px]">
                    <div class="flex flex-col layout-gap-md">
                      <span>Latest in North America</span>
                      <div class="animate-pulse bg-helper">Finance</div>
                      <div class="animate-pulse bg-helper">Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam</div>
                      <span class="animate-pulse bg-helper">By Fortune Editors</span>
                      <span class="animate-pulse bg-helper">October 20, 2025</span>
                    </div>
                    <div class="flex flex-col layout-gap-md">
                      <span>Most Popular</span>
                      <div class="animate-pulse bg-helper">Finance</div>
                      <div class="animate-pulse bg-helper">Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam</div>
                      <span class="animate-pulse bg-helper">By Fortune Editors</span>
                      <span class="animate-pulse bg-helper">October 20, 2025</span>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://fortune.com/publisher-chrome",
            options = mainSelectorOptions(),
        )

        val lines = result.content.requireMarkdown().lines().map { it.trim() }

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Trending"))
        assertFalse(lines.any { it == "# 1" || it == "# 2" || it == "# 3" })
        assertFalse(lines.any { it == "North America" || it == "Animals" })
        assertFalse(result.content.requireMarkdown().contains("About the Author"))
        assertFalse(result.content.requireMarkdown().contains("The Associated Press"))
        assertFalse(result.content.requireMarkdown().contains("Right Arrow Button Icon"))
        assertFalse(result.content.requireMarkdown().contains("Latest in North America"))
        assertFalse(result.content.requireMarkdown().contains("Most Popular"))
        assertFalse(result.content.requireMarkdown().contains("Lorem ipsum dolor sit amet"))
        assertFalse(result.content.requireMarkdown().contains("Fortune Editors"))
    }

    @Test
    fun `content cleanup removes copied tooltip blogger byline and pager chrome`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div class="adb-detail">
                    <div class="adb-detail__info">
                      <p>19 May 2026</p>
                    </div>
                    <hr>
                    <div class="copy-tooltip">
                      <span class="copy-tooltiptext">Link copied to clipboard</span>
                    </div>
                    <div class="adb-detail__content">
                      <div>
                        <div class="separator" style="clear: both; text-align: left;">Posted by Android XR Team</div>
                        <div class="separator" style="clear: both; text-align: center;">
                          <a href="/hero.png"><img src="/hero.png" width="1200" height="600"></a>
                        </div>
                        <p>The actual article body should stay because it contains normal explanatory prose about a developer program and gives the reader useful context.</p>
                        <p>The article conclusion should also stay before the publisher previous and next post navigation controls are removed.</p>
                      </div>
                    </div>
                    <hr>
                    <div class="blog-pager pagination" id="blog-pager">
                      <a class="blog-pager-newer-link page-button" href="/newer" title="Newer Post"><span>Newer post</span></a>
                      <a class="blog-pager-older-link page-button" href="/older" title="Older Post"><span>Older post</span></a>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://android-developers.googleblog.com/blogger-post",
            options = mainSelectorOptions(),
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertTrue(result.content.requireMarkdown().contains("hero.png"))
        assertFalse(result.content.requireMarkdown().contains("Link copied to clipboard"))
        assertFalse(result.content.requireMarkdown().contains("Posted by Android XR Team"))
        assertFalse(result.content.requireMarkdown().contains("Newer post"))
        assertFalse(result.content.requireMarkdown().contains("Older post"))
        assertFalse(result.content.requireMarkdown().trim().endsWith("---"))
        assertFalse(result.content.requireHtml().contains("copy-tooltip"))
        assertFalse(result.content.requireHtml().contains("blog-pager"))
    }

    @Test
    fun `content cleanup removes JetBrains product masthead author chrome and discovery links`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div class="top-page">
                    <a href="/kotlin/"><img src="/kotlin.svg" alt="Kotlin logo"><h2>Kotlin</h2></a>
                    <p>A concise multiplatform language developed by JetBrains</p>
                  </div>
                  <section class="article-section">
                    <div class="content js-toc-content">
                      <a class="tag" href="/kotlin/category/news/">News</a>
                      <h1>Example title duplicated from metadata</h1>
                      <div class="author-post">
                        <img src="/author.jpg" alt="Example Author">
                        <a href="/author/example">Example Author</a>
                        <time datetime="2026-05-21">May 21, 2026</time>
                      </div>
                      <p>The actual article body should stay because it contains normal explanatory prose about a language support policy and gives the reader useful context.</p>
                      <p>The article conclusion should also stay before publisher navigation and discovery blocks are removed from the cleaned result.</p>
                      <div class="content__pagination">
                        <a href="/previous">Prev post</a>
                        <a href="/next">Next post</a>
                      </div>
                    </div>
                    <a class="toc-opener" href="#toc">Open table of contents</a>
                  </section>
                  <div class="section light-gray-bg">
                    <div class="container">
                      <div class="section__head"><h2>Discover more</h2></div>
                      <div class="row">
                        <a class="card img-visible" href="/related-one"><img src="/one.jpg" alt="">Related KotlinConf article</a>
                        <a class="card img-visible" href="/related-two"><img src="/two.jpg" alt="">Another related article</a>
                      </div>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://blog.jetbrains.com/kotlin/jetbrains-post",
            options = mainSelectorOptions(),
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Kotlin logo"))
        assertFalse(result.content.requireMarkdown().contains("A concise multiplatform language"))
        assertFalse(result.content.requireMarkdown().contains("News"))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("Prev post"))
        assertFalse(result.content.requireMarkdown().contains("Next post"))
        assertFalse(result.content.requireMarkdown().contains("Open table of contents"))
        assertFalse(result.content.requireMarkdown().contains("Discover more"))
        assertFalse(result.content.requireMarkdown().contains("Related KotlinConf article"))
        assertFalse(result.content.requireHtml().contains("top-page"))
        assertFalse(result.content.requireHtml().contains("author-post"))
        assertFalse(result.content.requireHtml().contains("content__pagination"))
    }

    @Test
    fun `content cleanup removes BBC headline byline placeholders and social footer`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div data-component="headline-block">
                    <h1>Example title duplicated from metadata</h1>
                  </div>
                  <div data-component="byline-block">
                    <time datetime="2026-06-15T05:21:13.657Z">15 hours ago</time>
                    <span>Example Reporter</span>
                    <span>and</span>
                    <span>Second Reporter, Essex</span>
                  </div>
                  <div data-component="image-block">
                    <figure>
                      <img class="hide-when-no-script" aria-label="image unavailable" src="https://static.files.example/grey-placeholder.png">
                      <img src="https://example.com/hero.jpg" alt="Real hero image">
                      <figcaption>Real hero caption should stay.</figcaption>
                    </figure>
                  </div>
                  <div data-component="text-block">
                    <p>The actual article body should stay because it contains normal explanatory prose from a reported news story and gives the reader useful context.</p>
                  </div>
                  <div data-component="text-block">
                    <p>The article conclusion should also stay before publisher contact prompts and social follow prompts are removed from the cleaned result.</p>
                  </div>
                  <div data-component="text-block">
                    <p><b>Do you have a story suggestion for Essex? Contact us below.</b></p>
                  </div>
                  <div data-component="text-block">
                    <p><i>Follow Essex news on </i><a href="/sounds">BBC Sounds</a>, <a href="/facebook">Facebook</a>, <a href="/instagram">Instagram</a> and <a href="/x">X</a>.</p>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.bbc.com/news/articles/example",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertTrue(result.content.requireMarkdown().contains("![Real hero image](https://example.com/hero.jpg)"))
        assertTrue(result.content.requireMarkdown().contains("Real hero caption should stay."))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("15 hours ago"))
        assertFalse(result.content.requireMarkdown().contains("Example Reporter"))
        assertFalse(result.content.requireMarkdown().contains("Second Reporter"))
        assertFalse(result.content.requireMarkdown().contains("grey-placeholder"))
        assertFalse(result.content.requireMarkdown().contains("image unavailable"))
        assertFalse(result.content.requireMarkdown().contains("Do you have a story suggestion"))
        assertFalse(result.content.requireMarkdown().contains("Follow Essex news on"))
        assertFalse(result.content.requireMarkdown().contains("BBC Sounds"))
        assertFalse(result.content.requireHtml().contains("""data-component="headline-block""""))
        assertFalse(result.content.requireHtml().contains("""data-component="byline-block""""))
        assertFalse(result.content.requireHtml().contains("hide-when-no-script"))
    }

    @Test
    fun `BBC UK cleanup removes metadata image rendition and related stories`() {
        val result = parseHtmlForTest(
            html = """
                <html>
                  <head>
                    <meta property="og:image" content="https://ichef.bbci.co.uk/ace/branded_news/1200/cpsprodpb/abcd/live/hero.jpg">
                  </head>
                  <body>
                    <main>
                      <article>
                        <div data-block="image">
                          <figure>
                            <img src="https://ichef.bbci.co.uk/ace/standard/2048/cpsprodpb/abcd/live/hero.jpg" alt="Duplicated hero image">
                          </figure>
                        </div>
                        <div data-block="byline">Example Reporter</div>
                        <div data-block="metadata">Published today</div>
                        <div data-block="text">
                          <p>The actual BBC article body should stay because it contains enough normal explanatory prose to remain stable during content selection and cleanup.</p>
                          <p>A second paragraph provides enough detail for the article body while the metadata image rendition and recirculation block are removed.</p>
                        </div>
                        <div data-block="image">
                          <figure>
                            <img src="https://ichef.bbci.co.uk/ace/standard/1024/cpsprodpb/efgh/live/body.jpg" alt="Body image">
                            <figcaption>A meaningful body image caption.</figcaption>
                          </figure>
                        </div>
                        <div data-block="promoList">
                          <h2>More on this story</h2>
                          <a href="/news/articles/related">Related recommendation</a>
                        </div>
                      </article>
                    </main>
                  </body>
                </html>
            """.trimIndent(),
            url = "https://www.bbc.co.uk/news/articles/example",
        )

        val markdown = result.content.requireMarkdown()
        assertEquals(
            "https://ichef.bbci.co.uk/ace/branded_news/1200/cpsprodpb/abcd/live/hero.jpg",
            result.metadata.image,
        )
        assertFalse(markdown.contains("Duplicated hero image"), markdown)
        assertFalse(markdown.contains("Example Reporter"), markdown)
        assertFalse(markdown.contains("Published today"), markdown)
        assertFalse(markdown.contains("More on this story"), markdown)
        assertFalse(markdown.contains("Related recommendation"), markdown)
        assertTrue(markdown.contains("The actual BBC article body"), markdown)
        assertTrue(markdown.contains("![Body image]"), markdown)
        assertTrue(markdown.contains("A meaningful body image caption."), markdown)
    }

    @Test
    fun `content cleanup removes BuzzFeed post header byline bio and comments wrapper`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <header class="postHead_postHead__xEyos postHead">
                    <a href="/badge/world-cup"><img src="/badge.png" alt="World Cup 2026 badge"></a>
                    <h1>Example title duplicated from metadata</h1>
                    <p>Example dek duplicated from metadata.</p>
                    <time datetime="2026-06-15T19:06:44.000Z">Posted 27 minutes ago</time>
                  </header>
                  <div class="post_article__U0mpv post_buzzfeed__G3TlM">
                    <div class="post_content__w3pdf">
                      <div class="headline-byline_adaptiveBylineContainer__fvxcl">
                        <img src="/author.jpg" alt="Example Author">
                        <span>by</span>
                        <span>Example Author</span>
                        <span>BuzzFeed Staff</span>
                        <p>I'm the culture editor here at BuzzFeed, where this author bio should not appear in the article body.</p>
                      </div>
                      <div data-module="subbuzz-text">
                        <h2>The actual article body should stay because it starts the useful story content.</h2>
                      </div>
                      <div data-module="subbuzz-text">
                        <p>The article conclusion should also stay before comments chrome is removed from the cleaned result.</p>
                      </div>
                      <div class="CommentsWrapper_commentsWrapper__Qe9Al">
                        <h2 id="reactions-title">Comments</h2>
                      </div>
                    </div>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.buzzfeed.com/example/post",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("World Cup 2026 badge"))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Example dek duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Posted 27 minutes ago"))
        assertFalse(result.content.requireMarkdown().contains("Example Author"))
        assertFalse(result.content.requireMarkdown().contains("BuzzFeed Staff"))
        assertFalse(result.content.requireMarkdown().contains("culture editor here at BuzzFeed"))
        assertFalse(result.content.requireMarkdown().contains("Comments"))
        assertFalse(result.content.requireHtml().contains("postHead"))
        assertFalse(result.content.requireHtml().contains("headline-byline"))
        assertFalse(result.content.requireHtml().contains("reactions-title"))
    }

    @Test
    fun `exact selectors remove article header chrome and in article recirculation`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <header class="a-article-grid__header">
                    <div class="article-kicker">Loose Lips</div>
                    <h1>Example title duplicated from metadata</h1>
                    <div class="article-excerpt">Example dek duplicated from metadata.</div>
                  </header>
                  <div class="a-article-grid__author">
                    <time datetime="2026-06-15T14:00:00Z">June 15, 2026</time>
                  </div>
                  <div class="a-article-grid__featured-media">
                    <img src="https://example.com/hero.jpg" alt="Hero image">
                  </div>
                  <div class="a-content">
                    <p>The actual article intro should stay because it contains useful reporting and normal prose for the reader output.</p>
                    <section class="brands-most-popular recirculation-modules trending-in-article">
                      <h2>Trending Stories</h2>
                      <article><h3>Jelly Roll Files for Divorce From Bunnie Xo</h3></article>
                    </section>
                    <p>The article conclusion should also stay after the in-article recirculation module is removed from the cleaned result.</p>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.rollingstone.com/rollingstone-article",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article intro should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertTrue(result.content.requireHtml().contains("""class="a-article-grid__featured-media""""))
        assertFalse(result.content.requireMarkdown().contains("Loose Lips"))
        assertFalse(result.content.requireMarkdown().contains("Example title duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("Example dek duplicated from metadata"))
        assertFalse(result.content.requireMarkdown().contains("June 15, 2026"))
        assertFalse(result.content.requireMarkdown().contains("Trending Stories"))
        assertFalse(result.content.requireMarkdown().contains("Jelly Roll Files for Divorce From Bunnie Xo"))
        assertFalse(result.content.requireHtml().contains("a-article-grid__header"))
        assertFalse(result.content.requireHtml().contains("a-article-grid__author"))
        assertFalse(result.content.requireHtml().contains("trending-in-article"))
    }

    @Test
    fun `exact selectors remove Gutenberg article footer sidebar newsletter and video chrome`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <div class="entry-content">
                    <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                    <div class="wp-block-savage-platform-primis-video">
                      <h2 class="wp-block-savage-platform-primis-video__heading">Videos by PopCulture.com</h2>
                    </div>
                    <p>The article conclusion should also stay before the publisher template modules are removed from the cleaned result.</p>
                  </div>
                  <div class="wp-block-group entry-footer">
                    <hr class="entry-footer__sep">
                    <section class="wp-block-group more-like-this"><h2>Next Article</h2></section>
                  </div>
                  <aside class="wp-block-group entry-aside">
                    <section class="wp-block-group more-like-this"><h2>More Celebrity</h2></section>
                    <div class="wp-block-savage-platform-beehiiv-form">
                      <h2>Your inbox just got relevant</h2>
                      <p>Sign up to get the latest pop culture scoop and celebrity news.</p>
                    </div>
                  </aside>
                  <section class="wp-block-group alignwide">
                    <div class="wp-block-group section-heading"><h2>Most Viewed</h2></div>
                  </section>
                </article>
            """.trimIndent(),
            url = "https://popculture.com/celebrity-news/example",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Videos by PopCulture.com"))
        assertFalse(result.content.requireMarkdown().contains("Next Article"))
        assertFalse(result.content.requireMarkdown().contains("More Celebrity"))
        assertFalse(result.content.requireMarkdown().contains("Your inbox just got relevant"))
        assertFalse(result.content.requireMarkdown().contains("Most Viewed"))
        assertFalse(result.content.requireHtml().contains("wp-block-savage-platform-primis-video"))
        assertFalse(result.content.requireHtml().contains("entry-footer"))
        assertFalse(result.content.requireHtml().contains("entry-aside"))
        assertFalse(result.content.requireHtml().contains("wp-block-savage-platform-beehiiv-form"))
    }

    @Test
    fun `exact selectors remove Valnet display card rating widgets`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                  <div class="display-card type-screen medium" data-show-streamrentbuy-links="true" data-include-community-rating="true">
                    <div class="display-card-rate user-rating" data-is-stars-user-rating-widget="true">
                      <h3 class="rating-title">Your Rating</h3>
                      <label>10 stars</label>
                      <label>1 star</label>
                      <div class="rating-text">Rate Now</div>
                      <div class="rating-text rate-number">0<em>/10</em></div>
                      <a class="review-link" href="/db/example/#thread">Leave a Review</a>
                      <p class="comment-msg">Your comment has not been saved</p>
                    </div>
                    <h5 class="display-card-title"><a href="/db/tv-show/example/">Example Show</a></h5>
                    <div class="dc-tags-genre"><a>Comedy</a><a>Drama</a></div>
                    <div class="w-display-card-info"><dl><dt>Release Date</dt><dd>2000</dd></dl></div>
                    <div class="display-card-footer">Powered by ScreenRant</div>
                  </div>
                  <p>The article conclusion should also stay after the display-card rating widget is removed.</p>
                </article>
            """.trimIndent(),
            url = "https://screenrant.com/valnet-display-card",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Your Rating"))
        assertFalse(result.content.requireMarkdown().contains("10 stars"))
        assertFalse(result.content.requireMarkdown().contains("Rate Now"))
        assertFalse(result.content.requireMarkdown().contains("Leave a Review"))
        assertFalse(result.content.requireMarkdown().contains("Your comment has not been saved"))
        assertFalse(result.content.requireMarkdown().contains("Example Show"))
        assertFalse(result.content.requireMarkdown().contains("Powered by ScreenRant"))
        assertFalse(result.content.requireHtml().contains("""class="display-card"""))
        assertFalse(result.content.requireHtml().contains("data-include-community-rating"))
    }

    @Test
    fun `exact selectors remove comment jump links and loading placeholders`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                  <p>The article conclusion should also stay before comment loading chrome is removed from the cleaned result.</p>
                  <div class="o-comments-link">
                    <a class="c-link a-content-ignore" href="#article-comments">Jump to Comments</a>
                  </div>
                  <div id="article-comments">
                    <noscript>JavaScript is required to load the comments.</noscript>
                    <div id="comments-loading" style="display:none">Loading comments...</div>
                    <div id="comments-loaded"></div>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://variety.com/comment-widget",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertFalse(result.content.requireMarkdown().contains("Jump to Comments"))
        assertFalse(result.content.requireMarkdown().contains("Loading comments"))
        assertFalse(result.content.requireMarkdown().contains("JavaScript is required to load the comments"))
        assertFalse(result.content.requireHtml().contains("o-comments-link"))
        assertFalse(result.content.requireHtml().contains("comments-loading"))
        assertFalse(result.content.requireHtml().contains("article-comments"))
    }

    @Test
    fun `exact selectors remove Android Authority source and comment chrome`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <div><p>Affiliate links on Android Authority may earn us a commission. <a href="/external-links/">Learn more.</a></p></div>
                  <div><a href="https://www.androidauthority.com/mobile/">Mobile</a></div>
                  <div>The Android 17-based update brings critical display, camera, and stability patches.</div>
                  <div><span>By</span><p>34 minutes ago</p><a href="https://andauth.co/AAGooglePrefSource">Add AndroidAuthority on Google</a></div>
                  <figure><img src="https://example.com/hero.jpg" alt="Hero"></figure>
                  <div><a href="https://andauth.co/AAGoogleDiscoverSource">Follow us on Google Discover</a><a href="https://andauth.co/AAGooglePreferredSource">Add us as preferred source</a></div>
                  <div data-container-type="content">
                    <p><strong>Don’t want to miss the best from <em>Android Authority</em>?</strong></p>
                    <ul>
                      <li>Set us as a <a href="https://andauth.co/AAGoogleDiscoverSource">favorite source in Google Discover</a>.</li>
                      <li>You can also set us as a <a href="https://andauth.co/AAGooglePreferredSource">preferred source in Google Search</a>.</li>
                    </ul>
                  </div>
                  <div data-container-type="content"><p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p></div>
                  <div data-container-type="content"><p>The update also includes enough normal article prose to keep the default parser result selected while Android Authority source prompts and comment policy modules are removed. Additional reporting text describes the release timing, patch quality, rollout details, and reader impact so the cleanup test does not depend on sparse-page retry behavior.</p></div>
                  <div data-container-type="content"><p>Readers should still see the core article body after chrome removal. This final paragraph adds stable article length, realistic punctuation, and enough words for the default removal policy to remain the chosen parse result.</p></div>
                  <div><div>Follow</div></div>
                  <div data-container-type="content"><p>Thank you for being part of our community. Read our <a href="https://www.androidauthority.com/android-authority-comment-policy/">Comment Policy</a> before posting.</p></div>
                </main>
            """.trimIndent(),
            url = "https://www.androidauthority.com/example",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("![Hero](https://example.com/hero.jpg)"))
        assertFalse(result.content.requireMarkdown().contains("Affiliate links on Android Authority"))
        assertFalse(result.content.requireMarkdown().contains("Mobile"))
        assertFalse(result.content.requireMarkdown().contains("The Android 17-based update brings critical display"))
        assertFalse(result.content.requireMarkdown().contains("Add AndroidAuthority on Google"))
        assertFalse(result.content.requireMarkdown().contains("Follow us on Google Discover"))
        assertFalse(result.content.requireMarkdown().contains("Don’t want to miss the best"))
        assertFalse(result.content.requireMarkdown().contains("preferred source in Google Search"))
        assertFalse(result.content.requireMarkdown().contains("Thank you for being part of our community"))
        assertFalse(result.content.requireMarkdown().contains("Comment Policy"))
    }

    @Test
    fun `exact selectors remove PhoneArena article chrome while preserving story`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p><strong>The phone is still a force to be reckoned with.</strong></p>
                  <div class="content-header-widgets">
                    <div class="content-comments-counter"><span class="comments-count">0</span></div>
                    <div class="author">
                      <img src="https://example.com/preslav.webp" alt="Preslav Mladenov">
                      <span class="author-label">By</span>
                      <a class="author-name" rel="author" href="/team/preslav.m">Preslav Mladenov</a>
                    </div>
                    <div class="content-date"><time>Published: Jun 16, 2026, 2:26 AM</time></div>
                  </div>
                  <div class="content-disclaimer">We may earn a commission if you make a purchase from the links on this page.</div>
                  <figure><img src="https://example.com/hero.jpg" alt="Hero"></figure>
                  <div class="content-body">
                    <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                    <p>The article conclusion should also stay before PhoneArena footer chrome is removed from the cleaned result.</p>
                  </div>
                  <div class="content-after-content-row"><a class="gnews-wrapper-down" href="/google-news">Follow us on Google News</a></div>
                  <div class="content-author-byline">
                    <span>View Full Bio</span>
                    <p>Preslav Mladenov is a News and Affiliate Content Writer at PhoneArena.</p>
                    <div class="author-byline-latest-title">Read the latest from Preslav Mladenov</div>
                  </div>
                  <div class="discussions-latest">
                    <div class="discussions-latest-title">Latest Discussions</div>
                    <a href="/discussions/example">Galaxy A16 5G Takeover</a>
                    <a href="/community-zone">Discover more from the community</a>
                  </div>
                  <div class="phone-links">
                    <div class="phone-links-title">Explore Related Devices</div>
                    <a href="/reviews/motorola-razr-ultra-2025-review_id7206">Motorola Razr Ultra (2025) Review</a>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.phonearena.com/news/example_id1",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("The article conclusion should also stay"))
        assertTrue(result.content.requireMarkdown().contains("![Hero](https://example.com/hero.jpg)"))
        assertTrue(result.content.requireMarkdown().contains("The phone is still a force"))
        assertFalse(result.content.requireMarkdown().contains("Preslav Mladenov"))
        assertFalse(result.content.requireMarkdown().contains("Published: Jun 16"))
        assertFalse(result.content.requireMarkdown().contains("We may earn a commission"))
        assertFalse(result.content.requireMarkdown().contains("Follow us on Google News"))
        assertFalse(result.content.requireMarkdown().contains("View Full Bio"))
        assertFalse(result.content.requireMarkdown().contains("Latest Discussions"))
        assertFalse(result.content.requireMarkdown().contains("Galaxy A16 5G Takeover"))
        assertFalse(result.content.requireMarkdown().contains("Discover more from the community"))
        assertFalse(result.content.requireMarkdown().contains("Explore Related Devices"))
        assertFalse(result.content.requireHtml().contains("content-header-widgets"))
        assertFalse(result.content.requireHtml().contains("content-author-byline"))
        assertFalse(result.content.requireHtml().contains("discussions-latest"))
        assertFalse(result.content.requireHtml().contains("phone-links"))
    }

    @Test
    fun `exact selectors remove SI source recirculation author and breadcrumb chrome`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <header>
                    <div class="mb-4 flex items-center justify-between text-grey font-group-tiny">
                      <div class="flex items-center">
                        <a href="/nfl/draft/onsi/authors/just-melo" data-testtype="author-link">Justin Melo</a>
                        <span>|</span>
                      </div>
                    </div>
                    <figure><img src="https://example.com/hero.jpg" alt="Hero" width="720" height="405"><figcaption>Hero caption stays.</figcaption></figure>
                  </header>
                  <div class="article-content">
                    <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                    <p>Sources familiar with the Seahawks confirm Stephens is well-liked within the building. This conclusion should stay before SI footer chrome is removed.</p>
                    <div data-testid="google-news-widget"><span>Add us as a preferred source on <span>Google</span></span></div>
                  </div>
                  <div data-mm-recirc class="voltax-recirculation-widget">
                    <div class="rw-widget-loading"><p>Loading recommendations... Please wait while we load personalized content recommendations</p></div>
                  </div>
                  <div class="flex flex-col gap-5 my-[30px]">
                    <hr>
                    <div>
                      <span>Published <time datetime="2026-06-16T10:00:04Z">1 hour ago</time></span>
                      <span>| Modified <time datetime="2026-06-16T10:00:04Z">1 hour ago</time></span>
                    </div>
                    <div>
                      <a href="/nfl/draft/onsi/authors/just-melo" data-testtype="author-link">JUSTIN MELO</a>
                      <p data-testtype="author-bio">Justin Melo is the publisher of NFL Draft on SI, a Sports Illustrated channel.</p>
                      <a href="https://x.com/JustinM_NFL" data-testtype="x-link">Follow JustinM_NFL</a>
                    </div>
                  </div>
                  <div class="my-8">
                    <a href="https://www.si.com/nfl/draft/onsi">Home</a>
                    <span>/</span>
                    <a href="https://www.si.com/nfl/draft/onsi/late-round-expert">Late-Round Expert</a>
                  </div>
                </article>
            """.trimIndent(),
            url = "https://www.si.com/nfl/draft/onsi/late-round-expert/example",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("Sources familiar with the Seahawks confirm Stephens"))
        assertFalse(result.content.requireMarkdown().contains("Justin Melo"))
        assertFalse(result.content.requireMarkdown().contains("Add us as a preferred source"))
        assertFalse(result.content.requireMarkdown().contains("Loading recommendations"))
        assertFalse(result.content.requireMarkdown().contains("Published"))
        assertFalse(result.content.requireMarkdown().contains("Modified"))
        assertFalse(result.content.requireMarkdown().contains("Follow JustinM"))
        assertFalse(result.content.requireMarkdown().contains("Late-Round Expert"))
        assertFalse(result.content.requireHtml().contains("google-news-widget"))
        assertFalse(result.content.requireHtml().contains("data-mm-recirc"))
        assertFalse(result.content.requireHtml().contains("author-bio"))
    }

    @Test
    fun `exact selectors remove Motorsport story footer widgets while preserving article prose`() {
        val result = parseHtmlForTest(
            html = """
                <main>
                  <article class="ms-page">
                    <div class="ms-article-content">
                      <p>The actual article body should stay because it contains useful reporting and enough prose for the selected content.</p>
                      <p>So it's part of the learning process as a year one.</p>
                      <h2>Photos from Barcelona-Catalunya GP - Sunday</h2>
                    </div>
                    <div class="ms-article-end"><h4>Share Or Save This Story</h4></div>
                    <div class="msnt-article-prev-next"><span>Previous article</span><a>Lewis Hamilton's first Ferrari win celebrations spill into the streets in Italy</a></div>
                    <div class="ms-comments-wrapper"><h3 id="top-comments-title">Top Comments</h3></div>
                  </article>
                  <div class="ms-inarticle-widgets">
                    <div class="ms-items-widget ms-items-widget--more-from-author" data-widget="more-from">
                      <span class="ms-item-more-from__label">More from</span>
                      <address>Oleg Karpov</address>
                      <a>McLaren labels upgraded Ferrari best F1 chassis after Lewis Hamilton's Barcelona win</a>
                    </div>
                    <div class="ms-items-widget ms-items-widget--latest-news" data-widget="latest-news">
                      <span class="msnt-heading__title">Latest news</span>
                    </div>
                    <div class="ms-items-widget ms-items-widget--prime-content-fullwidth" data-widget="prime-content-fullwidth">
                      <span>Discover prime content</span>
                    </div>
                    <div class="adblock-content-blocked">
                      <h3>Subscribe and access Motorsport.com with your ad-blocker.</h3>
                    </div>
                  </div>
                </main>
            """.trimIndent(),
            url = "https://www.motorsport.com/f1/news/example/10830609/",
        )

        assertTrue(result.content.requireMarkdown().contains("The actual article body should stay"))
        assertTrue(result.content.requireMarkdown().contains("So it's part of the learning process"))
        assertFalse(result.content.requireMarkdown().contains("Photos from Barcelona"))
        assertFalse(result.content.requireMarkdown().contains("Share Or Save This Story"))
        assertFalse(result.content.requireMarkdown().contains("Previous article"))
        assertFalse(result.content.requireMarkdown().contains("Top Comments"))
        assertFalse(result.content.requireMarkdown().contains("More from"))
        assertFalse(result.content.requireMarkdown().contains("Latest news"))
        assertFalse(result.content.requireMarkdown().contains("Discover prime content"))
        assertFalse(result.content.requireMarkdown().contains("Subscribe and access Motorsport.com"))
        assertFalse(result.content.requireHtml().contains("ms-article-end"))
        assertFalse(result.content.requireHtml().contains("ms-inarticle-widgets"))
        assertFalse(result.content.requireHtml().contains("adblock-content-blocked"))
    }

    @Test
    fun `duplicate images are removed after first occurrence`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes the image context clearly and avoids short retry paths with stable text.</p>
                  <img src="/image.png" alt="First">
                  <img src="/image.png" alt="Duplicate">
                </article>
            """.trimIndent(),
            url = "https://example.com/images",
        )

        assertTrue(result.content.requireHtml().contains("""alt="First""""))
        assertFalse(result.content.requireHtml().contains("""alt="Duplicate""""))
    }

    @Test
    fun `promoted noscript image variants are removed when preview image already exists`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes the image context clearly and avoids short retry paths with stable text.</p>
                  <figure>
                    <div>
                      <div>
                        <img src="https://cdn.example.com/max/60/hero.png?q=20" width="1200" height="800" role="presentation">
                      </div>
                      <img width="1200" height="800" role="presentation">
                      <noscript>
                        <img src="https://cdn.example.com/max/2400/hero.png" width="1200" height="800" role="presentation">
                      </noscript>
                    </div>
                    <figcaption>Hero caption.</figcaption>
                  </figure>
                </article>
            """.trimIndent(),
            url = "https://example.com/images",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("![](https://cdn.example.com/max/60/hero.png?q=20)"))
        assertFalse(markdown.contains("https://cdn.example.com/max/2400/hero.png"))
    }

    @Test
    fun `small linked author avatar images are preserved`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <a href="/@author"><img src="/avatar.jpg" alt="Example Author" width="48" height="48"></a>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes the story clearly and keeps a linked author avatar available for reader output.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/images",
        )

        assertTrue(result.content.requireMarkdown().contains("[![Example Author](https://example.com/avatar.jpg)]"))
    }

    @Test
    fun `repeated images in separate captioned figures are preserved`() {
        val result = parseHtmlForTest(
            html = """
                <article>
                  <figure>
                    <img src="/hero.webp" alt="Hero image caption.">
                    <figcaption>Header caption. Photo Credit / Agency</figcaption>
                  </figure>
                  <h2>Article heading</h2>
                  <figure>
                    <img src="/hero.webp" alt="Hero image caption.">
                    <figcaption>Body caption. Photo Credit / Agency</figcaption>
                  </figure>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes why the same image can appear once in a page header and again inside the article body.</p>
                </article>
            """.trimIndent(),
            url = "https://example.com/images",
        )

        val markdown = result.content.requireMarkdown()
        val imageCount = Regex("""!\[Hero image caption.]\(https://example\.com/hero\.webp\)""")
            .findAll(markdown)
            .count()
        assertEquals(2, imageCount)
        assertTrue(markdown.contains("Header caption. Photo Credit / Agency"))
        assertTrue(markdown.contains("Body caption. Photo Credit / Agency"))
    }

    @Test
    fun `cover image duplicating metadata image is removed`() {
        val result = parseHtmlForTest(
            html = """
                <html><head>
                  <meta property="og:image" content="https://example.com/cover.png">
                </head><body>
                  <article>
                    <div class="post-thumbnail"><img src="/cover.png" alt="Cover"></div>
                    <p>Article prose has enough words to keep the default cleaned parse result. It describes the article content clearly and avoids short retry paths with stable text.</p>
                  </article>
                </body></html>
            """.trimIndent(),
            url = "https://example.com/article",
        )

        assertEquals("https://example.com/cover.png", result.metadata.image)
        assertFalse(result.content.requireHtml().contains("""alt="Cover""""))
        assertFalse(result.content.requireHtml().contains("""class="post-thumbnail""""))
    }

    @Test
    fun `captioned feature image duplicating metadata image is preserved`() {
        val result = parseHtmlForTest(
            html = """
                <html><head>
                  <meta property="og:image" content="https://example.com/cover.png">
                </head><body>
                  <article>
                    <div class="featured-image">
                      <figure>
                        <img src="/cover.png" alt="Captioned cover">
                        <small class="item-img-caption">Credit: Example</small>
                      </figure>
                    </div>
                    <p>Article prose has enough words to keep the default cleaned parse result. It describes the article content clearly and avoids short retry paths with stable text.</p>
                  </article>
                </body></html>
            """.trimIndent(),
            url = "https://example.com/article",
        )

        assertEquals("https://example.com/cover.png", result.metadata.image)
        assertTrue(result.content.requireMarkdown().contains("![Captioned cover](https://example.com/cover.png)"))
    }

    @Test
    fun `data flag set to false is not a clutter hint while a true flag still is`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>GTA 6 revolves around Jason and <a href="https://example.com/lucia" data-is-sponsored="false">Lucia</a>, two criminals who are also lovers.</p>
              <div data-sponsored="true"><a href="https://shop.example.com/deal">Sponsored deal</a></div>
              <p>The article conclusion remains after the widget.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.text().contains("revolves around Jason and Lucia, two criminals"))
        assertFalse(article.text().contains("Sponsored deal"))
    }

    @Test
    fun `ad container placeholders are removed`() {
        val document = Ksoup.parse(
            """
            <article>
              <p>Opening article prose stays in place.</p>
              <div class="ad-container ad-wrapper fluid-style" style="min-height: 280px;">
                <div class="ad-placeholder default-variant"><div class="ad-placeholder-box"><span>Ad</span></div></div>
              </div>
              <p>Closing article prose stays in place.</p>
            </article>
            """.trimIndent(),
        )
        val article = document.selectFirst("article") ?: error("missing article")

        RemovalPipeline.apply(article, mutableListOf())

        assertTrue(article.select(".ad-container, .ad-placeholder").isEmpty())
        assertEquals("Opening article prose stays in place. Closing article prose stays in place.", article.text())
    }

    @Test
    fun `trailing labels of removed link lists are not left behind`() {
        // Long enough (over 200 words) that the parse keeps the default removal policy.
        val prose = "<p>Article prose has enough words to keep the default cleaned parse result. " +
            "It describes the article content clearly and avoids short retry paths with stable text.</p>"
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  ${prose.repeat(10)}
                  <p>A second paragraph keeps the article long enough for the default parse to settle on the article body.</p>
                  <hr>
                  <p><strong>Check out our other content:</strong></p>
                  <div><p>Quick Links</p><nav><a href="https://example.com/tag">Tag</a></nav></div>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/article",
        )

        val markdown = result.content.requireMarkdown()
        assertTrue(markdown.contains("A second paragraph keeps the article long enough"))
        assertFalse(markdown.contains("Check out our other content"))
        assertFalse(markdown.contains("Quick Links"))
    }

    @Test
    fun `noscript fallback before a lazy image with a placeholder src is one image`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes the article content clearly and avoids short retry paths with stable text.</p>
                  <figure class="image">
                    <noscript><img class="thumbnail" alt="Jason and Lucia" src="https://cdn.example.com/photo-1920.jpg"></noscript>
                    <img class="lazy-img" width="1920" height="1080" alt="Jason and Lucia" src="data:image/svg+xml,%3Csvg%20xmlns=%22http://www.w3.org/2000/svg%22%3E%3C/svg%3E" data-srcset="https://cdn.example.com/photo-1920.jpg?w=640 640w, https://cdn.example.com/photo-1920.jpg 1920w">
                    <figcaption>Jason and Lucia might have history</figcaption>
                  </figure>
                  <p>A second paragraph keeps the article long enough for the default parse to settle on the article body.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/article",
        )

        val images = Ksoup.parse(result.content.requireHtml()).select("img")
        assertEquals(1, images.size)
        assertEquals("https://cdn.example.com/photo-1920.jpg", images.first()?.attr("src"))
    }

    @Test
    fun `lazy image with a placeholder src renders its largest srcset image`() {
        val result = parseHtmlForTest(
            html = """
                <html><body><article>
                  <p>Article prose has enough words to keep the default cleaned parse result. It describes the article content clearly and avoids short retry paths with stable text.</p>
                  <figure>
                    <img alt="Liberty City" src="data:image/gif;base64,R0lGODlhAQABAAAAACw=" data-srcset="https://cdn.example.com/city.jpg?w=640 640w, https://cdn.example.com/city.jpg?w=1600 1600w">
                    <figcaption>Liberty City could be a surprise location</figcaption>
                  </figure>
                  <p>A second paragraph keeps the article long enough for the default parse to settle on the article body.</p>
                </article></body></html>
            """.trimIndent(),
            url = "https://example.com/article",
        )

        val image = Ksoup.parse(result.content.requireHtml()).selectFirst("img") ?: error("missing image")
        assertEquals("https://cdn.example.com/city.jpg?w=1600", image.attr("src"))
    }

    @Test
    fun `byline metadata pattern keeps its matches`() {
        listOf(
            "By Jane Doe | Jan 5, 2024",
            "  by Jane Doe, edited by John Roe",
            "By Jane Doe · Reviewed by Dr. Roe",
            "BY JANE DOE | Updated: September 12, 2025",
        ).forEach { assertTrue(BYLINE_METADATA_STRIP_PATTERN.containsMatchIn(it), it) }
        listOf(
            "Jane Doe | Jan 5, 2024",
            "By Jane Doe",
            "By Jane Doe Jan 5, 2024",
            "by a" + "|a".repeat(340),
            "By Jane Doe\nedited by John Roe",
        ).forEach { assertFalse(BYLINE_METADATA_STRIP_PATTERN.containsMatchIn(it), it) }
    }

    @Test
    fun `byline metadata pattern skips pipe-heavy text quickly`() {
        // The full pattern took about 11 ms per paragraph like this; it runs for every short paragraph.
        val paragraph = "by a" + "|a".repeat(340)
        val elapsed = kotlin.time.measureTime {
            repeat(2_000) { BYLINE_METADATA_STRIP_PATTERN.containsMatchIn(paragraph) }
        }
        assertTrue(elapsed.inWholeSeconds < 5, "2,000 checks took $elapsed")
    }

    @Test
    fun `removal rules never detach the content root`() {
        listOf(
            "<div id=\"root\"><h2>Related articles</h2></div>",
            "<div id=\"root\"><a href=\"/a\">A</a> <a href=\"/b\">B</a> <a href=\"/c\">C</a></div>",
            "<div id=\"root\" class=\"quiz\"><h2>Quiz time</h2><input type=\"radio\"><input type=\"radio\"></div>",
        ).forEach { html ->
            val content = Ksoup.parse("<html><body>$html</body></html>").getElementById("root")!!
            val debug = mutableListOf<RemovalRecord>()

            RemovalPipeline.apply(content, debug)

            assertNotNull(content.parent(), "content was detached for $html")
        }
    }

    private fun mainSelectorOptions() = testOptions(customExtractors = listOf(MainSelectorExtractor))

    private object MainSelectorExtractor : Extractor {
        override val id: String = "test-main-selector"
        override val contentSelectors: List<String> = listOf("main")
    }
}
