# AGENTS.md

Klead is a Kotlin Multiplatform library that extracts the main content of a web page as Markdown and cleaned HTML, for JVM, Android, iOS and macOS. FeedFlow and ReaderFlow use it from Maven Central.

## Gate

Before handing off, `./gradlew check -q --console=plain` must pass: it runs Detekt, the tests of every target this host builds, and the documentation checks. There is no CI on pull requests or pushes, so it must also pass on a Mac on the exact commit before that commit is pushed to main. While iterating, `./gradlew jvmTest -q --console=plain` is the quick loop.

## Docs

The README's Verification section and `docs/` describe how the project works today. Open `docs/markdown-policy.md` before changing Markdown output, and `docs/benchmarking.md` before touching benchmarks or their budgets. `ai-notes/` holds historical plans and notes that may no longer match the code.

## Gotchas

- A page that extracts badly becomes a portable regression through the `klead-regression-fix` skill: `scripts/capture-site-regression` freezes the input before the fix, `scripts/update-site-regression` refreshes the expectations after it.
- Parser tests and fixtures go in `commonTest`, so every target runs them. `jvmTest` holds only JVM tooling: reflection, docs checks, fixture maintenance, snapshot writing.
- `performance-core.txt` is a frozen benchmark cohort. Don't add ordinary regression fixtures to it; change it only as a benchmark-suite revision that recalibrates every platform baseline in the same change.
- Changes from Defuddle are ported by hand, choosing what applies to Klead. Keep `KNOWN_PORT_DIFFERENCES` empty and record each intended divergence as a test in `FootnoteFormatTest`.
- The public API follows semantic versioning from 1.0.0; extraction output may still change in minor and patch releases. `CHANGELOG.md` keeps an `## Unreleased` section that release prep dates.
