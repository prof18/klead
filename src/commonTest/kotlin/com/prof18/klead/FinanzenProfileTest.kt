package com.prof18.klead

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinanzenProfileTest {
    @Test
    fun `ordinary news keeps prose and editorial accordion while removing quote widget`() {
        val markdown = parseHtmlForTest(articleHtml(), "https://www.finanzen.net/nachricht/story")
            .content.requireMarkdown()

        assertTrue(markdown.contains("The article explains why markets changed"))
        assertTrue(markdown.contains("The final paragraph remains part of the story"))
        assertTrue(markdown.contains("Editorial background"))
        assertFalse(markdown.contains("Live quote widget"))
    }

    @Test
    fun `quote accordion cleanup is limited to finanzen domain`() {
        val markdown = parseHtmlForTest(articleHtml(), "https://example.com/story")
            .content.requireMarkdown()

        assertTrue(markdown.contains("Live quote widget"))
        assertTrue(markdown.contains("Editorial background"))
    }

    private fun articleHtml(): String = """
        <article class="news-container">
          <h1>Market report</h1>
          <p>The article explains why markets changed over the quarter, with enough context to distinguish
          its editorial prose from live market widgets. Investors compared several currencies and their
          performance over the same period, using a consistent source and dates for every comparison.</p>
          <div class="accordion"><div class="accordion__label">Werte in diesem Artikel</div>
            <p>Live quote widget</p></div>
          <div class="accordion"><div class="accordion__label">Background</div>
            <p>Editorial background</p></div>
          <div class="news-container__text"><p>The final paragraph remains part of the story and explains
          the conclusions drawn from the comparison, including the uncertainty surrounding future results.</p></div>
        </article>
        """.trimIndent()
}
