package com.prof18.klead

import com.prof18.klead.extractors.Extractor
import com.prof18.klead.extractors.ExtractorContext
import com.prof18.klead.extractors.ExtractorMetadata
import com.prof18.klead.extractors.ExtractorResult
import com.prof18.klead.fixtures.CommonTestResources
import com.prof18.klead.fixtures.FixtureLoader
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SiteProfileMetadataTest {
    @Test
    fun `generic extraction is not reported as a site profile`() {
        val result = parseHtmlForTest(ARTICLE_HTML, "https://unknown-site.example/story", testOptions())

        assertFalse(result.metadata.fromSiteProfile)
    }

    @Test
    fun `extractor content selector is reported as a site profile`() {
        assertTrue(parseWith(SelectorExtractor, storyHtml(LONG_STORY)).metadata.fromSiteProfile)
    }

    @Test
    fun `thin content selector match falls back to generic detection`() {
        assertFalse(parseWith(SelectorExtractor, storyHtml("Short post body.")).metadata.fromSiteProfile)
    }

    @Test
    fun `extractor supplied content is reported as a site profile`() {
        val replacingExtractor = object : Extractor {
            override val id = "replacement"
            override val domains = setOf("example.com")
            override fun extract(context: ExtractorContext) =
                ExtractorResult(contentHtml = "<article><p>Short post.</p></article>")
        }

        assertTrue(parseWith(replacingExtractor).metadata.fromSiteProfile)
    }

    @Test
    fun `extractor that only supplies metadata leaves content to generic detection`() {
        val metadataExtractor = object : Extractor {
            override val id = "metadata"
            override val domains = setOf("example.com")
            override fun extract(context: ExtractorContext) =
                ExtractorResult(metadata = ExtractorMetadata(title = "Title"))
        }

        assertFalse(parseWith(metadataExtractor).metadata.fromSiteProfile)
    }

    @Test
    fun `short reddit posts github tag pages and rockstar video pages are reported as site profiles`() {
        for (name in listOf("reddit-short-text-post", "github-tag-page", "rockstargames-gta6-launch-trailer")) {
            val input = CommonTestResources.read("fixtures/regressions/input-html/$name.html")
            val result = parseHtmlForTest(input, FixtureLoader.extractUrl(name, input), testOptions())

            assertTrue(result.metadata.fromSiteProfile, name)
        }
    }

    @Test
    fun `generic content that contains the full schema articleBody is reported as complete`() {
        val result = parseGeneric(schemaHtml(SHORT_BODY, SHORT_BODY))

        assertTrue(result.metadata.fromSiteProfile)
    }

    @Test
    fun `generic content missing part of the schema articleBody is not reported as complete`() {
        val result = parseGeneric(schemaHtml("$SHORT_BODY The rest of the story is behind a script.", SHORT_BODY))

        assertFalse(result.metadata.fromSiteProfile)
    }

    @Test
    fun `a schema articleBody too short to identify the story is not trusted`() {
        val result = parseGeneric(schemaHtml("Short.", "Short."))

        assertFalse(result.metadata.fromSiteProfile)
    }

    @Test
    fun `ynet news flash matching its schema articleBody is reported as complete`() {
        val name = "ynet--news-flash-b1o300baymg"
        val input = CommonTestResources.read("fixtures/regressions/input-html/$name.html")
        val result = parseHtmlForTest(input, FixtureLoader.extractUrl(name, input), testOptions())

        assertTrue(result.metadata.fromSiteProfile)
    }

    private fun parseWith(extractor: Extractor, html: String = ARTICLE_HTML): KleadResult = parseHtmlForTest(
        html = html,
        url = "https://example.com/story",
        options = testOptions(customExtractors = listOf(extractor)),
    )

    private fun storyHtml(story: String) = "<html><body><nav>Menu</nav>" +
        "<div id='story'><p>$story</p></div>" +
        "<article><p>Generic article text that the scorer could also pick.</p></article></body></html>"

    private fun parseGeneric(html: String): KleadResult =
        parseHtmlForTest(html, "https://unknown-site.example/flash", testOptions())

    private fun schemaHtml(schemaBody: String, pageBody: String) = "<html><head>" +
        "<script type='application/ld+json'>{\"@type\":\"NewsArticle\",\"articleBody\":\"$schemaBody\"}</script>" +
        "</head><body><nav>Menu</nav><article><p>$pageBody</p></article></body></html>"

    private object SelectorExtractor : Extractor {
        override val id = "selector"
        override val domains = setOf("example.com")
        override val contentSelectors = listOf("#story")
    }

    private companion object {
        const val ARTICLE_HTML = "<html><body><article><p>Short post body.</p></article></body></html>"
        const val SHORT_BODY = "The light rail red line is running on its full route again after an earlier accident."
        val LONG_STORY = List(90) { "word$it" }.joinToString(" ")
    }
}
