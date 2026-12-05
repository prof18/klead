package com.prof18.klead

import com.prof18.klead.fixtures.CommonTestResources
import com.prof18.klead.fixtures.FixtureLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleBlogProfileTest {
    @Test
    fun `collection cards survive when headlines have no sentence punctuation`() {
        val markdown = parseCollection { it.replace(HEADLINE_FULL_STOP, "$1\"") }

        assertEquals(CARD_COUNT, markdown.cardHeadings().size)
    }

    @Test
    fun `collection cards survive clutter words in their links and headlines`() {
        val markdown = parseCollection {
            it.replace(FIRST_CARD_URL, "https://blog.google/products/ads-commerce/advertising-safety/")
                .replace(LAST_CARD_HEADLINE, "Recommended security settings for your Google Account")
        }

        val headings = markdown.cardHeadings()
        assertEquals(CARD_COUNT, headings.size)
        assertTrue(headings.first().contains("advertising-safety"))
        assertTrue(headings.last().contains("Recommended security settings"))
    }

    @Test
    fun `collection cards survive a clutter word in the collection title`() {
        val markdown = parseCollection {
            it.replace(COLLECTION_TITLE, "Share these cybersecurity tips and tools")
        }

        assertEquals(CARD_COUNT, markdown.cardHeadings().size)
    }

    @Test
    fun `relative card links with a colon resolve and empty card images are skipped`() {
        val markdown = parseCollection {
            it.replace("cta-url=\"$FIRST_CARD_URL\"", "cta-url=\"/story?ref=topic:security\"")
                .replaceFirst(Regex("""image-src="[^"]*""""), "image-src=\"\"")
        }

        val headings = markdown.cardHeadings()
        assertEquals(CARD_COUNT, headings.size)
        assertTrue(headings.first().contains("(https://blog.google/story?ref=topic:security)"))
        assertTrue(markdown.lines().none { it.startsWith("![](https://blog.google/innovation-and-ai") })
    }

    @Test
    fun `footnotes inside the article become footnote definitions`() {
        val markdown = parse("blog-google-scam-ads") { input ->
            val start = input.indexOf("<uni-footnotes")
            val end = input.indexOf("</uni-footnotes>") + "</uni-footnotes>".length
            val footnotes = input.substring(start, end)
            input.removeRange(start, end).replace("</article>", "$footnotes</article>")
        }

        assertTrue(markdown.contains("[^1]: Google Internal Data, Global, January - December 2025."))
    }

    private fun parseCollection(edit: (String) -> String): String = parse("blog-google-cybersecurity-tips", edit)

    private fun parse(name: String, edit: (String) -> String): String {
        val input = edit(CommonTestResources.read("fixtures/regressions/input-html/$name.html"))
        return parseHtmlForTest(input, FixtureLoader.extractUrl(name, input), testOptions())
            .content.requireMarkdown()
    }

    private fun String.cardHeadings(): List<String> = lines().filter { it.startsWith("## [") }

    private companion object {
        val HEADLINE_FULL_STOP = Regex("""(headline="[^"]*?)\."""")
        const val FIRST_CARD_URL =
            "https://blog.google/innovation-and-ai/technology/safety-security/google-security-checkup/"
        const val LAST_CARD_HEADLINE = "Expanding our defenses against financial scam ads"
        const val COLLECTION_TITLE = "Cybersecurity tips and tools to keep you safe online"
        const val CARD_COUNT = 9
    }
}
