# Known limitations

Honest boundaries as of 2026-12-26.

## Not built here

- **PICO spatial app.** Blocked on the PICO Spatial SDK, PICO Emulator or OS 6 headset, and Android
  Studio. The plan and integration contract are in `pico-app/README.md`.
- **Live AI tutor.** The async proxy client and its source-citation, timeout, cancellation and
  fallback paths are tested against a fake transport. No backend proxy was deployed and no real model
  endpoint was called. The client embeds no provider key.
- **GitHub-hosted CI.** On the fork, both workflows passed at `f25941b`. On the parent PR #2 the runs
  are `action_required` (fork-PR approval); this account has only read access there, so approval
  returned 403. A maintainer must approve them.

## Prototype choices, not validated measurement

- The five categories, the 20 questions, and rules R0–R8 are a transparent prototype. Confidence is a
  simple share of answers, not a calibrated psychometric estimate.
- One reassessment round per category, with two questions each. No spaced repetition, no adaptive
  difficulty.
- The desktop app is a 2-D reference client. It exercises the same `QuizController` and charts a PICO
  app would, but it is not the spatial UI.

## Grounding boundary

- The AI adapter checks that a reply **cites the supplied source ID**. That proves the model named the
  right source; it does **not** prove every sentence is entailed by it. This is the same limitation
  ProofPath documents.
- Curated source notes were checked against Google Machine Learning Crash Course pages on 2026-12-26,
  but the pages were read as text, not archived.

## Engineering

- Line coverage on `core` is 88.2% (branch 63.3%); `platform-jvm` line coverage is 100%. The uncovered
  paths are mostly error branches and the interactive console demo.
- The core no longer does file I/O: a `ProgressStorage` adapter is required per platform. The JVM
  adapter is included; the Android adapter is a few lines against `context.filesDir`.
- No accessibility, localization, or telemetry.
- The `desktop` module has no UI tests beyond offscreen chart rendering; it is a reference client, not
  the graded deliverable.
