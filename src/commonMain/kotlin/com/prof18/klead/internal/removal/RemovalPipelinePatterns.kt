package com.prof18.klead.internal.removal

import com.prof18.klead.internal.dom.SimpleSelectorIndex

internal val EXACT_SELECTORS = listOf(
    "nav",
    "footer",
    "#fps",
    "[id*=footer]",
    "form",
    "button",
    // Scripted controls such as "Show more posts" are buttons rendered as divs.
    BUTTON_ROLE_SELECTOR,
    "button.lightbox-trigger",
    // In-page accessibility links ("Skip to content", "Skip next section …"); only removed when their text says skip.
    SKIP_LINK_SELECTOR,
    // Google's "Prefer <site> on Google" source-preference button; kept when it is a link inside a sentence.
    PREFERRED_SOURCE_LINK_SELECTOR,
    // Google News "Follow <site>" button; kept when it is a link inside a sentence.
    GOOGLE_NEWS_FOLLOW_LINK_SELECTOR,
    // Static Media sites such as Engadget: "Follow <site> on Google" heading and its buttons.
    ".add-on-google-widget",
    // MB Favorite Posts renders its reusable WordPress action as a div, not a button.
    ".mbfp-btn",
    "input",
    "select",
    "textarea",
    "[role=navigation]",
    // Popovers, modals and tooltips are transient UI that sites ship hidden in the DOM beside the article.
    "[role=alertdialog]",
    "[role=dialog][aria-modal=true]",
    "[role=tooltip]",
    "#comments",
    "#discussion",
    "#article-comments",
    "#comments-loading",
    "#comments-loaded",
    "#alert-for-comment",
    "#viafoura-comments-container",
    "#viafoura-comment-wrapper",
    ".viafoura-twig-component",
    ".viafoura",
    "[data-component-name*=Comments]",
    "[data-component-name*=comments]",
    "[class*=CommentsWrapper]",
    "#reactions-title",
    "[data-component-name*=ScrollUp]",
    "[data-component-name*=scroll]",
    "#author-bio",
    ".more-like-this",
    ":scope > div:first-child > header",
    ".wp-block-post-featured-image__caption",
    ".author-box",
    ".author-profile",
    ".post-author",
    ".byline-box",
    ".writer-contact-block",
    """[class*=WriterContactBlock]""",
    // WordPress themes wrap the "9 Replies" link to the comment section in this class.
    ".comments-link",
    ".entry-meta",
    ".post-meta",
    ".post-meta-infos",
    ".article-meta",
    ".posted-on",
    ".byline",
    ".newsletter-promotion-large",
    ".newsletter-section",
    ".newsletter-form__wrapper",
    ".subscription-widget-wrap",
    ".subscription-widget",
    ".subscribe-widget",
    """[data-inview-type*=newsletter]""",
    """[data-inview-category*=Newsletter]""",
    """[data-component-name*=SubscribeWidget]""",
    ".ad",
    ".ads",
    ".advertisement",
    ".ad-container",
    ".ad-wrapper",
    ".ad-placeholder",
    // Google AdSense slot; its wrapper reserves the ad's height with an inline min-height.
    ".adsbygoogle",
    // Google Ad Manager slot web component; its wrapper reserves the ad's height inline.
    "dfp-ad",
    // AAWP (Amazon Affiliate for WordPress) product boxes placed between article paragraphs.
    ".aawp",
    ".comments",
    ".social-comments",
    ".comment",
    ".top-comment",
    ".share",
    ".sharing",
    ".related",
    ".related-posts",
    ".toc",
    ".table-of-contents",
)

internal const val BUTTON_ROLE_SELECTOR = "[role=button]"
internal const val SKIP_LINK_SELECTOR = """a[href^="#"]"""
internal const val PREFERRED_SOURCE_LINK_SELECTOR = """a[href*="google.com/preferences/source"]"""
internal const val GOOGLE_NEWS_FOLLOW_LINK_SELECTOR = """a[href*="news.google.com/publications"]"""
internal val SKIP_LINK_TEXT_PATTERN = Regex("""^skip\b""", RegexOption.IGNORE_CASE)

