# Changelog

## Unreleased

- Detik articles no longer show the ad labels between paragraphs, the "Baca juga" links, the comment count, the page counter with its loading image, or the like and save confirmations.
- The New Humanitarian articles show the whole story and its lead photo. They used to lose the body and show only the summary, the author card and an event promo.
- A story body that opens with a small "Read more about…" box is no longer removed as a block of recommended stories.
- A `<picture>` with a 1×1 placeholder `<img>` keeps its image when the sources list `1x` and `2x` files and state their size in the `width` attribute.
- Influencer Marketing Hub articles no longer show the "Read also" promo label and its large drawing between paragraphs.
- A list whose only links are superscript citations is no longer removed as a table of contents.
- Vector Wire articles keep their lead image and "The facts" list, their citations open the source, and they no longer show the byline copies, the source cards between paragraphs, the "In this story" list or the newsletter promo.

## 1.0.4 — 2026-12-23

- Pages whose `<main>` holds one article beside a sidebar of short teaser articles, such as Karar recipes and news, extract the article column instead of the whole `<main>`. The page-skin ad slots no longer push the story a screen down, and the sidebar no longer follows it. Google Ad Manager `<dfp-ad>` slots are removed, so their fixed-height wrappers no longer leave blank gaps between paragraphs.
- Lazy-loaded `<picture>` images, such as Chicago Sun-Times lead photos, no longer render blank. A `<source>` whose `srcset` is empty or an inline placeholder now gets the real candidates from its `data-srcset`. Two such photos of the same size in one article are no longer collapsed into one as duplicates.
- Markdown output keeps paragraphs that open with a dash, plus, number, `#` or `>` as text. Quotes that open with a dialogue dash, common in Polish and Italian news, were shown as list items without the dash.
- iXBT news articles no longer end with the reader comments and the site's news feed.
- Polsat News articles no longer start with the date and category line or end with a random video, the author line, the "Czytaj więcej" button and the site's upload and app banners.
- NPR articles no longer show the section label, the anti-fraud footer or the tags, and the date and time are no longer run together.
- SVG icons without a width and height that are drawn from an external sprite file are removed. They were stretched to the full width of the reader.

## 1.0.3 — 2026-12-19

- Kommersant articles no longer start with the market-index ticker or end with the tags and author card.
- Markdown output renders a table that has no header row and opens every row with a `<th>`, such as a label and value metadata table, as a `- **Label**: value` list. As a GFM table, its first row was shown as the column header.
- Markdown output keeps `<details>` blocks as `<details>` and `<summary>` tags around a Markdown body, so an app can show them collapsed. They used to become plain blocks.
- Markdown output escapes tag-like text in complex tables, so article text cannot be read as HTML tags.
- `KleadMetadata.fromSiteProfile` is also true when generic extraction returns short text that contains the page's full schema.org `articleBody`. Short news flashes, such as ynet's, now count as complete content on sites without a profile.
- Bluesky posts keep their attached images, and posts with only images are extracted.
- Wix Blog posts show full-size images instead of blurred placeholders and Giphy GIFs instead of a dead video, keep line breaks inside paragraphs and quotes, and no longer start with the author, dates and reading time.
- The Independent articles no longer show the share and comments icons under the date or "open image in gallery" buttons on photos.
- Links no longer end with a screen-reader label such as "Opens in a new window".
- Spiceworks articles no longer end with the category line, author card and community banner.
- Markdown output keeps the lists, tables and code blocks of captioned figures without an image. Only the caption was kept.
- Lazy-loaded images with an inline PNG, JPEG or WebP placeholder show the real image.
- SVG icons that only point at a sprite missing from the extracted content are removed. Each left a 300×150 blank box.
- Extracted content no longer includes the "Follow on Google" widget of Engadget and other Static Media sites.
- Extracted content no longer includes AAWP affiliate product boxes, WordPress reply count links, Google News follow buttons, or toggle switch labels. Text blocks lose fixed heights, so reflowed content cannot overlap what follows.
- Download link lists, prose paragraphs about commenting, and article bodies that embed a recommendation module mid-text are kept. Blocks misplaced directly inside a list render with the item before them.
- Comment sections that claim the main landmark and WordPress comment articles no longer take over post selection, and a body fallback to `<main>` narrows to its lone article.
- Improved extraction for SEC EDGAR filing index pages, 24sata, Ultimate Guitar, BNT News, Car and Driver, The New Stack, Spiegel, NU.nl, Interia, blog.google, n-tv.de, GameRant, TRT Haber, Metropoles, Jianshu, cnBeta, Business Insider video pages and Sportskeeda.

## 1.0.2 — 2026-11-20

