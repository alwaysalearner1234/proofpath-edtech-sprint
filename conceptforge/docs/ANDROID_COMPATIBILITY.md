# Android compatibility record

Date: 2026-12-28. Branch: PR #2 (`conceptforge`). Base: `7f61c4e`.

The original core was JVM-only in four places: a `java.net.http` transport, a synchronous tutor
interface, `java.nio.file` persistence, and an `apiKey`-bearing config. This record describes the
refactor that removes them, the evidence that it works on the JVM, and exactly what remains for
Android/PICO.

## Module graph

```
core/         pure Kotlin. No java.net, java.nio.file or java.io.File imports.
platform-jvm/ JavaHttpTransport (java.net.http) and JvmFileStorage (java.nio.file).
desktop/      Swing client; depends on :core and :platform-jvm.
pico-app/     PICO integration plan (Android adapters still to be written).
```

`core` depends only on `kotlinx-serialization-json` and `kotlinx-coroutines-core`.

## Fix 1 — JVM HTTP transport behind a core interface

Before: `core/TutorHttp.kt` imported `java.net.http.HttpClient`, so the reusable module could not run
on Android without shipping JVM networking.

After: `core/Transport.kt` defines `TutorTransport`; the only JVM implementation is
`platform-jvm/JavaHttpTransport.kt`. Android can pass OkHttp/Ktor/`HttpURLConnection` without touching
core.

```kotlin
fun interface TutorTransport {
    fun post(url: String, headers: Map<String, String>, body: String, timeoutMillis: Long): HttpResult
}
```

## Fix 2 — asynchronous tutor with cancellation and timeout

Before: `ExplanationModel` and `OpenAiCompatibleTutor.explain` blocked the caller on the network.

After: `AsyncTutor.explain` is a `suspend` function. `GroundedTutor` runs the transport on
`Dispatchers.IO`, wraps it in `withTimeout(timeoutMillis)`, rethrows external cancellation, and turns a
timeout or transport error into `TutorReply.Abstain`. `tutorForAsync` keeps the deterministic offline
note when the model abstains, so the UI always has text.

```kotlin
interface AsyncTutor {
    suspend fun explain(prompt: String, source: Source): TutorReply
}
```

`QuizController.refreshTutor(asyncTutor)` upgrades the note after the synchronous offline note is shown.
The desktop client calls it from a `CoroutineScope`; an Android client calls it from `lifecycleScope`,
so cancellation follows the lifecycle. Verified by `AiTutorTest.timeoutFallsBackToTheOfflineNote`,
`offlinePathNeedsNoModel` and `cancellationPropagates`.

## Fix 3 — platform storage adapter

Before: `ProgressStore.save/load` took a `java.nio.file.Path`.

After: `core/ProgressStorage.kt` defines `read()/write()`; `ProgressStore` only serializes. The JVM
adapter is `platform-jvm/JvmFileStorage.kt`; core tests use an in-memory `MemoryStorage`. Android
implements:

```kotlin
class AndroidFileStorage(private val context: Context) : ProgressStorage {
    private val file = File(context.filesDir, "progress.json")
    override fun read(): String? = file.takeIf { it.exists() }?.readText()
    override fun write(text: String) { file.writeText(text) }
}
```

Verified by `ProgressTest.savedStateRoundTripsThroughStorage`, `missingStorageLoadsAsNull`, and the
`platform-jvm` `JvmFileStorageTest`.

## Fix 4 — no embedded key, proxy + offline fallback

Before: `TutorConfig` carried an `apiKey` and sent `Authorization: Bearer <provider key>` from the
client.

After: `ProxyConfig` has no provider-key field. The client posts to a configurable backend proxy that
adds the provider key server-side. `ProxyConfig.appToken` is optional proxy auth, from secure storage
or environment, never source. The endpoint must be HTTPS (plain HTTP only on localhost). Without a
configured proxy, the app is fully offline.

Proxy contract:

- Request: OpenAI chat-completions JSON (`model`, `temperature`, `messages`) built by `GroundedTutor`.
- Proxy adds the provider key and forwards to the provider.
- Response: the provider's JSON, unchanged.
- Client trusts the reply only if it contains `SOURCE: <sourceId>`.

Verified by `AiTutorTest.sendsModelAndSourceInRequestWithoutProviderKey` (no `Authorization` header),
`sendsOnlyTheOptionalAppToken`, `proxyConfigRequiresSecureEndpoint`, and
`providerKeyIsNeverReadFromClientConfig` (a `CONCEPTFORGE_TUTOR_API_KEY` in the environment is ignored).

A source scan on this commit finds no provider key in `*.kt`, `*.kts`, `*.xml` or `*.properties`; there
is no Android `BuildConfig`, `strings.xml` or `assets/` in the repository.

## Verification (JVM, this container)

| Check | Result |
|---|---|
| `./gradlew build --no-daemon` | BUILD SUCCESSFUL, 20 tasks |
| Tests | 42 passed: core 37, platform-jvm 2, desktop 3 |
| Core coverage (JaCoCo) | line 88.2% (426/483), branch 61.7% (316/512), instruction 84.1% |
| `platform-jvm` coverage | line 100% (15/15) |
| Core JVM imports (`java.net`, `java.nio.file`, `java.io.File`) | none |

## What remains for Android/PICO

- An Android `TutorTransport` (e.g. OkHttp) and the `AndroidFileStorage` above, in the PICO sample.
- The PICO Spatial UI binding (Compose `Canvas`, `DefaultWindowContainer`, controller/gaze mapping).
- The PICO runtime gate (emulator/headset APK, logcat, screenshot, SHA-256) is **not** done here; this
  container has no `/dev/kvm`, GPU, Android Studio, PICO SDK or emulator. See
  [FEASIBILITY_REPORT.md](FEASIBILITY_REPORT.md#hardware-diagnostic-this-build-machine-2026-12-28).