internal val EXACT_SELECTOR_INDEX = SimpleSelectorIndex(EXACT_SELECTORS)

internal val TABLE_OF_CONTENTS_EXACT_SELECTORS = setOf(".toc", ".table-of-contents")
internal val NESTED_ARTICLE_FOOTER_TAGS = setOf("aside", "div", "p", "section", "ul", "ol", "hr")

internal val PARTIAL_PATTERNS = listOf(
    "advert",
    "breadcrumb",
    "promo",
    "recommend",
    "related",
    "share",
    "sidebar",
    "sponsor",
    "subscribe",
    "newsletter",
)

internal val SUBSCRIBE_PATTERN = Regex(
    """\b(subscribe|newsletter|weekly updates|product announcements)\b""",
    RegexOption.IGNORE_CASE,
)

internal val INTERACTIVE_QUIZ_PATTERN = Regex(
    """\b(quiz|trivia|test\s+your\s+knowledge)\b""",
    RegexOption.IGNORE_CASE,
)

internal const val INTERACTIVE_QUIZ_CONTAINER_SELECTOR = "div, section, aside, form"
internal val INTERACTIVE_QUIZ_CONTAINER_TAGS = setOf("div", "section", "aside", "form")
internal const val INTERACTIVE_QUIZ_CONTROL_SELECTOR =
    "input[type=radio], input[type=checkbox], [role=radio], [role=option]"
internal const val MIN_INTERACTIVE_QUIZ_CONTROLS = 2

internal val RECOMMENDATION_HEADING_PATTERN = Regex(
    """\b(recommended|related|related terms|explore more|keep exploring|discover more|more stories|more from|more on|read more|you may also like|popular stories|most viewed|consigliati|altre storie|i più letti|in evidenza|potrebbe interessarti(?: anche)?|dalla stessa sezione|i video più visti|le più lette|zobacz również)\b|^best(?:\s+[\p{L}\p{N}][\p{L}\p{N} .'"’&-]{0,80})?\s+(accessories|deals|offers|prices?|discounts?|sales?)$|^worth\s+checking\s+out\s+on\s+amazon$""",
    RegexOption.IGNORE_CASE,
)

internal val RECOMMENDATION_SECTION_HEADING_PATTERN = Regex(
    """^(related\s+content|related\s+articles?|related\s+terms|recommended(?:\s+for\s+you)?|explore\s+more|keep\s+exploring|discover\s+more(?:\s+.+)?|what\s+to\s+read\s+next|read\s+more|for\s+more\s+on\s+this\s+topic|popular\s+stories|most\s+viewed|latest\s+articles?|latest\s+in\s+.+|more\s+stories|more\s+from\s+.+|you\s+may\s+also\s+like|check\s+out\s+our\s+other\s+(?:content|articles|stories)|quick\s+links|worth\s+checking\s+out\s+on\s+amazon|best(?:\s+[\p{L}\p{N}][\p{L}\p{N} .'"’&-]{0,80})?\s+(?:accessories|deals|offers|prices?|discounts?|sales?)|consigliati|altre\s+storie|i\s+più\s+letti|potrebbe\s+interessarti(?:\s+anche)?|dalla\s+stessa\s+sezione|i\s+video\s+più\s+visti|le\s+più\s+lette|zobacz\s+również)\s*[:：]?$""",
    RegexOption.IGNORE_CASE,
)

internal val LOREM_PLACEHOLDER_PATTERN = Regex(
    """\blorem\s+ipsum\s+dolor\s+sit\s+amet\b""",
    RegexOption.IGNORE_CASE,
)

internal val SKELETON_RECIRCULATION_HEADING_PATTERN = Regex(
    """\b(latest\s+in|most\s+popular|most\s+viewed|popular\s+stories|recommended|related|read\s+more)\b""",
    RegexOption.IGNORE_CASE,
)

internal val RELATIVE_TIME_AGO_PATTERN = Regex(
    """\b\d+\s+(?:minute|hour|day|week|month|year)s?\s+ago\b""",
    RegexOption.IGNORE_CASE,
)

