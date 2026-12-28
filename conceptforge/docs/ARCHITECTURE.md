# Architecture

Three shipped modules plus one planned:

```
core/         pure Kotlin learning engine (no UI). No java.net or java.nio.file imports.
platform-jvm/ JVM adapters: JavaHttpTransport and JvmFileStorage (desktop/tests).
desktop/      Swing reference client (charts, controller-style keys, save/load).
pico-app/     PICO OS 6 spatial front-end (plan only; needs the SDK).
```

The rule is: **all logic lives in `core`; clients only render `QuizView` and translate input.**

## `core`

| File | Responsibility |
|---|---|
| `Diagnostic.kt` | Misconception enum, 20 questions (2 diagnostic + 2 reassessment per category), evidence rules R0–R8, statuses, transition log, `snapshot()` / `restore()` |
| `GradientDescent.kt` | 1-D gradient descent with outcome classification; MSE, gradient, and `train` for y = w·x + b |
| `Tutor.kt` | Curated sources, `TutorReply` (Grounded/Abstain), offline `tutorFor`, async `tutorForAsync` |
| `Transport.kt` | `TutorTransport` interface + `HttpResult`; no socket code in core |
| `ProxyTutor.kt` | `ProxyConfig`, `AsyncTutor`, `GroundedTutor`: proxy call, source-ID validation, timeout/cancellation, offline fallback |
| `ProgressStorage.kt` | `ProgressStorage` interface (JVM/Android adapters) |
| `Progress.kt` | Versioned, serializable `ProgressState` and `ProgressStore` (JSON, storage-agnostic) |
| `Visualization.kt` | Chart data: scatter, regression line, loss curve, descent path, bounds, pixel mapping |
| `Interaction.kt` | `InputAction`, `Phase`, `QuizView`, `QuizController` state machine, async tutor refresh |
| `Demo.kt` | Console demo |

### Data flow

```
QuizController ──answer()──▶ Diagnostics ──rule()──▶ Status/Report ──tutorFor()──▶ TutorReply
      │                         │                                                  │
      └──────── view(): QuizView (question, selection, message, status, tutor) ◀────┘
```

`QuizController` owns navigation: ask round-1 questions → review → (if a gap) remediation + tutor →
round-2 questions → review → next category → done. It never lets a client mutate diagnostics directly.

### Evidence rules (unchanged prototype heuristics)

First attempt per question counts. R0 none → `NOT_ASSESSED`; R1 one correct → `INSUFFICIENT_EVIDENCE`;
R2 two correct → `NO_GAP_INDICATED`; R3 one misconception answer → `POSSIBLE_GAP`; R4 two →
`EVIDENCE_SUPPORTED`; R5 mixed → `NEEDS_REASSESSMENT`. After study: R6 gap again; R7 two new correct →
`RECOVERED`; R8 one new correct → `NEEDS_REASSESSMENT`. Confidence is the share of latest-round answers
showing the misconception, `null` under two answers. These are transparent heuristics, not calibrated
psychometrics.

### Grounding and the AI tutor

`tutorFor(report)` builds a deterministic offline note from the learner's specific wrong options plus
the curated source. `tutorForAsync(report, tutor)` optionally asks an `AsyncTutor` (a `suspend`
interface): the reply is used **only** when it cites the same source ID, otherwise the offline note is
kept. `GroundedTutor` calls a configurable backend proxy that speaks the OpenAI `/chat/completions`
shape; the proxy holds the provider key, so the client never embeds one. It enforces the citation
rule, wraps the call in `withTimeout`, propagates cancellation, and returns `Abstain` on timeout/error
so the caller keeps the offline note. Without `CONCEPTFORGE_TUTOR_PROXY_URL` the app is fully offline.
See [ANDROID_COMPATIBILITY.md](ANDROID_COMPATIBILITY.md) for the proxy contract.

### Persistence

`ProgressState` (version 1) stores answers (question, misconception, option), the studied set, and the
transition log. Enums are stored by name. `Diagnostics.restore` re-derives correctness from the
question bank and rejects unknown questions/options and unsupported versions. `ProgressStore`
serializes to JSON and delegates I/O to a `ProgressStorage`; core has no filesystem dependency. The
JVM adapter (`JvmFileStorage`) writes `~/.conceptforge/progress.json` for desktop/tests; Android
implements the same interface with `context.filesDir`.

### Visualization

`Visualizations` produces plain data (points and samples) and a pixel mapping that flips the y-axis.
The desktop module draws it with Java2D; a PICO module would draw the same data with a Compose
`Canvas`. Because the data layer is pure, it is tested without a renderer, and the renderer is tested
by painting into an offscreen image.

## `desktop`

`ConceptForgeFrame` binds `QuizController` to Swing widgets, maps arrow keys/Enter to `InputAction`,
and draws two charts with `Charts`. `ChartsPanel` shows a regression fit and a gradient-descent loss
path. `Snapshot.kt` captures a screenshot on a virtual display (documentation only).

## Gradient descent demo

On `(t-3)^2` the error is multiplied by `(1 - 2·rate)` each step, so `rate = 1` oscillates and
`rate > 1` diverges. This is why the learning-rate misconception is diagnosable and demonstrable.

## Android compatibility

The core is Android-safe: no `java.net`/`java.nio.file` imports, a `suspend` tutor interface with
timeout and cancellation, and a storage interface instead of file I/O. The JVM implementations live in
`platform-jvm`. See [ANDROID_COMPATIBILITY.md](ANDROID_COMPATIBILITY.md).

## PICO mapping

The PICO spatial UI reuses `QuizController` and `Visualizations` unchanged. See
[../pico-app/README.md](../pico-app/README.md) for the widget mapping and input translation.
