package com.prof18.klead.internal.content

import com.fleeksoft.ksoup.Ksoup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MainContentDetectorTest {
    @Test
    fun `body fallback selects a single titled blog post outside its sidebar`() {
        val document = Ksoup.parse(
            """
            <div class="sidebar"><h1>Example Blog</h1><p>Site description and copyright.</p></div>
            <div class="content container">${titledPost("story")}</div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("story", detected.element.id())
        assertEquals("div.post", detected.selectedSelector)
    }

    @Test
    fun `body fallback selects a single substantial post content wrapper`() {
        val story = "The post body sits in the wrapper a WordPress plugin adds. ".repeat(12)
        val document = Ksoup.parse(
            """
            <div class="page-path"><a href="/">Home</a> Story title</div>
            <h1>Story title</h1>
            <div class="content"><div class="bialty-container" id="story"><p>$story</p></div></div>
            <div class="latest"><p>${"Latest articles and deals from the sidebar. ".repeat(20)}</p></div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("story", detected.element.id())
        assertEquals("div.bialty-container", detected.selectedSelector)
    }

    @Test
    fun `body fallback keeps the body when several post content wrappers form a listing`() {
        val excerpt = "An excerpt from one of the posts on a listing page. ".repeat(8)
        val document = Ksoup.parse(
            """
            <div class="bialty-container"><p>$excerpt</p></div>
            <div class="bialty-container"><p>$excerpt</p></div>
            """.trimIndent(),
        )

        assertEquals("body", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `body fallback to main narrows to its lone article and drops a sibling modal`() {
        val document = Ksoup.parse(
            mainBesideLongPaywall(article = "<article id=\"story\"><h1>Story</h1><p>$STORY</p></article>"),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("story", detected.element.id())
        assertTrue("gifted" !in detected.element.text())
    }

    @Test
    fun `body fallback to main keeps main when it holds several articles`() {
        val document = Ksoup.parse(
            mainBesideLongPaywall("<article><p>$STORY</p></article><article><p>$STORY</p></article>"),
        )

        assertEquals("main", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `body fallback to main keeps a lead figure and opening paragraph beside the lone article`() {
        val document = Ksoup.parse(
            mainBesideLongPaywall(
                article = "<article><p>$STORY</p></article>",
                siblings = "<figure><img src=\"https://example.com/lead.jpg\"></figure><p>The opening paragraph.</p>",
            ),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("main", detected.selectedSelector)
        assertTrue(detected.element.text().contains("The opening paragraph."))
    }

    @Test
    fun `body fallback to main keeps an ARIA heading beside the lone article`() {
        val document = Ksoup.parse(
            mainBesideLongPaywall(
                article = "<article><p>$STORY</p></article>",
                siblings = "<div role=\"heading\" aria-level=\"1\">Story headline</div>",
            ),
        )

        assertEquals("main", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `main narrows to the article column when a sidebar of teaser articles shares it`() {
        val teasers = (1..40).joinToString("") { index ->
            "<article><a href=\"/news/$index\"><img src=\"https://example.com/$index.jpg\">" +
                "<div>Headline number $index about another story on the site, with more words in it to read</div></a>" +
                "<p>A short teaser summary of that other story, written to pull the reader onward.</p>" +
                "<div>Section</div></article>"
        }
        val document = Ksoup.parse(
            """
            <main>
            <div class="banner"><div style="height: 600px"></div></div>
            <div class="row">
            <div class="col-8" id="column"><figure><img src="https://example.com/lead.jpg"></figure>
            <article class="article-content">${"<p>$STORY</p>".repeat(7)}</article></div>
            <div class="col-4">$teasers</div>
            </div>
            </main>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("column", detected.element.id())
        assertTrue("Headline number" !in detected.element.text())
    }

    @Test
    fun `main keeps an article whose own related cards are nested teaser articles`() {
        val cards = (1..3).joinToString("") { "<article><a href=\"/news/$it\">Related story $it</a></article>" }
        val document = Ksoup.parse(
            """
            <main><h1>Story</h1><div class="lead"><p>$STORY</p><p>$STORY</p></div>
            <div class="col"><article id="story"><p>$STORY</p><aside>$cards</aside><p>$STORY</p></article></div></main>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("main", detected.selectedSelector)
    }

    private fun mainBesideLongPaywall(
        article: String,
        siblings: String = "<div class=\"gift-modal\"><div>This article has been gifted to you. Log in to read it.</div></div>",
    ): String =
        """
        <main id="main">$siblings
        $article</main>
        <section class="capping"><p>$PAYWALL</p></section>
        """.trimIndent()

    @Test
    fun `nearly empty main landmark yields no content instead of the body`() {
        val chrome = (1..40).joinToString("") { "<li><a href=\"/s$it\">Section link $it</a></li>" }
        val document = Ksoup.parse(
            """
            <header><nav><ul>$chrome</ul></nav></header>
            <main><div class="player">Video: Short caption</div></main>
            <footer><p>${"Footer legal text with many words. ".repeat(20)}</p></footer>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("main:empty", detected.selectedSelector)
        assertEquals("", detected.element.text())
    }

    @Test
    fun `main landmark holding only a search form does not hide the article`() {
        val story = "The article text lives outside the mislabeled search landmark. ".repeat(12)
        val document = Ksoup.parse(
            """
            <div id="nav" role="main"><form action="/search"><input type="text" name="q"></form></div>
            <div id="review-body"><p>$story</p></div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("body", detected.selectedSelector)
        assertTrue(detected.element.text().contains("mislabeled search landmark"))
    }

    @Test
    fun `main landmark holding only the site navigation does not hide the article`() {
        val menu = (1..12).joinToString("") { "<li><a href=\"/s$it\">Section $it</a></li>" }
        val story = "The article text lives outside the mislabeled header landmark. ".repeat(12)
        val document = Ksoup.parse(
            """
            <main class="main-header"><span>Trending</span><nav><ul>$menu</ul></nav></main>
            <div class="blog-details"><h1>Story title</h1><p>$story</p></div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("body", detected.selectedSelector)
        assertTrue(detected.element.text().contains("mislabeled header landmark"))
    }

    @Test
    fun `nearly empty main landmark with a player and its own navigation still yields no content`() {
        val chrome = (1..40).joinToString("") { "<li><a href=\"/s$it\">Section link $it</a></li>" }
        val document = Ksoup.parse(
            """
            <header><nav><ul>$chrome</ul></nav></header>
            <main>
              <nav><a href="/videos">Videos</a></nav>
              <video src="/clip.mp4"></video>
              <p>Short caption for the clip shown above</p>
            </main>
            <footer><p>${"Footer legal text with many words. ".repeat(20)}</p></footer>
            """.trimIndent(),
        )

        assertEquals("main:empty", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `nearly empty main landmark with a player and a search form still yields no content`() {
        val document = Ksoup.parse(
            """
            <main><form><input type="search"></form><video src="/clip.mp4"></video><p>Short caption</p></main>
            <footer><p>${"Footer legal text with many words. ".repeat(20)}</p></footer>
            """.trimIndent(),
        )

        assertEquals("main:empty", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `a comment landmark beside a video-only main still counts as landmark text`() {
        val comment = "A reader reply about the clip and the story shown below it. ".repeat(5)
        val story = "The story under the clip carries the reporting readers want. ".repeat(12)
        val document = Ksoup.parse(
            """
            <main><video src="/clip.mp4"></video><p>Short caption</p></main>
            <div class="story"><p>$story</p></div>
            <div itemscope itemtype="https://schema.org/UserComments" role="main"><p>$comment</p></div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertTrue(detected.selectedSelector != "main:empty")
        assertTrue("reporting readers want" in detected.element.text())
    }

    @Test
    fun `body fallback without a main landmark still returns the body`() {
        val document = Ksoup.parse(
            """
            <div><p>${"A plain page whose text lives directly in the body. ".repeat(4)}</p></div>
            <div><p>${"It has no landmarks but is still the whole article. ".repeat(4)}</p></div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertEquals("body", detected.selectedSelector)
        assertTrue(detected.element.text().contains("plain page"))
    }

    @Test
    fun `body fallback keeps multiple titled posts in a blog listing`() {
        val detected = MainContentDetector.detect(Ksoup.parse(titledPost("first") + titledPost("second")))

        assertEquals("body", detected.selectedSelector)
        assertTrue(detected.element.text().contains("first"))
        assertTrue(detected.element.text().contains("second"))
    }

    @Test
    fun `body fallback keeps surrounding content when post has no title signal`() {
        val document = Ksoup.parse(titledPost("story").replace("post-title", "section-title"))

        assertEquals("body", MainContentDetector.detect(document).selectedSelector)
    }

    @Test
    fun `short titled post does not replace the body fallback`() {
        val document = Ksoup.parse("<div class='post'><h1 class='post-title'>Small card</h1><p>Teaser.</p></div>")

        assertEquals("body", MainContentDetector.detect(document).selectedSelector)
    }

    private fun titledPost(id: String): String =
        """
        <div class="post" id="$id">
          <h1 class="post-title">Blog story $id</h1><span class="post-date">15 Jan 2026</span>
          <p>This article contains the main story with enough natural language and detail to identify the reading surface. It describes how the author built a useful developer tool, listened to feedback from colleagues, and improved the experience over several years. The sidebar contains a site description, navigation links, and copyright text that readers should not need to see before the story.</p>
          <p>The second paragraph adds more context about the development process and its lessons. The post is substantial enough to distinguish it from a short teaser or recommendation card, while the title and date provide additional evidence of a conventional blog article layout.</p>
        </div>
        """.trimIndent()

    @Test
    fun `extractor content selector wins`() {
        val document = Ksoup.parse(
            """
            <main><article id="article"><p>Article text should lose.</p></article></main>
            <section id="manual"><p>Manual selection should win.</p></section>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(
            document = document,
            extractorContentSelector = "#manual",
        )

        assertEquals("manual", detected.element.id())
        assertEquals("#manual", detected.selectedSelector)
        assertEquals("#manual", detected.debug.extractorContentSelector)
    }

    @Test
    fun `article beats body`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <nav>Navigation</nav>
                  <article><p>This is a readable article with enough words to beat the page body.</p></article>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("article", detected.element.tagName())
        assertEquals("article", detected.selectedSelector)
    }

    @Test
    fun `focused article beats body containing recommendations`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <article id="story">
                    <p>This readable article paragraph contains the actual story with enough natural language, punctuation, and context to be selected as the focused reading surface. It should not lose just because the page body also contains recommendation cards after the story.</p>
                    <p>The second paragraph keeps the article substantial and realistic. Readers expect this core article prose to remain while unrelated cards, teasers, and listing material below the story stay outside the selected content.</p>
                  </article>
                  <section id="recommended">
                    <h2>Recommended</h2>
                    <article><h3>First unrelated card</h3><p>A long teaser paragraph adds enough text to make the full body score higher than the article alone.</p></article>
                    <article><h3>Second unrelated card</h3><p>Another teaser paragraph contributes non-article words that should not make the body selection win.</p></article>
                    <article><h3>Third unrelated card</h3><p>More unrelated summary text simulates bottom-of-page recommendations from a news site.</p></article>
                    <article><h3>Fourth unrelated card</h3><p>Extra listing text gives the page body plenty of words while remaining outside the story.</p></article>
                  </section>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals("article", detected.selectedSelector)
    }

    @Test
    fun `semantic main beats body with navigation and latest-news lists`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <header>
                    <table><tr><td><a href="/">HOME</a> <a href="/network">NETWORK</a></td><td><a href="/redazione">REDAZIONE</a></td></tr></table>
                    <p>Lunedì 15 giugno 2026 Lunedì 15 giugno 2026</p>
                    <table><tr><td>LEGABASKET SERIE A</td></tr></table>
                  </header>
                  <div role="main" id="story">
                    <div class="mbottom"><span class="tcc-badge">Mercato</span></div>
                    <p>The actual story starts here with enough natural language, punctuation, and context to be selected as the reading surface. It should not lose just because the page body also contains a large latest-news module after the story.</p>
                    <p>The second paragraph keeps the story substantial and realistic. Readers expect this core article prose to remain while navigation, repeated dates, category tables, and unrelated news links stay outside the selected content.</p>
                  </div>
                  <section id="latest-news">
                    <h2>Altre notizie</h2>
                    <ul>
                      <li>15.06.2026 11:45 <a href="/one">First unrelated story has a long headline that increases the body score</a></li>
                      <li>15.06.2026 11:25 <a href="/two">Second unrelated story has another long headline that increases the body score</a></li>
                      <li>15.06.2026 10:50 <a href="/three">Third unrelated story has another long headline that increases the body score</a></li>
                      <li>15.06.2026 10:20 <a href="/four">Fourth unrelated story has another long headline that increases the body score</a></li>
                      <li>15.06.2026 09:55 <a href="/five">Fifth unrelated story has another long headline that increases the body score</a></li>
                    </ul>
                  </section>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals("""[role="main"]""", detected.selectedSelector)
    }

    @Test
    fun `article text wrapper beats non semantic hero container`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <div id="main-content">
                    <div class="hero-image"><img src="/hero.jpg"><div>NEWS</div></div>
                    <div class="title-text"><a href="/article">Article title chrome</a></div>
                    <div class="date-text">Posted by Jane Reporter on April 20, 2026</div>
                    <div class="article-text" id="story">
                      <p>Industry pioneer John Smith passed away on April 15, 2026, after a long career with several major publishers and a reputation for careful editorial work.</p>
                      <p>His career began after he served ten years in the Air Force in the mid-sixties, and he later helped create several products for the domestic market.</p>
                      <p>In 1986, he was elected to the Hall of Fame, and later received a Lifetime Achievement Award for his contributions to the field.</p>
                    </div>
                    <div class="about-author"><p>Jane Reporter biography should not be selected.</p></div>
                    <div class="panel"><p>Related article card text should not be selected.</p></div>
                  </div>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals(".article-text", detected.selectedSelector)
    }

    @Test
    fun `focused content descendant beats broad main with legal footer prose`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main>
                  <div class="page-wrapper">
                    <div class="js-article-content" id="story">
                      <h2>Section One</h2>
                      <p>This is the first section of the article. It introduces the main topic and sets the stage for further discussion with enough realistic prose to be recognized.</p>
                      <h2>Section Two</h2>
                      <p>This is the second section. It builds on the ideas introduced earlier and keeps the focused article body substantial.</p>
                      <h2>Section Three</h2>
                      <p>The final section wraps up the discussion with concluding thoughts and enough context to stand as the intended reading surface.</p>
                    </div>
                  </div>
                  <div class="legal-disclaimer">
                    <p>Views expressed in posts are those of the individual personnel quoted therein and are not the views of Example Capital Management. The posts are not directed to any investors or potential investors, and do not constitute an offer to sell or a solicitation of an offer to buy any securities.</p>
                    <p>The contents should not be construed as or relied upon in any manner as investment, legal, tax, or other advice. Additional paragraphs make the broad main score higher without belonging to the article.</p>
                  </div>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals(".js-article-content", detected.selectedSelector)
    }

    @Test
    fun `updates scroll content beats page chrome`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <div class="announcement-banner"><a href="/press">Announcement link</a></div>
                  <a class="center-logo" href="/"><img src="/logo.svg" alt="Example"></a>
                  <div class="updates-overlay" aria-hidden="true">
                    <div class="updates-scroll-content" id="letter">
                      <p>From: Example &lt;hello@example.com&gt;</p>
                      <p>To: You</p>
                      <p>Subject: Sample Post</p>
                      <p>This readable update contains enough natural language, punctuation, and context to be selected as the focused reading surface.</p>
                      <p>The second paragraph keeps the letter substantial while page banners, logos, and dismiss controls stay outside the selected content.</p>
                    </div>
                  </div>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("letter", detected.element.id())
        assertEquals(".updates-scroll-content", detected.selectedSelector)
    }

    @Test
    fun `short semantic main beats noisy body with teaser modules`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <header>
                    <table><tr><td><a href="/">HOME</a> <a href="/network">NETWORK</a></td><td><a href="/redazione">REDAZIONE</a></td></tr></table>
                    <p>Lunedì 15 giugno 2026 Lunedì 15 giugno 2026</p>
                    <table><tr><td>EUROLEAGUE</td></tr></table>
                  </header>
                  <div role="main" id="story">
                    <img src="/story.jpg" alt="Story image">
                    <p>The short article starts here with enough natural language, punctuation, and context to be selected as the reading surface. It should not lose just because the page body also contains many teaser modules after the story, especially when the focused semantic main is the only plausible article container on the page. The paragraph includes several extra descriptive words so it clears the minimum word guard for trusted semantic article containers.</p>
                    <p>A compact second paragraph keeps the story readable while still representing a short news item with one more sentence of useful context.</p>
                  </div>
                  <section id="latest-news">
                    <h2>Altre notizie</h2>
                    <p>First unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                    <p>Second unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                    <p>Third unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                    <p>Fourth unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                    <p>Fifth unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                    <p>Sixth unrelated teaser has enough readable text to inflate the body score without belonging to the article.</p>
                  </section>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals("""[role="main"]""", detected.selectedSelector)
    }

    @Test
    fun `single post body beats noisy page archive`() {
        val archiveEntries = buildString {
            repeat(200) { index ->
                append("<li><a href=\"/archive/$index\">Archived story $index with a descriptive headline</a></li>")
            }
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <header><a href="/">Publisher home</a></header>
                  <div class="post-body entry-content" id="story">
                    <p>The actual article starts here with enough natural language, punctuation, and context to be selected as the focused reading surface even when a publisher includes its complete archive on every article page.</p>
                    <p>A second paragraph keeps the article substantial while unrelated navigation links remain outside the selected reader content.</p>
                    <p>The conclusion adds useful context and ensures this compact news story still clears the trusted content guard.</p>
                  </div>
                  <aside class="archive"><h2>Archive</h2><ul>$archiveEntries</ul></aside>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals(".post-body", detected.selectedSelector)
    }

    @Test
    fun `multiple post bodies do not refine noisy listing body`() {
        val posts = buildString {
            repeat(2) { index ->
                append(
                    "<div class=\"post-body\"><p>Complete post $index in a multi-post listing " +
                        "contains enough readable words and context to look like a real article summary while all posts " +
                        "remain part of the intended listing page.</p></div>",
                )
            }
        }
        val archiveEntries = buildString {
            repeat(200) { index ->
                append("<li><a href=\"/archive/$index\">Archived story $index with a descriptive headline</a></li>")
            }
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <main id="listing">
                    $posts
                  </main>
                  <aside class="archive"><h2>Archive</h2><ul>$archiveEntries</ul></aside>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("body", detected.element.tagName())
        assertEquals("body", detected.selectedSelector)
    }

    @Test
    fun `child article can beat parent main`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <header>Header</header>
                  <article id="story"><p>This child article has meaningful readable content and should be preferred.</p></article>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
    }

    @Test
    fun `single focused article beats parent main with footer modules`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <article id="story">
                    <p>This focused article contains the actual story with enough natural language, punctuation, and context to be selected as the reading surface. It should not lose just because the page main also contains footer modules after the story.</p>
                    <p>The second paragraph keeps the article substantial and realistic. Readers expect this core article prose to remain while popular stories, comment widgets, and other footer material below the story stay outside the selected content.</p>
                  </article>
                  <div data-track="popular-stories">
                    <h2>Popular Stories</h2>
                    <article><h3>First unrelated popular card</h3><p>A long teaser paragraph adds enough unrelated text to make the full main score higher than the article alone.</p></article>
                    <article><h3>Second unrelated popular card</h3><p>Another teaser paragraph contributes non-article words that should not make the broad main selection win.</p></article>
                    <article><h3>Third unrelated popular card</h3><p>More unrelated summary text simulates bottom-of-page recommendations from a news site.</p></article>
                  </div>
                  <div id="comments">
                    <h2>Top Rated Comments</h2>
                    <p>Comment excerpts and voting controls add readable-looking text that should not be part of the article body.</p>
                  </div>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals("article", detected.selectedSelector)
    }

    @Test
    fun `multiple article cards keep parent listing container`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="listing">
                  <article><h2>First card</h2><p>Short summary for the first item.</p></article>
                  <article><h2>Second card</h2><p>Short summary for the second item.</p></article>
                  <article><h2>Third card</h2><p>Short summary for the third item.</p></article>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("listing", detected.element.id())
    }

    @Test
    fun `comment articles beside a post do not turn its container into a listing`() {
        val story = "The post body is a long essay with enough natural language to be the reading surface. ".repeat(8)
        val reply = "A reader reply to the essay. ".repeat(6)
        val comments = (1..3).joinToString("") { index ->
            """
            <article class="comment even thread-even depth-1" id="comment-$index">
              <div class="comment"><p class="commentcredit">Reader $index</p><p>$reply</p></div>
            </article>
            """.trimIndent()
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <div id="content">
                  <p id="breadcrumbs"><a href="/">Home</a><a href="/blog/">Blog</a></p>
                  <article id="story" class="post type-post hentry"><h2 class="entry">Essay title</h2><p>$story</p></article>
                  <h3 id="comments">3 Comments</h3>
                  $comments
                  <div id="respond"><h2>Leave a comment</h2><form><textarea></textarea></form></div>
                </div>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
    }

    @Test
    fun `listing with article and role article entries beside a reply keeps both entries`() {
        val entry = "A listing entry with enough natural prose to be a substantial candidate. ".repeat(7)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="listing">
                  <article id="first"><h2>First</h2><p>$entry $entry $entry</p></article>
                  <div role="article" id="second"><h2>Second</h2><p>A short second entry.</p></div>
                  <article class="comment" id="comment-1"><p>A reader reply.</p></article>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("listing", detected.element.id())
    }

    @Test
    fun `author update between a post and its replies is kept`() {
        val post = "The post body is a long essay with enough natural language to be the reading surface. ".repeat(8)
        val update = "Update from the author: a correction added after publication, in plain prose. ".repeat(3)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <article id="story" class="post"><p>$post</p></article>
                  <section class="update"><p>$update</p></section>
                  <article class="comment" id="comment-1"><p>A reader reply.</p></article>
                </main>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.text().contains("Update from the author"), detected.selectedSelector)
    }

    @Test
    fun `long reader reply does not replace a short post`() {
        val post = "A short post with a few sentences of its own. ".repeat(4)
        val reply = "A long reader reply that rambles on about the post at great length. ".repeat(20)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <div id="content">
                  <article id="story" class="post"><h2>Short post</h2><p>$post</p></article>
                  <article id="comment-1" class="comment"><p>$reply</p></article>
                </div>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.id() != "comment-1", "Selected the reader reply: ${detected.selectedSelector}")
        assertTrue(detected.element.text().contains("A short post with a few sentences"))
    }

    @Test
    fun `long reader reply that also matches a content selector does not replace a short post`() {
        val post = "A short post with a few sentences of its own. ".repeat(4)
        val reply = "A long reader reply that rambles on about the post at great length. ".repeat(20)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <div id="content">
                  <article id="story" class="post"><h2>Short post</h2><p>$post</p></article>
                  <article id="comment-1" class="comment entry-content"><p>$reply</p></article>
                </div>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.id() != "comment-1", "Selected the reader reply: ${detected.selectedSelector}")
        assertTrue(detected.element.text().contains("A short post with a few sentences"))
    }

    @Test
    fun `lone comment-marked article is kept when a teaser article sits elsewhere`() {
        val story = "An opinion column the publisher files under its comment section with plenty of prose. ".repeat(8)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <section><article id="story" class="comment"><h1>Column</h1><p>$story</p></article></section>
                  <aside><article><a href="/other">Another short teaser here</a></article></aside>
                </main>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.text().contains("An opinion column the publisher files"))
    }

    @Test
    fun `opinion column marked as comment is not mistaken for a reply beside a teaser`() {
        val story = "An opinion column the publisher files under its comment section with plenty of prose. ".repeat(8)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <article id="story" class="comment"><h1>Column</h1><p>$story</p></article>
                  <div role="article"><a href="/other">Another short teaser here</a></div>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
    }

    @Test
    fun `lead figure and introduction before a post with replies are kept`() {
        val sidebar = "Archive link and sidebar promotion text for the site. ".repeat(40)
        val intro = "An introduction the author placed above the post body, written as real prose. ".repeat(2)
        val post = "The post body is a long essay with enough natural language to be the reading surface. ".repeat(8)
        val replies = (1..3).joinToString("") { index ->
            "<article class=\"comment\" id=\"comment-$index\"><p>${"A reader reply. ".repeat(10)}</p></article>"
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <div class="sidebar"><p>$sidebar</p></div>
                <main id="container">
                  <figure><img src="/lead.jpg"><figcaption>Lead image</figcaption></figure>
                  <p>$intro</p>
                  <article id="story" class="post"><p>$post</p></article>
                  $replies
                </main>
                <div class="sidebar"><p>$sidebar</p></div>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.select("img").isNotEmpty(), "Dropped the lead: ${detected.selectedSelector}")
        assertTrue(detected.element.text().contains("An introduction the author placed"))
    }

    @Test
    fun `introduction split over short paragraphs before a post with replies is kept`() {
        val sidebar = "Archive link and sidebar promotion text for the site. ".repeat(40)
        val post = "The post body is a long essay with enough natural language to be the reading surface. ".repeat(8)
        val replies = (1..3).joinToString("") { index ->
            "<article class=\"comment\" id=\"comment-$index\"><p>${"A reader reply. ".repeat(10)}</p></article>"
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <div class="sidebar"><p>$sidebar</p></div>
                <main id="container">
                  <p>The first short paragraph of an introduction above the post sets the scene.</p>
                  <p>The second short paragraph of that introduction carries on with the context.</p>
                  <article id="story" class="post"><p>$post</p></article>
                  $replies
                </main>
                <div class="sidebar"><p>$sidebar</p></div>
                """.trimIndent(),
            ),
        )

        assertTrue(detected.element.text().contains("The first short paragraph of an introduction"))
    }

    @Test
    fun `lone article marked as comment still beats its broad container`() {
        val story = "An opinion column the publisher files under its comment section with plenty of prose. ".repeat(8)
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <nav><a href="/">Home</a><a href="/opinion">Opinion</a></nav>
                  <article id="story" class="comment"><h1>Column</h1><p>$story</p></article>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
    }

    @Test
    fun `nested substantial article beats main with site chrome and teaser articles`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="container">
                  <header><a href="/">Publisher home</a><a href="#container">Skip to main content</a></header>
                  <div><h2>Command Palette</h2><p>Search for a command to run...</p></div>
                  <section><div><article id="story">
                    <h1>Article headline</h1><img src="/cover.jpg">
                    <p>This focused article contains the actual story with enough natural language, punctuation, and context to be selected as the reading surface. It should not lose just because the page main includes site navigation and command controls before several layout wrappers around the story.</p>
                    <p>The second paragraph keeps the story substantial while unrelated cards remain outside the selected content. The cover image and article header belong to this same article.</p>
                  </article></div></section>
                  <section><h2>More stories</h2>
                    <article><a href="/other">Other story</a><p>A short teaser for another post.</p></article>
                    <article><a href="/another">Another story</a><p>Another short teaser.</p></article>
                  </section>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("story", detected.element.id())
        assertEquals("article", detected.selectedSelector)
        assertTrue(detected.element.select("img").isNotEmpty())
    }

    @Test
    fun `multiple substantial nested articles keep parent listing container`() {
        val cards = (1..2).joinToString("") { index ->
            """
            <section><article>
              <h2>Story $index</h2>
              <p>This article preview contains enough meaningful words and detail to be a substantial reading candidate on its own. On a listing page, however, both previews are part of the requested content and neither should be discarded just because the articles sit inside separate layout wrappers.</p>
              <p>More context makes this preview long enough to pass the minimum article word guard.</p>
            </article></section>
            """.trimIndent()
        }
        val detected = MainContentDetector.detect(
            Ksoup.parse("<main id='listing'><header><nav><a href='/'>Home</a></nav></header>$cards</main>"),
        )

        assertEquals("listing", detected.element.id())
    }

    @Test
    fun `main without site navigation retains introduction outside nested article`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <main id="reading-surface">
                  <h1>Introduction and selected reading</h1>
                  <p>This introduction supplies context for the selected reading below and belongs to the reading surface. It explains the history behind the passage, why the editor chose it, and what readers should look for in the discussion. The surrounding page is an editorial introduction followed by a selected reading, so its opening paragraph belongs with the passage rather than being treated as site navigation.</p>
                  <section><article>
                    <p>The nested article contains a substantial selected reading with enough words and detail to qualify for article refinement. Without a site navigation header, however, the surrounding main can include editorial content that should remain part of the requested page.</p>
                    <p>This additional paragraph provides more information and ensures the selected reading passes the minimum word count while retaining the introduction supplied by the page's author.</p>
                  </article></section>
                </main>
                """.trimIndent(),
            ),
        )

        assertEquals("reading-surface", detected.element.id())
    }

    @Test
    fun `body fallback works when no entry point has content`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """<body><section><p>Loose readable body text without semantic wrappers.</p></section></body>""",
            ),
        )

        assertEquals("body", detected.element.tagName())
        assertEquals("body", detected.selectedSelector)
    }

    @Test
    fun `debug report includes selected selector and candidates`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse("""<main><article><p>Readable article for diagnostics.</p></article></main>"""),
        )

        assertEquals("article", detected.debug.selectedSelector)
        assertTrue(detected.debug.candidates.any { it.selector == "article" })
        assertTrue(detected.debug.candidates.all { it.score >= 0.0 })
    }

    @Test
    fun `table based layout selects main cell`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <table width="900" align="center">
                    <tr>
                      <td width="20%">Navigation</td>
                      <td id="main-cell" width="60%">
                        <p>This old layout cell contains the main article text with enough readable words to be selected.</p>
                        <p>Another paragraph makes the center cell clearly more useful than the sidebars.</p>
                      </td>
                      <td width="20%">Related</td>
                    </tr>
                  </table>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("main-cell", detected.element.id())
        assertEquals("table-layout td", detected.selectedSelector)
    }

    @Test
    fun `table layout with spacer and content cells selects main cell without table width`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <table>
                    <tr>
                      <td><img src="/nav.gif" alt=""></td>
                      <td><img src="/spacer.gif" alt=""></td>
                      <td id="main-cell">
                        <p>This old layout cell contains the main article text with enough readable words to be selected.</p>
                        <p>Another paragraph makes the content cell clearly more useful than image navigation and spacer cells.</p>
                      </td>
                    </tr>
                  </table>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("main-cell", detected.element.id())
        assertEquals("table-layout td", detected.selectedSelector)
    }

    @Test
    fun `peripheral table does not steal content`() {
        val detected = MainContentDetector.detect(
            Ksoup.parse(
                """
                <body>
                  <table width="900" align="center"><tr><td>Tiny table</td></tr></table>
                  <section>
                    <p>Loose body content has enough words to remain selected when the only table is peripheral.</p>
                    <p>The table should not steal the page just because it has a layout-looking width.</p>
                  </section>
                </body>
                """.trimIndent(),
            ),
        )

        assertEquals("body", detected.element.tagName())
    }

    @Test
    fun `schema text can refine body selection`() {
        val detected = MainContentDetector.detect(
            document = Ksoup.parse(
                """
                <body>
                  <header>Site chrome</header>
                  <section id="schema-match">
                    <p>Schema text points to this exact article body and should refine the broad body fallback.</p>
                  </section>
                </body>
                """.trimIndent(),
            ),
            schemaText = "Schema text points to this exact article body",
        )

        assertEquals("schema-match", detected.element.id())
        assertEquals("schema-text", detected.selectedSelector)
    }

    @Test
    fun `schema text can refine broad selection when headings split article body text`() {
        val detected = MainContentDetector.detect(
            document = Ksoup.parse(
                """
                <body>
                  <section id="hero"><img src="/hero.jpg"></section>
                  <section id="layout-wrapper">
                    <h1>Post About Systems</h1>
                    <p>January 15, 2024</p>
                    <div id="article-block">
                      <p>Systems come in many forms. Some are rigid, with fixed boundaries and strict coupling between components. Others are elastic, stretching under pressure but returning to their original shape.</p>
                      <p>The key insight is that constraints are not inherently limiting. Without constraints there is no structure, and without structure there is no evolution.</p>
                      <h3>Rigid</h3>
                      <p>Rigid systems appear stable but can fail catastrophically.</p>
                      <h3>Elastic</h3>
                      <p>Elastic systems absorb stress but have limits.</p>
                      <p>The most resilient systems combine multiple constraint types, adapting their structure to changing conditions.</p>
                    </div>
                  </section>
                  <section id="sidebar">
                    <h3>Recent Posts</h3>
                    <p>Unrelated sidebar text should not keep the broad body selection.</p>
                  </section>
                </body>
                """.trimIndent(),
            ),
            schemaText = "Systems come in many forms. Some are rigid, with fixed boundaries and strict coupling between components. Others are elastic, stretching under pressure but returning to their original shape. The key insight is that constraints are not inherently limiting. Without constraints there is no structure, and without structure there is no evolution. This taxonomy helps us understand different system architectures and their resilience characteristics. Rigid systems appear stable but can fail catastrophically. Elastic systems absorb stress but have limits. The most resilient systems combine multiple constraint types, adapting their structure to changing conditions.",
        )

        assertEquals("article-block", detected.element.id())
        assertEquals("schema-text", detected.selectedSelector)
    }

    @Test
    fun `a comment section that claims the main landmark is never selected`() {
        val comment = "A reader reply arguing about the story at some length in the thread. ".repeat(8)
        val document = Ksoup.parse(
            """
            <div class="sidebar"><p>${"Latest headlines from the rest of the site. ".repeat(12)}</p></div>
            <div class="related"><p>${"Related coverage the editors picked for this story. ".repeat(12)}</p></div>
            <div class="newsletter"><p>${"Sign up for the daily briefing in your inbox. ".repeat(12)}</p></div>
            <article id="story"><p>$STORY</p></article>
            <div itemscope itemtype="https://schema.org/UserComments" role="main" aria-label="Comments">
              <article class="xf-comment" itemscope itemtype="https://schema.org/Comment"><p>$comment</p></article>
              <article class="xf-comment" itemscope itemtype="https://schema.org/Comment"><p>$comment</p></article>
              <article class="xf-comment" itemscope itemtype="https://schema.org/Comment"><p>$comment</p></article>
            </div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document, schemaText = STORY)

        assertTrue("reader reply" !in detected.element.text())
        assertTrue("reporting the reader came for" in detected.element.text())
    }

    @Test
    fun `a main landmark keeps the post when schema org replies sit inside it`() {
        val document = Ksoup.parse(
            """
            <div class="sidebar"><p>${"Latest headlines from the rest of the site. ".repeat(4)}</p></div>
            <main id="content">
              <p>$STORY</p>
              <div itemscope itemtype="https://schema.org/UserComments">
                <div itemscope itemtype="https://schema.org/Comment"><p>A short reader reply.</p></div>
              </div>
            </main>
            """.trimIndent(),
        )

        assertEquals("content", MainContentDetector.detect(document).element.id())
    }

    @Test
    fun `a long schema org reply is never chosen over the story beside it`() {
        val reply = "A reader reply arguing about the story at some length in the thread. ".repeat(20)
        val document = Ksoup.parse(
            """
            <main id="content">
              <p>$STORY</p>
              <article itemscope itemtype="https://schema.org/Comment"><p>$reply</p></article>
            </main>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document)

        assertTrue("reporting the reader came for" in detected.element.text())
    }

    @Test
    fun `a comment section is recognized among several microdata types`() {
        val comment = "A reader reply arguing about the story at some length in the thread. ".repeat(8)
        val document = Ksoup.parse(
            """
            <div class="sidebar"><p>${"Latest headlines from the rest of the site. ".repeat(12)}</p></div>
            <div class="related"><p>${"Related coverage the editors picked for this story. ".repeat(12)}</p></div>
            <div class="newsletter"><p>${"Sign up for the daily briefing in your inbox. ".repeat(12)}</p></div>
            <article id="story"><p>$STORY</p></article>
            <div itemscope itemtype="https://schema.org/UserComments https://schema.org/CreativeWork" role="main">
              <article><p>$comment</p></article>
              <article><p>$comment</p></article>
              <article><p>$comment</p></article>
            </div>
            """.trimIndent(),
        )

        val detected = MainContentDetector.detect(document, schemaText = STORY)

        assertTrue("reader reply" !in detected.element.text())
    }

    @Test
    fun `a short schema org reply does not make main drop the lead beside the story`() {
        val document = Ksoup.parse(
            """
            <main id="content">
              <p>A short lead introduces the story below.</p>
              <article id="story"><p>$STORY</p></article>
              <article itemscope itemtype="https://schema.org/Comment"><p>Great piece, thanks.</p></article>
            </main>
            """.trimIndent(),
        )

        assertTrue("A short lead" in MainContentDetector.detect(document).element.text())
    }

    @Test
    fun `a nested schema org reply does not make main narrow to the story and drop the lead`() {
        val reply = "A reader reply arguing about the story at some length in the thread. ".repeat(6)
        val document = Ksoup.parse(
            """
            <main id="content">
              <header><nav><a href="/">Home</a><a href="/news">News</a></nav></header>
              <p>A short lead introduces the story below.</p>
              <div><article id="story"><p>$STORY</p></article></div>
              <div><article itemscope itemtype="https://schema.org/Comment"><p>$reply</p></article></div>
            </main>
            """.trimIndent(),
        )

        assertTrue("A short lead" in MainContentDetector.detect(document).element.text())
    }

    private companion object {
        val STORY = "The story paragraph carries the reporting the reader came for. ".repeat(10)
        val PAYWALL = "Subscribe now to read every story without limits on all devices. ".repeat(60)
    }
}