internal val AUTHOR_FOLLOW_PATTERN = Regex(
    """^\s*follow\s+[\p{L}\p{N} ._'’-]{1,48}\s*:""",
    RegexOption.IGNORE_CASE,
)

internal val POSTED_BY_BYLINE_PATTERN = Regex(
    """^posted\s+by\s+[\p{L}\p{N} ._'&/@-]{1,80}$""",
    RegexOption.IGNORE_CASE,
)

internal val TRAILING_TAG_LABEL_PATTERN = Regex(
    """^\s*(tags?|tagged|etichette?)\s*:""",
    RegexOption.IGNORE_CASE,
)

internal val COMMENT_COUNT_PATTERN = Regex(
    """^\[?\s*\d+\s+comments?\s*\]?$""",
    RegexOption.IGNORE_CASE,
)

internal val SOCIAL_COUNTER_PATTERN = Regex(
    """^\d+\s+(?:likes?|shares?|reposts?)$""",
    RegexOption.IGNORE_CASE,
)

internal val BREADCRUMB_HREF_PATTERN = Regex("""(?:^|\s)/(?:archive|posts?|blog|news|category|tags?)(?:/|\s|$)""")

internal val BACK_TO_TOP_PATTERN = Regex(
    """^back\s+to\s+top$""",
    RegexOption.IGNORE_CASE,
)

internal val COMMENT_PROMPT_PATTERN = Regex(
    """\b(?:join the conversation|with\s+article\s+commenting|^article\s+commenting(?=\.?$)|commenting\s+(?:platform|forum|policy|rules|guidelines|system|section)\b(?!\s+(?:by|out)\b)|^commenting\s+(?:is|has\s+been)\s+(?:closed|disabled)|display name before commenting|(?:sign|log)\s+in\s+(?:to\s+(?:enable|start|continue)|before)\s+commenting)\b""",
    RegexOption.IGNORE_CASE,
)

internal val READY_FOR_MORE_PATTERN = Regex(
    """^ready\s+for\s+more\??$""",
    RegexOption.IGNORE_CASE,
)

internal val MOBILE_APP_PROMO_PATTERN = Regex(
    """\b(download our app|scarica l['’]?app|app per rimanere sempre aggiornato|also on mobile|anche su mobile)\b""",
    RegexOption.IGNORE_CASE,
)

internal val NEWSLETTER_SIGNUP_PATTERN = Regex(
    """\b(subscribe\s+to\s+(?:our|the|a)\s+newsletter|receive\s+newsletter|newsletter\s+signup|subscribe\s+.*\bnewsletter|sign\s+up\s+for\s+.{0,80}\bnewsletters?\b)\b""",
    RegexOption.IGNORE_CASE,
)

internal val NEWSLETTER_LEGAL_PATTERN = Regex(
    """\b(marketing\s+emails|terms\s+of\s+use|privacy\s+policy|unsubscribe\s+(?:anytime|any\s+time))\b""",
    RegexOption.IGNORE_CASE,
)

internal val INLINE_NEWSLETTER_PROMO_PATTERN = Regex(
    """\bwant\s+to\s+learn\s+more\s+about\s+getting\s+the\s+best\s+out\s+of\s+your\s+tech\b""",
    RegexOption.IGNORE_CASE,
)

internal val DONATION_WIDGET_PATTERN = Regex(
    """\b(enjoyed\s+the\s+article|buy\s+me\s+a\s+coffee|support\s+(?:us|our\s+work))\b""",
    RegexOption.IGNORE_CASE,
)

internal val DONATION_WIDGET_HINTS = listOf(
    "ko-fi",
    "kofi",
    "buy me a coffee",
)

internal val BYLINE_METADATA_STRIP_PATTERN = GatedBylineMetadataPattern(
    Regex(
        """^\s*by\b.+(?:\bedited\s+by\b|\breviewed\s+by\b|\bupdated\s+by\b|[|].+\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)\p{L}*\.?\s+\d{1,2},\s+\d{4}\b)""",
        RegexOption.IGNORE_CASE,
    ),
)

