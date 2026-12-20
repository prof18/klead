# Markdown Output Policy

Markdown is generated directly from the standardized portable Ksoup DOM using Kotlin code.

The production pipeline does not use flexmark HTML-to-Markdown conversion.

Output rules:

- fenced code preserves literal backticks and code syntax; fence length expands when needed
- deterministic block spacing
- paragraph lines that open with block syntax (`- `, `+ `, `2026. `, `# `, `>`) get a backslash, so a
  dialogue dash or a leading number stays text instead of becoming a list, heading or quote
- one final newline for non-empty Markdown
- relative links and images resolved against the source URL
- dangerous links rendered as text or skipped
- simple rectangular tables emitted as GFM tables
- complex tables emitted as readable text fallback
- tables with no header row whose rows each open with a `th` emitted as `- **Label**: value` list items
- callouts emitted as Markdown alert blockquotes
- `<details>` emitted as literal `<details>` and `<summary>` tags on their own lines around a
  Markdown body. The `open` attribute is kept and the summary is HTML-escaped plain text. Blocks
  inside list items and table cells, with an image in the summary, or without a body are emitted as
  plain content
- footnotes emitted as Markdown footnote definitions
- image captions emitted as italic Markdown
- footnote punctuation and spacing follow Klead's deterministic formatting rules
- math `data-latex` emitted as Markdown math text without conversion/rendering guarantees

Recognized newsletter templates are reduced to editorial content before Markdown
conversion. Email mastheads, subscription controls and explicitly sponsored
modules are omitted; editorial sections, links and images remain in reading order.
Presentation tables are flattened without repeating nested cell text. Tables that
carry data retain their rows and cells and follow the normal table output rules.

Unrecognized newsletters get a narrower, layout-only cleanup. It runs only for
`kill-the-newsletter.com` sources (exact host of the source URL, not canonical
metadata) when no extractor produced a result and the selected content contains a
`table[role=presentation]`. It runs after the removal pipeline and extractor
post-processing, and before final standardization, so hidden elements are already
gone. Presentation tables become `div`s (rows, groups, captions and cells keep
their attributes and IDs); code, SVG/MathML, tables without the presentation role
and `col`/`colgroup` tables are left untouched. Unknown template chrome such as
mastheads, sponsors and footers can remain, and layout tables without the
presentation role are not guessed.
