# Test report

Executed 2026-12-28 with `./gradlew clean build --no-daemon` on the PR #2 branch. All tests pass.

## Totals

| Module | Tests | Failures | Skipped |
|---|---|---|---|
| `core` | 39 | 0 | 0 |
| `platform-jvm` | 2 | 0 | 0 |
| `desktop` | 3 | 0 | 0 |
| **Total** | **44** | **0** | **0** |

The original ZIP had 14 `@Test` methods, none executed. They now compile and pass, and the suite has
grown to 44 tests across three modules.

## Breakdown

### `core` — `CoreTest` (14)

Gradient descent outcomes, determinism, input rejection, regression maths, evidence rules, question-bank
integrity, the offline tutor and abstention, full reassessment for every category, and the evidence to
source tie.

### `core` — `ProgressTest` (5)

- `snapshotRoundTripsThroughJson`
- `savedStateRoundTripsThroughStorage` (round-trips through an in-memory `ProgressStorage`)
- `missingStorageLoadsAsNull`
- `unsupportedVersionIsRejected`
- `corruptedAnswerIsRejected`

The JVM file adapter is covered separately in `platform-jvm`.

### `core` — `VisualizationTest` (6)

Regression line endpoints, data pairing, loss-curve sampling, descent path vs run, pixel y-flip, and
bounds handling for flat data.

### `core` — `InteractionTest` (4)

- `selectionWrapsAround`
- `wrongAnswersLeadToRemediationThenRecovery` (diagnose, remediate, reassess, recovered, done)
- `correctAnswersSkipRemediation`
- `progressAdvancesAcrossCategories`

### `core` — `AiTutorTest` (10)

- `acceptsReplyThatCitesSource`
- `rejectsReplyWithWrongCitation`
- `rejectsErrorAndMalformedResponses`
- `sendsModelAndSourceInRequestWithoutProviderKey` (no `Authorization` header; model and source in body)
- `sendsOnlyTheOptionalAppToken`
- `proxyConfigRequiresSecureEndpoint` (HTTPS, or localhost HTTP only)
- `providerKeyIsNeverReadFromClientConfig` (a `CONCEPTFORGE_TUTOR_API_KEY` is ignored)
- `timeoutFallsBackToTheOfflineNote`
- `offlinePathNeedsNoModel`
- `cancellationPropagates`

These use a fake `TutorTransport`, so no network or real credentials are needed.
`timeoutFallsBackToTheOfflineNote` uses a 50 ms timeout against a 300 ms transport and asserts the
deterministic offline note is returned.

### `platform-jvm` (2)

- `JvmFileStorageTest.writesAndReadsNestedFile` (real temp file)
- `JavaHttpTransportTest.postsAndReturnsStatusAndBody` (real local `HttpServer` on `127.0.0.1`)

These exercise the actual JVM adapters, not mocks.

### `desktop` — `RenderTest` (3)

Renders the scatter and loss charts into offscreen `BufferedImage`s and asserts visible pixels, plus an
empty-data safety check.

## Coverage

### `core` (JaCoCo)

| Counter | Covered | Missed | Coverage |
|---|---|---|---|
| Line | 426 | 57 | **88.2%** |
| Instruction | - | - | **84.7%** |
| Branch | 324 | 188 | **63.3%** |

### `platform-jvm` (JaCoCo)

Line coverage **100%** (15/15); branch 75.0% (3/4).

Reports: `core/build/reports/jacoco/test/html/index.html` and
`platform-jvm/build/reports/jacoco/test/html/index.html`.

## Reproduce

```bash
./gradlew clean build --no-daemon
./gradlew :core:jacocoTestReport :platform-jvm:jacocoTestReport --no-daemon
# raw results
cat core/build/test-results/test/*.xml
cat platform-jvm/build/test-results/test/*.xml
```