// The full pattern's two nested ".+" cost about 11 ms on a 700-character "by a|a|a…" paragraph, and it runs
// for every short paragraph. Each check here is a necessary condition of a match and runs in linear time.
// They are substring checks rather than regexes: Kotlin/Native retries an unanchored regex at every offset.
internal class GatedBylineMetadataPattern(private val regex: Regex) {
    fun containsMatchIn(text: CharSequence): Boolean {
        if (!BYLINE_START_PATTERN.containsMatchIn(text)) return false
        val folded = text.foldedForGate()
        val mayMatch = BYLINE_EDITOR_WORDS.any { it in folded } ||
            ('|' in text && text.any(Char::isDigit) && BYLINE_MONTH_PREFIXES.any { it in folded })
        return mayMatch && regex.containsMatchIn(text)
    }

    // Lowercase, plus the non-ASCII letters a case-insensitive regex also equates with ASCII ones.
    private fun CharSequence.foldedForGate(): String = buildString(length) {
        for (char in this@foldedForGate) {
            append(
                when (char) {
                    '\u017F' -> 's'
                    '\u0131', '\u0130' -> 'i'
                    '\u212A' -> 'k'
                    else -> char.lowercaseChar()
                },
            )
        }
    }
}

// Anchored at the start, so it is checked once rather than at every offset.
private val BYLINE_START_PATTERN = Regex("""^\s*by\b""", RegexOption.IGNORE_CASE)
private val BYLINE_EDITOR_WORDS = listOf("edited", "reviewed", "updated")
private val BYLINE_MONTH_PREFIXES =
    listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

internal val BYLINE_METADATA_DATE_PATTERN = Regex(
    """\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)\p{L}*\.?\s+\d{1,2},\s+\d{4}\b|\b\d{4}-\d{2}-\d{2}T""",
    RegexOption.IGNORE_CASE,
)

internal val TRAILING_BYLINE_DATE_PATTERN = Regex(
    """^by\s+[\p{L}\p{N} ._'&/@-]{1,80}\s+\b(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)\p{L}*\.?\s+\d{1,2},\s+\d{4}$""",
    RegexOption.IGNORE_CASE,
)

internal val ARTICLE_PACKAGE_PATTERN = Regex(
    """^part\s+of\b.+\bsee\s+all\s+updates\b""",
    RegexOption.IGNORE_CASE,
)

internal val authorRoleAlternation = listOf(
    "contributor",
    "freelance\\s+writer",
    "news\\s+writer",
    "staff\\s+writer",
    "senior\\s+writer",
    "reporter",
    "journalist",
    "editor",
    "reviewer",
    "product\\s+manager",
).joinToString("|")

internal val INLINE_AUTHOR_BIO_PATTERN = Regex(
    """\bis\s+an?\s+[\p{L}\p{N} .,&'’/-]{0,80}\b($authorRoleAlternation)\b""",
    RegexOption.IGNORE_CASE,
)

internal val AUTHOR_ROLE_LABEL_PATTERN = Regex(
    """\b($authorRoleAlternation)\b""",
    RegexOption.IGNORE_CASE,
)

internal val FOLLOW_TOPICS_PATTERN = Regex(
    """\bfollow\s+topics\s+and\s+authors\b|\bpersonalized\s+homepage\s+feed\b|\breceive\s+email\s+updates\b|\b(?:favorite|preferred)\s+source\s+in\s+google\b|\bgoogle\s+discover\b""",
    RegexOption.IGNORE_CASE,
)

internal val FOLLOW_TOPICS_STRONG_CONTEXT_PATTERN = Regex(
    """\bfrom\s+this\s+story\b.+\b(receive\s+email\s+updates|personalized\s+homepage)\b""",
    RegexOption.IGNORE_CASE,
)

internal val STORY_SUGGESTION_PATTERN = Regex(
    """\b(do\s+you\s+have\s+a\s+story\s+suggestion|contact\s+us\s+below)\b""",
    RegexOption.IGNORE_CASE,
)

