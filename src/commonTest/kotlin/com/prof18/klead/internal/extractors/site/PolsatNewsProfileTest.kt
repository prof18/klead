package com.prof18.klead.internal.extractors.site

import com.prof18.klead.parseHtmlForTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PolsatNewsProfileTest {
    @Test
    fun `article keeps its body without the date line or the trailing video and site banners`() {
        val html = """
            <html><body><main><article class="news news--target">
              <header class="news__header">
                <h1 class="news__title">Title</h1>
                <div class="news__info"><time class="news__time">wczoraj, 21:17</time><span class="news__category">Polska</span></div>
              </header>
              <div class="news__content"><div class="news__description">
                <p>$FIRST</p>
                <p>$LAST</p>
                <div class="news__rndvod"><div class="news__rndvod-header"><strong>WIDEO: <a href="https://www.polsatnews.pl/wideo/x/">Unrelated clip about a plane crash on a road</a></strong></div>
                  <div class="news__figure news__figure--vod"><video><source data-src="https://example.com/v.mp4"><span class="videoPlayer__nosupport">Twoja przeglądarka nie wspiera odtwarzacza wideo...</span></video></div></div>
                <div class="news__author"><a href="https://www.polsatnews.pl/autor/x/">Paweł Sekmistrz</a> / polsatnews.pl</div>
                <a class="news__read-more-button" href="/">Czytaj więcej</a>
              </div></div>
              <section class="platform-banner"><p>WIDZISZ COŚ WAŻNEGO? PRZYŚLIJ ZDJĘCIE LUB FILM</p><p>Możesz też do nas pisać na adres <a href="mailto:wrzutnia@polsat.com.pl">wrzutnia@polsat.com.pl</a></p></section>
              <div class="app-ad"><h3>Chcesz być na bieżąco z najnowszymi newsami?</h3><p>Jesteśmy w aplikacji na Twój telefon. Sprawdź nas!</p></div>
            </article></main></body></html>
        """.trimIndent()

        val markdown = parseHtmlForTest(html, ARTICLE_URL).content.requireMarkdown()

        assertEquals("$FIRST\n\n$LAST", markdown.trim())
    }

    private companion object {
        const val ARTICLE_URL = "https://www.polsatnews.pl/wiadomosc/2026-12-19/x/"
        const val FIRST = "Pierwszy akapit opisuje decyzję Sejmu o obniżeniu budżetu Kancelarii Prezydenta o 27 mln zł."
        const val LAST = "Ostatni akapit kończy artykuł słowami byłego premiera o obecności prezydenta na szczycie."
    }
}