- Fixed exceptions from `parseHtml` on a few small malformed pages, and parses that could take seconds to hours on hostile markup: long CSS values, nested links, crafted Reddit comment ids, many comments, cells, footnotes, images, tables, line breaks or sibling elements. Long-running loops now check for cancellation, so a cancelled parse stops promptly.
- Extractor matching, retries and word counting do less work on every page.
- `KleadContent` and `KleadResult` print content lengths and debug keys from `toString()` instead of the whole article.
- Gitweb commit and commitdiff pages keep the commit message and diffs as code blocks with their indentation, without the gitweb navigation and footer.
- Hearst magazine sites such as Men's Health and Esquire no longer show advertisement breaks, Pinterest buttons, Watch Next videos, Readers Also Read lists, or a second copy of each product title.
- Extracted content no longer includes icon-only share links, script links, separator SVGs, or the headings of trailing widgets left empty after cleanup. Label and value spans laid out side by side are kept apart.
- Link lists introduced by article prose, and the last link list of labeled index pages, are kept.
- Pages whose main landmark wraps only the site navigation now find the post body. Absolutely positioned image wrappers return to normal flow.
- Improved extraction for X posts and articles, Framer CMS pages, Sportskeeda, DIYPhotography, Rockstar Games video pages and Prothom Alo.

## 1.0.1 — 2026-11-09

- Extracted content no longer includes dialogs, tooltips, skip links, Google preferred-source buttons, text role buttons, or Google AdSense slots and the blank space they reserve.
- In-article link lists and document download links are kept.
- Short LiveJournal posts no longer fall back to the whole page body.
- Improved extraction for ABC News sport articles, Al Jazeera, GameSpot video pages, Grawlix webcomics, Nixers newsletter archives, Realtor.com, Supercar Blondie, The Hindu and Times of India, including lazy-loaded images and WP YouTube Lyte embeds.

## 1.0.0 — 2026-11-01

- First stable release. The public API now follows semantic versioning.
- `KleadMetadata.fromSiteProfile` reports whether a site extractor chose the content. Apps that reject short results can keep short posts from known sites, such as a Reddit image post or a GitHub tag page.

## 0.0.1-alpha12 — 2026-10-22

- Fixed crashes on iOS and other Kotlin/Native targets when pages nest markup, JSON-LD or JSON data very deeply, or contain long hyphenated text or oversized `lang` attributes. These overflowed the stack and terminated the host app. Content nested more than 64 levels deep is now flattened to its text, and debug output reports it as `depthLimitedSubtrees`.
- Site extractors that fail on unexpected markup now fall back to generic extraction instead of throwing from `parseHtml`.
- Fixed parses that could take minutes on pages with many empty wrappers, long runs of line breaks, `<hr>` separators, hidden elements, images, permalink anchors, footnotes or comment threads.
- The sanitizer now removes `<link>` and `<meta http-equiv>` elements from the content, and allows `data:image/` URLs only where an image is loaded.
- Markdown output keeps links and images whose URLs contain spaces, `|`, a bare `%` or other characters browsers tolerate, percent-encoding them instead of dropping the link.
- Chinese and Japanese text is counted as words for content detection, so short CJK articles no longer run every retry pass.

## 0.0.1-alpha11 — 2026-10-13

- Pages whose main landmark holds almost no text, such as video pages, now return no content instead of the whole page body with skip links, header logo markup, menus, and footer. Apps can fall back to the feed text instead. Pages with no main landmark still fall back to the body.

## 0.0.1-alpha09 — 2026-10-01

- Improved extraction performance on large documents with iterative DOM copying, fewer temporary document allocations, and bulk child transfers.
- Improved article selection and clutter removal for ApX, GitHub repositories, X, Medium, Hashnode, Blogger, Tunjid, Finanzen, and other publishers.
- Added newsletter profiles and generic layout cleanup for unrecognized Kill the Newsletter templates.
- Preserved reader theme styling, code blocks, inline word spacing, footnotes, list layout, and SVG illustrations.
- Improved Motor1 gallery images and MacStories interactive-chart fallbacks, and removed empty image wrappers that reserve blank space.

## 0.0.1-alpha07 — 2026-09-07

- Improved article extraction across ANSA, CHIP, Corriere, DDay, Geopop, HDmotori, Il Fatto Quotidiano, Il Sole 24 Ore, iPhoneItalia, iSpazio, Macitynet, Reuters, Sky TG24, SmartWorld, and Tom's Hardware by removing promotional, recommendation, moderation, and footer clutter.
- Improved lazy-loaded image handling and preserved compact inline suggestion links in extracted articles.

## 0.0.1-alpha06 — 2026-09-01

- Fixed Android compatibility when consuming Klead from apps compiled against newer Android SDKs. Klead no longer emits calls to Java `List.removeLast()`, preventing crashes on Android 14 and earlier and clearing Google Play's Kotlin incompatibility warning.