internal val LOCAL_NEWS_FOLLOW_PATTERN = Regex(
    """^follow\s+[\p{L}\p{N} .,'’&-]{1,80}\s+news\s+on\b""",
    RegexOption.IGNORE_CASE,
)

internal val ABOUT_AUTHOR_FOOTER_PATTERN = Regex(
    """^about\s+the\s+authors?\b""",
    RegexOption.IGNORE_CASE,
)

// Same as the regex \b(?:share\b.*\bdetails\b.*\b(?:last\s+updated|editor|contact|location)\b|
// details\b.*\b(?:last\s+updated|editor|contact|location)\b.*\b(?:editor|contact|location)\b), ignoring case.
// Its .* gaps backtracked polynomially on long footer candidates; taking the earliest match of each
// word in order is linear and finds an ordered sequence whenever one exists.
internal fun String.hasArticleFooterDetails(): Boolean {
    val share = wordEnd(from = 0, ARTICLE_FOOTER_SHARE)
    if (share >= 0) {
        val details = wordEnd(share, ARTICLE_FOOTER_DETAILS)
        if (details >= 0 && wordEnd(details, ARTICLE_FOOTER_ROLES) >= 0) return true
    }
    val details = wordEnd(from = 0, ARTICLE_FOOTER_DETAILS)
    val role = if (details >= 0) wordEnd(details, ARTICLE_FOOTER_ROLES) else -1
    return role >= 0 && wordEnd(role, ARTICLE_FOOTER_TRAILING_ROLES) >= 0
}

/** End index of the earliest whole-word match of any [words] at or after [from], or -1. */
private fun String.wordEnd(from: Int, words: List<List<String>>): Int {
    for (start in from until length) {
        if (start > 0 && this[start - 1].isRegexWordChar()) continue
        for (parts in words) {
            val end = matchWordParts(start, parts)
            if (end >= 0) return end
        }
    }
    return -1
}

// A word is one or more parts separated by whitespace runs, as in last\s+updated.
private fun String.matchWordParts(start: Int, parts: List<String>): Int {
    var index = start
    parts.forEachIndexed { partIndex, part ->
        if (partIndex > 0) {
            val whitespaceStart = index
            while (index < length && this[index].isRegexWhitespace()) index++
            if (index == whitespaceStart) return -1
        }
        if (!regionMatches(index, part, 0, part.length, ignoreCase = true)) return -1
        index += part.length
    }
    return if (index < length && this[index].isRegexWordChar()) -1 else index
}

private fun Char.isRegexWordChar(): Boolean = isLetterOrDigit() || this == '_'

private fun Char.isRegexWhitespace(): Boolean = this in " \t\n\u000B\u000C\r"

private val ARTICLE_FOOTER_SHARE = listOf(listOf("share"))
private val ARTICLE_FOOTER_DETAILS = listOf(listOf("details"))
private val ARTICLE_FOOTER_TRAILING_ROLES = listOf(listOf("editor"), listOf("contact"), listOf("location"))
private val ARTICLE_FOOTER_ROLES = listOf(listOf("last", "updated")) + ARTICLE_FOOTER_TRAILING_ROLES

internal val ARTICLE_FOOTER_DETAILS_HEADING_PATTERN = Regex(
    """^(share|details|related\s+terms)$""",
    RegexOption.IGNORE_CASE,
)

internal val RELATED_TERMS_PATTERN = Regex(
    """^related\s+terms\b""",
    RegexOption.IGNORE_CASE,
)

internal val PROTECTED_EXACT_SELECTOR_OVERRIDES = setOf(
    "button.lightbox-trigger",
    ".wp-block-post-featured-image__caption",
    "img.hide-when-no-script",
    """img[aria-label="image unavailable"]""",
    """img[src*="grey-placeholder"]""",
)

internal val NON_SUBSTANTIVE_OPENING_TAGS = setOf(
    "script",
    "style",
    "template",
    "noscript",
)

internal val OPENING_ARTICLE_BODY_HINTS = listOf(
    "article-body",
    "article-content",
    "post-content",
    "story-body",
)

