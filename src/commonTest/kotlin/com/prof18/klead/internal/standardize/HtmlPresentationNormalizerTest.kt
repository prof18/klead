package com.prof18.klead.internal.standardize

import com.fleeksoft.ksoup.Ksoup
import com.prof18.klead.KleadOutput
import com.prof18.klead.parseHtmlForTest
import com.prof18.klead.testOptions
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HtmlPresentationNormalizerTest {
    @Test
    fun `lists lose preformatted whitespace while nested code keeps it`() {
        val document = Ksoup.parse(
            """<ol start="2" style="white-space-collapse: preserve; padding-left: 24px"><li value="4" style="white-space: pre; list-style-type: decimal"><p>Step</p><pre style="white-space: pre-wrap"><code style="white-space: pre">a  b</code></pre></li></ol>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("white-space: normal; padding-left: 24px", document.selectFirst("ol")!!.attr("style"))
        assertEquals("white-space: normal; list-style-type: decimal", document.selectFirst("li")!!.attr("style"))
        assertEquals("2", document.selectFirst("ol")!!.attr("start"))
        assertEquals("4", document.selectFirst("li")!!.attr("value"))
        assertEquals("white-space: pre-wrap", document.selectFirst("pre")!!.attr("style"))
        assertEquals("white-space: pre", document.selectFirst("code")!!.attr("style"))
    }

    @Test
    fun `list container resets inherited preservation between preformatted items`() {
        val document = Ksoup.parse(
            """<span style="white-space-collapse: preserve"><ol style="padding-left: 24px"><li style="white-space: pre"><p>First</p></li>
                <li style="white-space: pre"><p>Second</p></li></ol></span>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("padding-left: 24px; white-space: normal", document.selectFirst("ol")!!.attr("style"))
        assertEquals(2, document.select("li").size)
    }

    @Test
    fun `removes publisher typography and colors throughout nested table HTML`() {
        val document = Ksoup.parse(
            """<body bgcolor="white" color="black" style="COLOR: white !important; margin: 0; background: #fff">
                <table bgcolor="#fff" style="background-color:#fff"><tr><td style="font-family: Arial; FONT-SIZE: 12px; line-height:1.5!important; color: #000; padding: 4px">Text</td></tr></table>
                <font color="red" face="Arial" size="4">Font text</font>
            </body>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertFalse(document.body().hasAttr("bgcolor"))
        assertFalse(document.body().hasAttr("color"))
        assertEquals("margin: 0", document.body().attr("style"))
        assertFalse(document.selectFirst("table")!!.hasAttr("bgcolor"))
        assertEquals("padding: 4px", document.selectFirst("td")!!.attr("style"))
        assertFalse(document.selectFirst("font")!!.hasAttr("color"))
        assertFalse(document.selectFirst("font")!!.hasAttr("face"))
        assertFalse(document.selectFirst("font")!!.hasAttr("size"))
    }

    @Test
    fun `preserves emphasis image dimensions code whitespace and SVG visual styling`() {
        val document = Ksoup.parse(
            """<div>
                <p><strong><em style="font-style: italic; color: red">Emphasis</em></strong></p>
                <img src="image.png" width="640" height="480" style="width:100%; color:red">
                <pre style="white-space: pre-wrap; font-family: monospace; line-height: 1"> a  b\n</pre>
                <svg style="color: red"><path fill="red" style="stroke: blue"></path></svg>
            </div>""",
        )

        HtmlPresentationNormalizer.normalize(document.selectFirst("div")!!)

        assertContains(document.selectFirst("em")!!.attr("style"), "font-style: italic")
        assertFalse(document.selectFirst("em")!!.attr("style").contains("color", ignoreCase = true))
        assertEquals("640", document.selectFirst("img")!!.attr("width"))
        assertEquals("480", document.selectFirst("img")!!.attr("height"))
        assertEquals("width:100%", document.selectFirst("img")!!.attr("style"))
        assertContains(document.selectFirst("pre")!!.attr("style"), "white-space: pre-wrap")
        assertFalse(document.selectFirst("pre")!!.attr("style").contains("font-family"))
        assertEquals("color: red", document.selectFirst("svg")!!.attr("style"))
        assertEquals("red", document.selectFirst("path")!!.attr("fill"))
        assertEquals("stroke: blue", document.selectFirst("path")!!.attr("style"))
        assertTrue(document.selectFirst("pre")!!.text().contains("a  b"))
    }

    @Test
    fun `keeps semicolons inside data URLs while removing reader owned properties`() {
        val document = Ksoup.parse(
            """<p style="background-image: url(data:image/svg+xml;charset=utf8,%3Csvg%3E;%3C/svg%3E); COLOR: black !important; margin: 0">Text</p>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals(
            "background-image: url(data:image/svg+xml;charset=utf8,%3Csvg%3E;%3C/svg%3E); margin: 0",
            document.selectFirst("p")!!.attr("style"),
        )
    }

    @Test
    fun `removes declarations after leading CSS comments and preserves unaffected style formatting`() {
        val document = Ksoup.parse(
            """<p style="  margin: 0; /* publisher; theme (night) */ color/* property */: black; padding: 2px  ">Text</p>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("margin: 0; padding: 2px", document.selectFirst("p")!!.attr("style"))

        val untouched = Ksoup.parse("""<p style="  margin: 0; padding: 2px  ">Text</p>""")
        val untouchedStyle = untouched.selectFirst("p")!!.attr("style")
        HtmlPresentationNormalizer.normalize(untouched.body())
        assertEquals(untouchedStyle, untouched.selectFirst("p")!!.attr("style"))
    }

    @Test
    fun `font shorthand loses publisher typography but keeps bold and italic emphasis`() {
        val document = Ksoup.parse(
            """<p style="font: italic 700 12px/18px Arial, sans-serif; margin: 0">Text</p>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("font-style: italic; font-weight: 700; margin: 0", document.selectFirst("p")!!.attr("style"))
    }

    @Test
    fun `font shorthand expansion still removes publisher font and preserves important emphasis`() {
        val document = Ksoup.parse(
            """<p style="font: bold 16px serif !important; color: white; margin: 0">Text</p>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals(
            "font-weight: bold !important; margin: 0",
            document.selectFirst("p")!!.attr("style"),
        )
    }

    @Test
    fun `removes zero heights and size containment that collapse content without publisher CSS`() {
        val document = Ksoup.parse(
            """<div id="masonry" style="height:0;width:100%"><div style="overflow:clip"><img src="pin.jpg"></div></div>
                <div id="details" style="container-type:size;min-height:fit-content;width:100%"><p>Pin details</p></div>
                <div id="named" style="container: card / size; margin: 0"><p>Named container</p></div>
                <div id="text" style="max-height: 0px !important; padding: 2px">Collapsed text</div>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("width:100%", document.getElementById("masonry")!!.attr("style"))
        assertEquals("min-height:fit-content; width:100%", document.getElementById("details")!!.attr("style"))
        assertEquals("margin: 0", document.getElementById("named")!!.attr("style"))
        assertEquals("padding: 2px", document.getElementById("text")!!.attr("style"))
    }

    @Test
    fun `keeps zero heights on empty spacers and intrinsic ratio embed wrappers`() {
        val document = Ksoup.parse(
            """<div id="spacer" style="height: 0; clear: both"></div>
                <div id="ratio" style="height:0;padding-bottom:56.25%;position:relative"><iframe src="https://www.youtube.com/embed/x" style="position:absolute"></iframe></div>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("height: 0; clear: both", document.getElementById("spacer")!!.attr("style"))
        assertEquals(
            "height:0;padding-bottom:56.25%;position:relative",
            document.getElementById("ratio")!!.attr("style"),
        )
    }

    @Test
    fun `removes fixed heights from text blocks so reflowed content cannot overflow onto what follows`() {
        val document = Ksoup.parse(
            """<p id="cover" style="height: 200px; display: block;"><img class="alignleft" width="150" src="cover.jpg"><br>Genres: Action<br>Repack Size: 59.7 GB</p>
                <div id="sized" style="height: 0.5em">Text</div>
                <div id="clipped" style="max-height: 12rem !important; overflow: hidden">Long text</div>
                <div id="spacer" style="height: 40px"></div>
                <div id="ratio" style="height: 300px; padding-bottom: 56.25%"><iframe src="https://www.youtube.com/embed/x"></iframe></div>
                <div id="relative" style="height: 100%">Text</div>
                <p id="padded" style="HEIGHT: 200PX; padding-bottom: 10px">Cover and details</p>
                <div id="hero" style="position: relative; height: 300px"><img src="a.jpg" style="position:absolute; top: 0"><h2 style="position: absolute; bottom: 0">Title</h2></div>
                <canvas id="chart" style="height: 300px">Chart</canvas>
                <div id="auto" style="height: auto; max-height: none">Text</div>""",
        )

        HtmlPresentationNormalizer.normalize(document.body())

        assertEquals("display: block", document.getElementById("cover")!!.attr("style"))
        assertFalse(document.getElementById("sized")!!.hasAttr("style"))
        assertEquals("overflow: hidden", document.getElementById("clipped")!!.attr("style"))
        assertEquals("height: 40px", document.getElementById("spacer")!!.attr("style"))
        assertEquals("height: 300px; padding-bottom: 56.25%", document.getElementById("ratio")!!.attr("style"))
        assertEquals("height: 100%", document.getElementById("relative")!!.attr("style"))
        assertEquals("padding-bottom: 10px", document.getElementById("padded")!!.attr("style"))
        assertEquals("position: relative; height: 300px", document.getElementById("hero")!!.attr("style"))
        assertEquals("height: 300px", document.getElementById("chart")!!.attr("style"))
        assertEquals("height: auto; max-height: none", document.getElementById("auto")!!.attr("style"))
    }

    @Test
    fun `HTML presentation cleanup does not change the Markdown output`() {
        val input = """<!doctype html><html><body bgcolor="white" style="background-color: white; font-family: Arial; color: black">
            <table role="presentation" bgcolor="white"><tr><td style="font-family: Arial; font-size: 14px; color: black; padding: 8px">
            <p>This newsletter paragraph has enough ordinary text for the parser to identify it as the primary article content.</p>
            <p><strong>Bold emphasis remains semantic</strong> and this second paragraph provides enough content for stable parsing.</p>
            </td></tr></table>
            </body></html>"""

        val both = parseHtmlForTest(
            html = input,
            url = "https://example.com/newsletter",
            options = testOptions(outputs = setOf(KleadOutput.HTML, KleadOutput.MARKDOWN)),
        )
        val markdownOnly = parseHtmlForTest(
            html = input,
            url = "https://example.com/newsletter",
            options = testOptions(outputs = setOf(KleadOutput.MARKDOWN)),
        )

        assertEquals(markdownOnly.content.requireMarkdown(), both.content.requireMarkdown())
        assertFalse(both.content.requireHtml().contains("bgcolor", ignoreCase = true))
        assertFalse(both.content.requireHtml().contains("font-family", ignoreCase = true))
    }
}
