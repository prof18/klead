# Klead

Klead is a Kotlin Multiplatform library that extracts the main content from web
pages. You give it a page's HTML and source URL. Klead removes navigation, ads,
related-content blocks, and other clutter, then returns clean Markdown, cleaned HTML,
or both, depending on the outputs you request.

Klead supports JVM, Android, iOS, and native macOS on Apple silicon and Intel. Kotlin
deprecates the `macosX64` target as of 2.3.20, so Intel native support is
transitional.

## Installation

Klead is published on Maven Central. Add the dependency to the source set that uses
Klead:

```kotlin
commonMain.dependencies {
    implementation("com.prof18:klead:1.0.2")
}
```

## Features

Klead extracts the main article content and metadata from static HTML, and it removes
common page clutter and unsafe markup along the way. One parse can return Markdown,
cleaned HTML, or both. Custom extractors add handling for specific domains without
affecting other sites. Your shared Kotlin code calls the same API on every supported
JVM, Android, iOS, and macOS target.

## Inspiration and credit

Klead is heavily inspired by [Defuddle](https://github.com/kepano/defuddle), a library
that extracts readable content from web pages. Much of Klead's development started from
Defuddle's ideas, extraction behavior, and fixture corpus, and used them as the
reference. Many thanks to Steph Ango and the Defuddle contributors for their work.

## Usage

```kotlin
suspend fun renderArticle(html: String, url: String): String {
    val result = Klead.parseHtml(
        html = html,
        url = url,
        options = KleadOptions(outputs = setOf(KleadOutput.MARKDOWN)),
    )
    return result.content.requireMarkdown()
}
```

The result also exposes page metadata through `result.metadata`:

- `language` is nullable. It contains the page's declared language in normalized form
  (for example, `it` or `it-IT`) when the source provides an unambiguous, valid
  declaration.
- `fromSiteProfile` is true when a site extractor chose the content, or when generic
  content detection returned short text that contains the page's full schema.org `articleBody`.
  A short result with this flag set is the page's real content.

To request both Markdown and cleaned HTML, list both outputs:

```kotlin
suspend fun parseArticle(html: String, url: String): KleadResult =
    Klead.parseHtml(
        html = html,
        url = url,
        options = KleadOptions(
            outputs = setOf(KleadOutput.MARKDOWN, KleadOutput.HTML),
        ),
    )
```

With `debug = true`, the result's `debug` map reports what the parse removed and how
long it took:

```kotlin
suspend fun renderWithDebug(html: String, url: String) {
    val result = Klead.parseHtml(
        html = html,
        url = url,
        options = KleadOptions(
            outputs = setOf(KleadOutput.MARKDOWN),
            debug = true,
        ),
    )

    val removals = result.debug["removals"] as? List<*>
    val parseTimeMillis = result.debug["parseTimeMillis"] as? Long
    removals?.forEach(::println)
}
```

A custom extractor adds content and removal selectors that apply only to its own
domains, so those selectors never run on other sites:

```kotlin
object MyExtractor : Extractor {
    override val id = "my-site"
    override val domains = setOf("example.com")
    override val contentSelectors = listOf("article.story")
    override val postContentRemoveSelectors = listOf(".related-widget")
}

suspend fun renderStory(html: String): String {
    val result = Klead.parseHtml(
        html = html,
        url = "https://example.com/story",
        options = KleadOptions(
            outputs = setOf(KleadOutput.MARKDOWN),
            customExtractors = listOf(MyExtractor),
            debug = true,
        ),
    )
    return result.content.requireMarkdown()
}
```

## Scope

Klead takes static HTML and its source URL as input. It does not fetch pages, so the
caller must provide both.

- Clean Markdown is the primary output. Klead returns cleaned HTML when you request it
  through `KleadOptions.outputs`.
- `parseHtml` is a suspend function only. It runs CPU-heavy parsing on an internal
  dispatcher.
- Blocking callers own their blocking boundary. For example, they can call the suspend
  API from their own `runBlocking` scope.
- Domain-scoped extractors can guide content selection and cleanup before the generic
  fallback pipeline runs.
- The production pipeline never executes JavaScript and never loads a WebView, a
  browser DOM, GraalJS, or Compose UI. It converts HTML to Markdown with its own code
  instead of flexmark.
- Klead preserves math source data where practical. MathML and LaTeX conversion and
  rendered math fidelity are out of scope.

## Verification

Portable parser tests, the upstream fixture corpus, and new site regressions live in
`commonTest`, and every target's test task runs them. Only JVM reflection,
documentation, fixture-maintenance, and explicit snapshot-writing tooling stay in
`jvmTest`, because those tests exercise host tooling instead of cross-platform parser
behavior.

The project configures these Gradle gates:

```sh
./gradlew detekt -q --console=plain
./gradlew jvmTest -q --console=plain
./gradlew check -q --console=plain
```

`check` runs Detekt, the tests, and the documentation checks. The Detekt setup starts
from Detekt's default Kotlin rule configuration and adds ktlint formatting rules.

To turn a broken live page into a portable regression, use the shared
`klead-regression-fix` skill. It wraps two scripts:

1. Before the engine fix, `./scripts/capture-site-regression '<url>' <name>` freezes
   the input HTML and records the current Markdown and cleaned-HTML output.
2. After the fix, `./scripts/update-site-regression <name>` regenerates both
   expectations from the same frozen input HTML.

## Documentation

- [Markdown output policy](docs/markdown-policy.md)
- [Security policy](docs/security-policy.md)
- [Cross-platform benchmarking](docs/benchmarking.md)

## Cross-platform regression benchmarks

Klead benchmarks the complete extraction pipeline on JVM, Android, iOS Simulator, a
physical iPhone, and macOS. Each run reports two cohorts of fixtures:

- The [frozen 56-article performance core](src/commonTest/resources/fixtures/regressions/performance-core.txt)
  stays fixed, so its total throughput, p95 article latency, and slowest article are
  comparable between runs and serve as the regression gates.
- The growing real-world regression corpus reports the current mean, p50, p95,
  worst-case, and input-size throughput. Klead does not count fixtures added to this
  corpus as a parser slowdown.

To run the complete suite, connect an Android device and an iPhone, then run:

```shell
./scripts/run-regression-benchmarks
```

The current reference results for the stable performance core are:

| Platform | Core pass | p95 article | Slowest article | Core budget |
|---|---:|---:|---:|---:|
| JVM | **848 ms** | 46 ms | 55 ms | 1,100 ms |
| Android | **12,930 ms** | 669 ms | 944 ms | 17,000 ms |
| iOS Simulator | **3,347 ms** | 166 ms | 237 ms | 4,000 ms |
| iOS device | **2,798 ms** | 132 ms | 197 ms | 4,000 ms |
| macOS | **3,341 ms** | 168 ms | 239 ms | 4,000 ms |

The core pass is one complete pass over all 56 stable fixtures. The p95 and slowest
values are per-article medians across repeated passes. Results depend on the target,
so compare later runs on the same target instead of comparing platforms with each
other.

The runner does one warm-up pass and five measured passes. It then writes the unified
schema-v2 report to `build/reports/benchmarks/regression-corpus/latest.json`.

The [benchmarking guide](docs/benchmarking.md) covers metric definitions, dated
reference results, device setup, repeated runs, and individual platform commands. The
tracked [platform budgets](benchmarks/regression-corpus-baselines.properties) file is
the machine-readable source for the stable-core gates.

## License

Klead is released under the [Apache License 2.0](LICENSE). The vendored Defuddle test
fixtures keep their original MIT attribution, listed in
[Third-party notices](THIRD_PARTY_NOTICES.md).