internal val OPENING_ARTICLE_HEADER_HINTS = listOf(
    "article-aux",
    "article-meta",
    "block-header",
    "hero-caption",
    "mega-header",
    "river-score",
    "rumor-score",
    "upper-deck",
)

internal val COMMENT_LINK_HINTS = listOf(
    "/thread",
    "/comment",
    "#comment",
    "forums.",
)

internal val RECOMMENDATION_MODULE_HINTS = listOf(
    "article-card",
    "display-card",
    "is-entire-card-clickable",
    "read-next",
    "recommend",
    "recirc",
    "related",
    "river",
    "what-to-read-next",
)

internal val STRONG_RECIRCULATION_HINTS = listOf(
    "recommend",
    "recirc",
    "related",
    "read-next",
    "what-to-read-next",
)

internal val ROOT_CONTENT_TAGS = setOf("article", "main")
internal val RECIRCULATION_CLUSTER_TAGS = setOf("aside", "div", "ol", "section", "ul")
internal val ARTICLE_CARD_RECIRCULATION_TAGS = setOf("article", "div", "section")
internal val ARTICLE_CARD_RECIRCULATION_HINTS = listOf(
    "article-card",
    "article-wrapper",
    "display-card",
    "is-entire-card-clickable",
)

internal val ARTICLE_CARD_METADATA_HINTS = listOf(
    "article-card-date",
    "article-eyebrow",
    "time-ago",
)

internal val ORPHAN_SEPARATOR_TEXTS = setOf("/", "|")

internal val WHITESPACE_PATTERN = Regex("""\s+""")
internal val HEADING_TAG_PATTERN = Regex("""h[1-6]""")

internal val SKELETON_RECIRCULATION_HINTS = listOf(
    "animate-pulse",
    "bg-helper",
    "skeleton",
    "placeholder",
)

internal val POSTED_BY_BYLINE_HINTS = listOf(
    "author",
    "byline",
    "post-meta",
    "posted",
    "separator",
)

