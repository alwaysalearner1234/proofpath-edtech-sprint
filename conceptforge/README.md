# ConceptForge

**Problem:** students get linear regression and gradient descent answers wrong for identifiable
reasons. ConceptForge diagnoses five specific misconceptions, shows the evidence, remediates, and
reassesses — with a grounded tutor and live visualizations.

![ConceptForge desktop app](docs/screenshots/app.png)

## Status

| Area | State |
|---|---|
| `core` learning engine | **Built, compiled, 39 tests passing, 88.2% line coverage** |
| `platform-jvm` JVM adapters | **Built, 2 tests passing** (`JavaHttpTransport`, `JvmFileStorage`) |
| `desktop` reference app (JVM/Swing) | **Built, 3 render tests passing, launched under Xvfb for the screenshot** |
| Gradle wrapper + CI | **Included; CI runs `./gradlew build`** |
| PICO spatial front-end | **Not built** — needs the PICO Spatial SDK, PICO Emulator / OS 6 headset, Android Studio. Plan in [pico-app/README.md](pico-app/README.md) |
| AI tutor | **Implemented and tested** as an async proxy client with an offline fallback; a live call needs a deployed proxy, with no key in the app |
| Progress saving | **Implemented and tested** via a `ProgressStorage` adapter (JVM file adapter + Android-ready interface) |

Everything under `core` and `desktop` was actually compiled and executed in this repository; the
numbers above come from the runs recorded in [evidence/execution_log.md](evidence/execution_log.md).
The one thing that is not built is the PICO headset front-end, and that is an environment blocker,
not an unfinished idea.

## What it does

- Five misconception categories: slope/intercept, residual sign, squaring in MSE, gradient update
  direction, and learning rate. Each has two diagnostic and two reassessment questions.
- Deterministic evidence rules turn answers into a status (`POSSIBLE_GAP`, `EVIDENCE_SUPPORTED`,
  `RECOVERED`, ...) with a transition log.
- Remediation plus a source-grounded tutor. The tutor abstains when no source matches, and an
  optional AI adapter is only trusted when it cites the supplied source ID.
- Regression fitting and 1-D gradient descent, with chart data for a regression scatter/line and a
  loss curve with the descent path.
- Progress saved to versioned JSON and resumed.
- A platform-agnostic `QuizController` state machine (the same one a PICO spatial UI would bind to)
  driven by four abstract input actions.

## Modules

```
core/      pure Kotlin learning engine (no UI), fully tested
  Diagnostic.kt      questions, evidence rules, statuses, snapshot/restore
  GradientDescent.kt 1-D gradient descent + linear regression training
  Tutor.kt           curated sources, abstention, offline + async note builder
  Transport.kt       platform HTTP interface (no sockets in core)
  ProxyTutor.kt      async proxy client, source-ID validation, timeout + fallback
  ProgressStorage.kt platform storage interface
  Progress.kt        versioned JSON serialization
  Visualization.kt   chart data (scatter, line, loss curve, path)
  Interaction.kt     QuizController input/state machine
  Demo.kt            console demo
platform-jvm/ JVM adapters (JavaHttpTransport, JvmFileStorage) for desktop/tests
desktop/   runnable Swing reference app (charts, controller-style keys, save/load)
pico-app/  integration plan for the PICO OS 6 spatial front-end (not built here)
docs/      audit, traceability, feasibility, build and test reports
```

## Build, test, run

Requires JDK 17. The Gradle wrapper is included, so no global Gradle is needed.

```bash
./gradlew build                 # compiles all modules, runs all 44 tests, builds jars
./gradlew :core:test            # core tests + coverage report
./gradlew :core:run             # console demo (interactive)
./gradlew :desktop:run          # Swing app (needs a display)
./gradlew :core:jacocoTestReport
```

Coverage report: `core/build/reports/jacoco/test/html/index.html`.

To regenerate the screenshot on a headless machine:

```bash
xvfb-run -a ./gradlew :desktop:screenshot
```

## Optional AI tutor

Off by default. The client calls a backend proxy that holds the provider key, so no key ships in the
app. Set `CONCEPTFORGE_TUTOR_PROXY_URL` (HTTPS, or localhost for development) and optionally
`CONCEPTFORGE_TUTOR_MODEL` and `CONCEPTFORGE_TUTOR_APP_TOKEN` (proxy auth from secure storage).
Without them the app uses the curated offline notes. See
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and
[docs/ANDROID_COMPATIBILITY.md](docs/ANDROID_COMPATIBILITY.md).

## Documentation

- [Requirements traceability](docs/REQUIREMENTS_TRACEABILITY.md) — requirement by requirement, with evidence
- [Architecture](docs/ARCHITECTURE.md) and [Android compatibility](docs/ANDROID_COMPATIBILITY.md)
- [Build report](docs/BUILD_REPORT.md) and [test report](docs/TEST_REPORT.md)
- [PICO feasibility](docs/FEASIBILITY_REPORT.md) and [PICO setup](docs/PICO_SETUP.md)
- [ProofPath audit](docs/PROOFPATH_CODE_AUDIT.md)
- [Known limitations](docs/KNOWN_LIMITATIONS.md) and [next steps](docs/IMPLEMENTATION_PLAN.md)
