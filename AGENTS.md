# Project guidance

This project is a Kotlin Multiplatform library for generating QR codes as images. Keep its memory footprint and production dependency count small; prefer shared implementations and test-only dependencies where practical.

## Clarify before implementing

- The user welcomes questions. If requirements, expected behavior, or implementation details are unclear, ask the user and resolve the doubts before implementing anything; do not guess.

## Required for every code change

- All new code and behavior changes **must have automated tests**. Add or update tests in the same change; do not treat successful compilation or a JVM-only test run as a substitute for tests.
- Prefer test-driven development: write or update tests first, verify that they fail for the expected reason where practical, then implement the change and verify that the tests pass.
- Test expected behavior and observable results, including relevant edge cases, rather than merely exercising code paths or asserting implementation details.
- New production code **must be multiplatform compatible**. Put portable logic in `commonMain`, use platform source sets only for genuinely platform-specific APIs, and do not introduce platform-only APIs or dependencies into common code.
- Prefer tests in `commonTest` so the same behavior is exercised on every supported target. Add platform-specific tests in the matching test source set when an implementation cannot be tested from common code. Ensure platform-specific production changes are tested on their platform when a suitable host is available, and report any unavailable coverage rather than implying it passed.
- Keep production dependencies minimal. A dependency needed only by tests must remain test-scoped.
- All API or behavior changes **must be documented in `CHANGELOG.md`** in the same change.

## Cross-platform QR output must be deterministic

For equivalent input and QR settings, output must match across supported platforms:

- Compare QR-symbol byte data and module patterns with **exact byte-for-byte equality**. In Kotlin tests, compare byte-array contents (for example, `contentEquals` or an equivalent matcher), not array identity. Fix or specify settings such as data mode, error correction, version, and mask when a test needs an unambiguous vector.
- For images rendered at the same dimensions and with the same colors, background, margin, and styling, compare the decoded raster pixels exactly. Disable anti-aliasing, smoothing, and interpolation in test rendering; use integer-aligned module sizes so platform rasterizers do not introduce edge differences. QR modules must occupy the same pixels on JVM, Android, iOS, and other supported targets.
- Do not require encoded image-container bytes (such as PNG files) to be identical across platforms: metadata or compression can differ. Decode them and compare dimensions and pixel values instead. Do not use visual inspection or successful decoding alone as proof of output parity.
- Include parity coverage for representative payloads (including Unicode), mode and error-correction choices, version/capacity boundaries, and image dimensions/colors where applicable. When testing a platform-specific backend, exercise that backend rather than only testing shared code.

## ZXing / ISO 18004 is the reference for correctness

For rendering and encoding correctness, treat ZXing and the ISO 18004 specification as the reference: when this
library's output diverges from ZXing's, the library is likely wrong, not ZXing. This library aims to be a QR-code
replacement for ZXing.

- Styling (colors, shapes, corner styles, anti-aliasing for aesthetics) may differ from ZXing's output.
- The module matrix, encoded byte data, and scanner-decodability must not. Minor visual differences (for example,
  anti-aliasing artifacts in rendered images) are acceptable as long as decoders recover the exact payload; differences
  in the underlying symbol data are bugs and should be fixed to match ZXing/spec behavior, with tests.

## Validation notes

- Run the narrowest relevant tests first, then the broader applicable suite. Compile and test each affected target where the local host and toolchain support it.
- Browser JS and Wasm tests may not currently be enabled in the build, and Apple targets require macOS. These limitations do not waive the testing requirement: add the tests, use available validation, and clearly state what could not be executed.
- Use Temurin JVM distributions when selecting a JVM through SDKMAN. Avoid changing project or wrapper configuration solely to work around a local test-runtime limitation.