internal const val RECOMMENDATION_MIN_LINKS = 2
internal const val RECOMMENDATION_MIN_ARTICLES = 2
internal const val RECOMMENDATION_MIN_IMAGES = 2
internal const val RECOMMENDATION_HEADING_MAX_LENGTH = 90
internal const val SKELETON_RECIRCULATION_MAX_LENGTH = 7_000
internal const val SKELETON_RECIRCULATION_MIN_PLACEHOLDERS = 2
internal const val SKELETON_RECIRCULATION_PROSE_WORD_GUARD = 8
internal const val BREADCRUMB_MAX_LENGTH = 180
internal const val BREADCRUMB_MIN_LINKS = 2
internal const val BREADCRUMB_MAX_LINKS = 6
internal const val TABLE_OF_CONTENTS_MAX_LENGTH = 2_000
internal const val TABLE_OF_CONTENTS_MIN_LINKS = 4
internal const val RECIRCULATION_CLUSTER_MAX_LENGTH = 2_000
internal const val RECIRCULATION_CLUSTER_MIN_LINKS = 2
internal const val RECIRCULATION_CLUSTER_ROW_MIN_LINKS = 1
internal const val RECIRCULATION_CLUSTER_MIN_ROWS = 2
internal const val RECIRCULATION_CLUSTER_MIN_TAG_LINKS = 2
internal const val LINK_LIST_SERIES_MIN_PREVIOUS_SECTIONS = 2
internal const val RECIRCULATION_CLUSTER_MIN_LINK_DENSITY = 0.55
internal const val TRAILING_TAG_MIN_LINKS = 1
internal const val TRAILING_TAG_MAX_WORDS = 16
internal const val COMMENT_COUNT_MAX_LINKS = 2
internal const val COMMENT_PROMPT_MAX_LENGTH = 260
internal const val MOBILE_APP_PROMO_MAX_LENGTH = 180
internal const val NEWSLETTER_SIGNUP_MAX_LENGTH = 700
internal const val DONATION_WIDGET_MAX_LENGTH = 220
internal const val BYLINE_METADATA_STRIP_MAX_LENGTH = 360
internal const val ARTICLE_PACKAGE_MAX_LENGTH = 320
internal const val ARTICLE_CARD_RECIRCULATION_MAX_LENGTH = 900
internal const val ARTICLE_CARD_PROSE_WORD_GUARD = 12
internal const val ARTICLE_CARD_MIN_HEADLINE_WORDS = 4
internal const val ARTICLE_CARD_IMAGE_ONLY_MAX_WORDS = 8
internal const val INLINE_AUTHOR_BIO_MAX_LENGTH = 700
internal const val FOLLOW_TOPICS_MAX_LENGTH = 360
internal const val STORY_SUGGESTION_MAX_LENGTH = 220
internal const val LOCAL_NEWS_FOLLOW_MAX_LENGTH = 360
internal const val OPENING_ARTICLE_HEADER_MAX_LENGTH = 700
internal const val OPENING_ARTICLE_HEADER_MAX_PARAGRAPHS = 2
internal const val AUTHOR_FOLLOW_MAX_LENGTH = 220
internal const val POSTED_BY_BYLINE_MAX_LENGTH = 120
internal const val RECOMMENDATION_TEXT_PREFIX_LENGTH = 80
internal const val RECOMMENDATION_NESTED_HEADING_MIN_LINK_DENSITY = 0.3
internal const val ARTICLE_BODY_MAX_LINK_DENSITY = 0.1
internal const val ARTICLE_BODY_PARAGRAPH_MIN_WORDS = 20
internal const val ARTICLE_BODY_MIN_PARAGRAPH_RUN = 3
internal const val ABOUT_AUTHOR_FOOTER_MAX_LENGTH = 900
internal const val ABOUT_AUTHOR_FOOTER_MAX_WORDS = 80
internal const val ABOUT_AUTHOR_PROSE_WORD_GUARD = 16
internal const val ARTICLE_FOOTER_DETAILS_MAX_LENGTH = 1_600
internal const val ARTICLE_FOOTER_DETAILS_PROSE_WORD_GUARD = 18
internal const val RELATED_TERMS_MAX_LENGTH = 1_200
internal const val RELATED_TERMS_PROSE_WORD_GUARD = 14
internal const val RELATED_TERMS_MIN_LINKS = 2
internal const val PARAGRAPH_FOOTER_SIGNAL_MAX_LENGTH = 700

// Text patterns that mark a standalone paragraph as footer chrome rather than prose. Each entry mirrors the
// matcher used by the corresponding footer-block predicate; keep this list in sync when adding a predicate
// whose pattern can match a bare paragraph's text.
internal val PARAGRAPH_FOOTER_SIGNAL_MATCHERS: List<(String) -> Boolean> = listOf(
    { text: String -> text in ORPHAN_SEPARATOR_TEXTS },
    POSTED_BY_BYLINE_PATTERN::matches,
    RECOMMENDATION_SECTION_HEADING_PATTERN::matches,
    AUTHOR_FOLLOW_PATTERN::containsMatchIn,
    TRAILING_TAG_LABEL_PATTERN::containsMatchIn,
    COMMENT_COUNT_PATTERN::matches,
    BACK_TO_TOP_PATTERN::matches,
    COMMENT_PROMPT_PATTERN::containsMatchIn,
    READY_FOR_MORE_PATTERN::matches,
    MOBILE_APP_PROMO_PATTERN::containsMatchIn,
    NEWSLETTER_SIGNUP_PATTERN::containsMatchIn,
    INLINE_NEWSLETTER_PROMO_PATTERN::containsMatchIn,
    DONATION_WIDGET_PATTERN::containsMatchIn,
    BYLINE_METADATA_STRIP_PATTERN::containsMatchIn,
    TRAILING_BYLINE_DATE_PATTERN::matches,
    ARTICLE_PACKAGE_PATTERN::containsMatchIn,
    INLINE_AUTHOR_BIO_PATTERN::containsMatchIn,
    FOLLOW_TOPICS_PATTERN::containsMatchIn,
    STORY_SUGGESTION_PATTERN::containsMatchIn,
    LOCAL_NEWS_FOLLOW_PATTERN::containsMatchIn,
)
