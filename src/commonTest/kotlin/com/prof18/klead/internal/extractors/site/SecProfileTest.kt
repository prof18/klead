package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertContains

class SecProfileTest {
    @Test
    fun `company results keep the filings table whose rows have their own viewer button`() {
        val rows = (1..6).joinToString("") { index ->
            """<tr><td>8-K</td><td><a href="/Archives/edgar/data/1006028/$index-index.htm" id="documentsbutton">Documents</a>
                <a href="/cgi-bin/viewer?accession_number=$index" id="interactiveDataBtn">Interactive Data</a></td>
                <td>Current report, item 2.02 and item 9.01, filing number $index</td><td>2026-12-0$index</td></tr>"""
        }
        val html = """<html><head><title>EDGAR Search Results</title></head><body><div id="contentDiv">
            <div class="companyInfo"><span class="companyName">PURE BIOSCIENCE, INC.</span></div>
            <div id="seriesDiv"><table class="tableFile2" summary="Results">
            <tr><th>Filings</th><th>Format</th><th>Description</th><th>Filing Date</th></tr>$rows</table></div>
            </div></body></html>"""

        val markdown = parseHtmlForTest(html, "https://www.sec.gov/cgi-bin/browse-edgar?action=getcompany&CIK=1006028")
            .content.markdown.orEmpty()

        assertContains(markdown, "/Archives/edgar/data/1006028/6-index.htm")
    }

    @Test
    fun `exhibit keeps a section that shares the banner id`() {
        val paragraph = "The company reported results for the quarter and discussed its outlook with shareholders. "
        val html = """<html><head><title>Exhibit 99.1</title></head><body>
            <div id="header"><h2>Filing terms</h2><p>These terms apply to the release. ${paragraph.repeat(3)}</p></div>
            <p>${paragraph.repeat(8)}</p><p>${paragraph.repeat(8)}</p></body></html>"""

        val markdown = parseHtmlForTest(html, "https://www.sec.gov/Archives/edgar/data/1006028/ex99-1.htm")
            .content.markdown.orEmpty()

        assertContains(markdown, "These terms apply to the release.")
    }
}
