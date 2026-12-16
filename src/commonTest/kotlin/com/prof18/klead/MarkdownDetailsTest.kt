package com.prof18.klead

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownDetailsTest {
    @Test
    fun keepsDetailsAsTagsAroundTheMarkdownBody() = runTest {
        assertEquals(
            """
            <details>
            <summary>Reveal the spoiler</summary>

            Hidden **bold** text.

            - One
            - Two

            </details>
            """.trimIndent(),
            detailsMarkdown(
                "<details><summary>Reveal the spoiler</summary>" +
                    "<p>Hidden <b>bold</b> text.</p><ul><li>One</li><li>Two</li></ul></details>",
            ),
        )
    }

    @Test
    fun writesTheSummaryAsEscapedPlainText() = runTest {
        assertEquals(
            "<details open>\n<summary>Why List&lt;T&gt; &amp; *not* Set?</summary>\n\nBare answer.\n\n</details>",
            detailsMarkdown(
                "<details open><summary><h3>Why List&lt;T&gt; &amp; *not* <b>Set</b>?</h3></summary>Bare answer.</details>",
            ),
        )
    }

    @Test
    fun keepsNestedDetailsInsideAQuote() = runTest {
        assertEquals(
            """
            > <details>
            > <summary>Outer</summary>
            >
            > First.
            >
            > <details>
            > <summary>Inner</summary>
            >
            > Second.
            >
            > </details>
            >
            > </details>
            """.trimIndent(),
            detailsMarkdown(
                "<blockquote><details><summary>Outer</summary><p>First.</p>" +
                    "<details><summary>Inner</summary><p>Second.</p></details></details></blockquote>",
            ),
        )
    }

    @Test
    fun doesNotLoseAnImageInTheSummary() = runTest {
        assertEquals(
            "![Map](https://example.com/map.png)\n\nHidden text.",
            detailsMarkdown(
                "<details><summary><img src=\"/map.png\" alt=\"Map\" width=\"800\" height=\"600\"></summary>" +
                    "<p>Hidden text.</p></details>",
            ),
        )
    }

    @Test
    fun articleTextCannotCloseTheBlock() = runTest {
        assertEquals(
            "<details>\n<summary>Markup</summary>\n\nEnd with \\</details> here.\n\n</details>",
            detailsMarkdown(
                "<details><summary>Markup</summary><p>End with &lt;/details&gt; here.</p></details>",
            ),
        )
    }

    private suspend fun detailsMarkdown(details: String): String {
        val markdown = Klead.parseHtml(
            html = "<html><body><article><h1>Post</h1><p>$BEFORE</p>$details<p>$AFTER</p></article></body></html>",
            url = "https://example.com/post",
            options = KleadOptions(outputs = setOf(KleadOutput.MARKDOWN)),
        ).content.requireMarkdown()
        return markdown.substringAfter(BEFORE).substringBefore(AFTER).trim()
    }

    private companion object {
        const val BEFORE = "The opening paragraph holds enough ordinary prose, with commas and words, to be the article."
        const val AFTER = "The closing paragraph also holds enough ordinary prose, with commas and words, to be kept."
    }
}
