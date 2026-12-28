# Contributing to qrcode-kotlin

First off: thank you for considering contributing! 🎉 This project exists because
people wanted good-looking QR codes from Kotlin code — on any platform — and it
grows every time someone shares an idea, a bug report, a test, or a fix.

Contributors of all experience levels are welcome. You don't need to be a Kotlin
expert to help: documentation fixes, issue triage, example projects, and small
bug fixes are all genuinely valuable contributions, and we're happy to help you
learn along the way.

## Code of Conduct

This project follows the [Contributor Covenant](CODE_OF_CONDUCT.md). In short:
be kind, assume good faith, and critique code — never people. We want an
inclusive community, so please be patient with different backgrounds,
experience levels, and communication styles. Questions that might sound
"basic" are never a burden; they usually point at something we can make clearer.

## Ways to contribute

- **Report bugs** using the bug report issue template. A minimal reproducer (payload, settings, platform, expected vs.
  actual) makes everyone's day.
- **Suggest features** with the feature request template.
- **Improve documentation, examples, or tests.**
- **Pick up a fix.** If an issue looks interesting, comment that you'd like to
  work on it so we can avoid duplicate effort.

## Project orientation

qrcode-kotlin is a **Kotlin Multiplatform** library. The core QR encoding lives
in `commonMain`; platform source sets exist only for genuinely platform-specific
rendering backends. Current targets include JVM, Android, JS (browser), and the
Apple family (iOS/tvOS — these require macOS to build and test).

Two guiding principles:

1. **ZXing and ISO 18004 are the reference for correctness.** When this library
   diverges from ZXing's output, the library is likely wrong. Styling (colors,
   shapes, anti-aliasing) may differ — the module matrix, encoded bytes, and
   scanner-decodability must not.
2. **Deterministic across platforms.** Equivalent input and settings must
   produce identical QR symbols and, at identical rendering parameters,
   identical pixels on every supported target.

## Development setup

- Use a recent **Temurin JDK** (17+ is fine for running Gradle; the build
  manages its own toolchains for compilation and tests).
- Use the Gradle wrapper — `./gradlew` (not a system-wide Gradle) — so everyone
  builds with the same version.

Handy commands:

```bash
./gradlew build          # full build
./gradlew jvmTest        # JVM tests (fastest feedback loop)
./gradlew :jvmTest --tests "qrcode.SomeTest"   # one test class
```

Apple targets require macOS; JS/Wasm test tasks may be disabled in the build.
If you can't run a target's tests locally, that's okay — just say so in your PR
and we'll help validate.

## Making a change

- **Every change needs tests.** New code and behavior changes must ship with
  automated tests in the same pull request. Prefer tests in `commonTest` so the
  same behavior is exercised on every target; add platform-specific tests only
  when the behavior is genuinely platform-specific.
- **Keep it multiplatform.** Portable logic goes in `commonMain`; no
  platform-only APIs or dependencies in common code.
- **NO NEW LIBRARIES. This is non-negotiable.** The library ships with **zero
  third-party production dependencies**, and it must stay that way. If a feature
  seems to require an external library, either implement what you need yourself
  in `commonMain` — a QR library should own its own QR logic — or the feature
  doesn't get added. Every dependency is a maintenance burden, a transitive
  security risk, and a size cost for every consumer, so the bar for adding one
  is never met. Test-scoped dependencies are a different matter (they never ship
  to consumers), but they must stay justified and test-only as well.
  If you believe a production dependency is genuinely unavoidable, open an issue
  and discuss it **before** writing any code — but please understand the default
  answer is no.
- **Follow Kotlin conventions.** The project uses the official Kotlin code
  style; let your IDE sort the imports.
- **Document behavior changes** in `CHANGELOG.md`.
- When comparing QR output in tests, fix the variables that matter (data mode,
  error correction level, version, mask) so vectors are unambiguous, and compare
  byte/array *contents* exactly — never by identity or visual inspection.

## Pull request process

1. Fork the repo and create a branch from `main` for your work.
2. Keep each pull request focused on one concern — it makes review faster and
   history cleaner.
3. Describe what you changed and why, and note which targets you built and
   tested (e.g. "jvmTest and compileKotlinMetadata pass; Apple targets not
   run locally").
4. A maintainer will review your PR. Review feedback is a conversation, not a
   verdict — push back if you disagree, and we'll find the best answer together.

## Getting help

Stuck or unsure? Open an issue or ask in your pull request — no question is too
small. We'd rather answer twice than have someone give up.
