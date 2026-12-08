# FossWallet fork — toolchain & dependency research (2026-12-08/09)

Scope: upstream `SeineEloquenz/fosswallet` @ `f41887e` (v0.52.0 + dependabot bumps), read-only clone at
`/home/claude/seineeloquenz/fosswallet`. Experiments in `/tmp/toolchain/fw` (upstream), `/tmp/toolchain/fw2`
(newest stables), `/tmp/toolchain/fw3` (newest pre-releases). Logs: `/tmp/toolchain/*.log`.

Legend: **[V]** = verified here (maven-metadata / POM / build run / primary doc fetched today);
**[D]** = from official docs/release notes fetched today; **[I]** = inferred / from memory / community, not verified.

Environment: 2 vCPU, 7 GB RAM, Ubuntu 24.04, OpenJDK 21.0.13 (also 25.0.5 via apt, 27.0.1.1 from jdk.java.net),
Android cmdline-tools 17093898, platforms 37.0/37.1/37.2, build-tools 37.0.0.
Sandbox quirk: Maven Central (repo.maven.apache.org / repo1) answered **HTTP 429** after metadata scraping, so all builds
use an init script (`/tmp/toolchain/scripts/mirror.init.gradle.kts`) that rewrites Maven Central to Google's mirror
`maven-central.storage-download.googleapis.com`. That mirror lagged: **Coil 3.7.0 (published today 05:35 UTC) was 404
there**, so tests use Coil 3.6.3. Nothing else in the results depends on the mirror.

---

## PART A — Versions matrix

"Current" = what upstream `gradle/libs.versions.toml` / wrapper pins today.

### Build toolchain

| Component | FossWallet now | Latest stable (date) | RC / beta | Alpha / dev / nightly | Notes |
|---|---|---|---|---|---|
| Gradle | 9.9.1 | **9.9.3** (2026-11-27) [V] | none open (no 9.10 RC/milestone) [V] | 9.10.0 release-nightly 2026-12-08; **10.0.0 nightly 2026-12-06** [V] | 9.9: Kotlin DSL compiled via Build Tools API with incremental script compilation ("up to 65% faster recompilation"); 9.9.1 fixes critical version-catalog code-injection + daemon-registry security bugs; 9.9.2 four more security fixes; 9.9.3 RAM-disk regression [D]. Gradle runs on JVM 17–27 [D]. Gradle 10 "will likely require Java 21 to run the daemon" (Gradle blog) [D]. |
| AGP (`com.android.tools.build:gradle`) | 9.5.1 | **9.5.3** (2026-11-25) [V] | (9.5.0-rc02 was last RC) | **9.6.0-alpha08** (2026-12-03) [V] | 9.5: min Gradle 9.6.0, JDK 17, BT 36.0.0, max API 37; experimental backup/restore tests; 9.5.2 fixes fat-AAR resource merge and isolated-projects issue [D]. 9.6: min Gradle 9.8.2, BT 37.0.0, **default KGP 2.4.20**, AGP no longer constrains KSP, `kotlinGradlePluginVersion` pin in settings, unified coverage/test reports, on-device coverage agent, Markdown test reports [D]. Bundled R8: 9.5.29 (AGP 9.5.x) [V, mapping header]; 9.6.0-alpha16 (AGP 9.6 alpha) [V, cache]. |
| Android Studio | — | Rabbit 3 2026.2.3 (AGP ≤9.5) [D] | Rabbit 3 RC 2 | Stingray 1 2026.3.1 Canary 5 (pairs with AGP 9.6 alphas) [D/I] | |
| Kotlin (KGP, compiler, Compose compiler plugin) | 2.4.21 | **2.5.0** (2026-12-02) [V] | 2.5.0-RC2 (superseded) | **2.5.20-dev-7447** (JetBrains dev repo, 2026-12-08) [V]; 2.5.20 stable planned ~March 2027, 2.6.0 ~June 2027 [D] | 2.5.0: Wasm stable, unused-return-value checker on by default (check mode), name-based destructuring, experimental full value classes / companion extensions; fewer inference constraints; Build-Tools-API caches across a build session (5–10% faster on Ktor); compiler itself needs JDK 17; Java 28 bytecode target; **"fully compatible with Gradle 8.14–9.8.1"**, min AGP 8.8.2, direct AGP integration deprecated in favour of AGP built-in Kotlin [D]. |
| KSP | 2.3.14 | **2.3.15** (2026-12-02) [V] | — | — | KSP ≥2.3 is decoupled from Kotlin version (KSP2 only, embeds its own analysis API; POM depends on kotlin-stdlib 2.3.20) [V POM]. Docs page still says "2.3.12 supports KGP 2.3.20–2.4.x" (stale) [D]. Empirically works with Kotlin 2.5.0 and 2.5.20-dev (below) [V]. |
| compileSdk / targetSdk | 37 / 37 | platforms 37.0, **37.1, 37.2** [V] | 38.0-beta1 [V] | android-canary-20261104 [V] | AGP 9.4.0+ needed for 37.2, 9.3.1+ for 37.1 [D]. Build-tools 37.0.0 stable, 38.0.0-rc1 [V]. NDK 31.0.16996043 newest listed [V] (FossWallet has no own native code). |

### Libraries (from `libs.versions.toml`)

| Library | Now | Latest stable | Pre-release | Notes |
|---|---|---|---|---|
| Compose BOM | 2026.09.00 (ui 1.12.1, M3 1.4.0) | **2026.12.00** (ui/foundation/runtime 1.13.1, M3 1.5.0) 2026-12-02 [V] | compose-bom-alpha 2026.12.00 (ui 1.14.0-alpha02, M3 1.6.0-alpha02) [V] | **Compose 1.13 requires compileSdk 37.1** (transitively, via AAR metadata) [D+V]. 1.13: progressive `Modifier.blur{}`, VectorPainter shares ImageBitmaps, minimalist CompositionLocals on, single-line height optimisation on [D]. `material-icons-extended` frozen at 1.7.8 in every BOM [V]. |
| material3 | 1.5.0-rc01 (pinned explicitly) | **1.5.0** (2026-11-18) [V] | 1.6.0-alpha02 (2026-12-02) [V] | 1.5.0 = Material 3 Expressive APIs stable (ButtonGroup, SplitButton, FloatingToolbar, wavy progress, expressive theming); still experimental: LoadingIndicator, MaterialShapes, AppBarWithSearch [D]. 1.6 alphas deprecate value/onValueChange TextFields in favour of `TextFieldState` [D+V warnings]. |
| Room (room3) | 3.0.3 | 3.0.3 (2026-09-09) [V] | 3.1.0-alpha04 (2026-11-18) [V] | Room 3 = KSP-only, coroutines-first, SQLiteDriver-only, KMP [D]. 3.1: `kotlin.uuid.Uuid` converter, prepared-statement cache size, `allowDataLossOnRecovery`, needs Kotlin 2.2 [D]. |
| androidx.sqlite | 2.7.1 | 2.7.1 [V] | 2.8.0-alpha04 [V] | |
| Navigation3 | 1.2.1 | **1.2.2** (2026-11-18) [V] | 1.3.0-alpha06 (2026-12-02) [V] | 1.2: Result API, deep links, NavigationBackHandler; 1.2.2 shared-NavEntry fix; 1.3 alphas: predictive-back handoff via DeferredAnimatedContent [D]. |
| lifecycle-viewmodel-navigation3 | 2.11.0 | **2.11.1** [V] | 2.12.0-alpha07 [V] | |
| activity-compose | 1.13.0 | 1.13.0 [V] | 1.14.0-alpha03 [V] | 1.14 alphas deprecate `enableEdgeToEdge()` → `WindowCompat.enableEdgeToEdge(window)` [V warning]. |
| core-ktx | 1.19.1 | 1.19.1 [V] | 1.20.0-rc01 [V] | |
| CameraX | 1.6.1 | **1.7.0** (2026-11-18) [V] | — | |
| WorkManager | 2.12.0 | 2.12.0 [V] | — | |
| androidx.hilt | 1.4.0 | 1.4.0 [V] | — | |
| Dagger/Hilt | 2.60.1 | **2.61** (2026-12-02) [V] | — | Does **not** read Kotlin 2.5 metadata out of the box (see Part B). |
| preference-ktx | 1.2.1 | 1.2.1 [V] | 1.3.0-alpha01 [V] | used only for `getDefaultSharedPreferences` |
| material (MDC views) | 1.14.0 | 1.14.0 [V] | — | used only for XML theme parent |
| Ktor client | 3.6.1 | **3.6.2** (2026-11-25) [V] | — | |
| OkHttp / mockwebserver3 | 5.5.1 (test) | 5.5.1 [V] | — | |
| Coil 3 | 3.6.3 | **3.7.0** (2026-12-08) [V metadata] | — | not yet on Google's Central mirror today |
| kotlinx.coroutines | 1.11.0 | 1.11.0 [V] | — | |
| kotlinx.serialization | 1.13.0 | 1.13.0 [V] | — | |
| zxing-cpp (android) | 3.1.1 | **3.2.1** (2026-12-03) [V] | — | **3.2.1 .so files are ~52% smaller** than 3.1.1 (arm64 1,746,848 → 839,080 B) [V]; both 16 KB-aligned [V]. Android wrapper is **reader-only** (no writer classes in 3.1.1 or 3.2.1 AAR) [V]. |
| zxing core (Java) | 3.5.4 | 3.5.4 (2025-11) [V] | — | used only for `MultiFormatWriter` encode + `BarcodeFormat` enum persisted in DB |
| AboutLibraries | 15.3.0 | 15.3.0 [V] | 15.4.0-rc01 [V] | |
| colorpicker-compose | 1.3.0 | 1.3.0 [V] | — | |
| dd-plist | 1.30 | **1.31** [V] | — | |
| org.json (tests) | 20260814 | same [V] | — | |
| json-sanitizer | 1.2.3 | same [V] | — | |
| accompanist-permissions | 0.37.3 | same (last release 2025-04) [V] | — | effectively unmaintained; replaceable with `rememberLauncherForActivityResult` |
| ktlint-gradle plugin | 14.2.0 | **15.0.0** [V] | — | |
| mockito | 5.24.0 | **5.25.0** [V] | — | |
| robolectric | 4.18 | **4.18.1** [V] | 4.19-beta-1 [V] | |
| compose-kit (JitPack) | v0.6.0 | v0.6.0 [V] | — | upstream author's lib |
| BCBPParser (JitPack) | 0.2.1 | 0.2.1 [V] | — | |
| profileinstaller | (transitive) | 1.4.1 [V] | — | |
| baselineprofile plugin / benchmark-macro | not used | 1.5.0 (stable line) | 1.6.0-alpha03 [V] | |

---

## PART B — Compatibility

### Official tables [D]

| AGP | Min Gradle | JDK (run) | Build-tools | Default/min KGP | Max API | Studio |
|---|---|---|---|---|---|---|
| 9.0 | 9.1.0 | 17 | 36.0.0 | 2.2.10 (built-in Kotlin) | 36.1 | — |
| 9.4 | 9.6.0 | 17 | — | 2.2.10 | 37.2 (needs ≥9.4.0) | Quail 4 / Rabbit 1 |
| 9.5 | 9.6.0 | 17 | 36.0.0 | 2.2.10 | 37 | Rabbit 2/3 |
| 9.6 (alpha) | **9.8.2** | 17 | **37.0.0** | **2.4.20** default, 2.2.10 min | 37 | Stingray canary |

* Kotlin 2.5.0: Gradle 8.14–9.8.1 "fully compatible", newer works "but may show deprecation warnings"; min AGP 8.8.2 [D].
* Gradle compatibility page: Gradle tested against AGP 9.0–9.5.0-alpha10; runs on Java 17–27 [D].
* KSP docs (stale): KSP 2.3.12 ↔ KGP 2.3.20–2.4.x, AGP ≥8.13, Gradle ≥8.13, JDK ≥17 [D].
* Compose 1.13.x ⇒ compileSdk ≥ 37.1; Compose libs target Kotlin 2.2 ⇒ need kotlinc ≥ 2.2 [D].
* developer.android.com "Kotlin ↔ AGP/R8" table stops at Kotlin 2.4 (AGP 8.5.2+, R8 9.1.29); **no row for Kotlin 2.5** yet [D].
* AGP 9 built-in Kotlin: AGP depends on KGP 2.2.10 and *any higher KGP on the buildscript classpath wins*. FossWallet
  gets its KGP version through the `org.jetbrains.kotlin.plugin.compose` plugin alias. Verified: `buildEnvironment` shows
  `kotlin-gradle-plugin:2.2.10 -> 2.5.0` and `ksp 2.2.10-2.0.2 -> 2.3.15` [V].

### Unofficial-but-working combos (all verified here unless marked)

* **Gradle 9.9.x + Kotlin 2.5.0**: works even though Kotlin only claims ≤9.8.1. No KGP deprecation warnings showed up in `--warning-mode=all` [V].
* **Gradle 9.9.x + AGP 9.5.x**: works although Gradle only lists AGP up to 9.5.0-alpha10 as tested [V].
* **Gradle 10.0.0 nightly (2026-12-06) + AGP 9.6.0-alpha08 + Kotlin 2.5.20-dev-7447 + KSP 2.3.15 + Hilt 2.61**: full `assembleDebug` succeeds [V].
* **KSP 2.3.15 with Kotlin 2.5.0 / 2.5.20-dev**: works (KSP2 is version-independent) [V].
* **Hilt 2.61 + Kotlin 2.5.x**: **fails** unless you override kotlin-metadata-jvm (see test 2) [V]. Dagger no longer shades kotlin-metadata, so you can bump it yourself (maintainer comment in google/dagger#5059, same issue at the Kotlin 2.3 bump) [D].

### Empirical build tests

All tests are `assembleDebug` from a clean `app/build` with the mirror init script, JDK 21. "Elapsed" for the first
run includes dependency downloads, so compare the warm benchmark below instead.

**Test 1 — upstream as is** (Gradle 9.9.1, AGP 9.5.1, Kotlin 2.4.21, KSP 2.3.14, BOM 2026.09.00, M3 1.5.0-rc01, compileSdk 37) [V]
* First attempt: `Plugin org.jetbrains.kotlin.plugin.compose:2.4.21 was not found` → Maven Central HTTP 429 (sandbox only). Fixed with the mirror init script.
* Result: **BUILD SUCCESSFUL** (debug 288 s incl. downloads; release 310 s).
* Warnings: 3 Kotlin deprecations (`TextClassifier.EntityConfig.createWithExplicitEntityList`, `ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED` in `ui/card/DataDetection.kt`; M3 `ListItem(headlineContent=…)` in `ui/components/PassLinks.kt:39`).
  Gradle: "Configuration 'debugCompileClasspath'/'debugRuntimeClasspath' was resolved during configuration time" (a plugin resolves configurations eagerly; likely AboutLibraries [I]) and `org.gradle.configuration-cache.problems=warn` is enabled.
* Release APK (debug-signed locally): **14,618,406 B**; dex 6.42 MB, `lib/` 6.85 MB (4 ABIs; zxing-cpp alone is 6.64 MB), resources.arsc 0.82 MB. `zipalign -c -P 16` OK. R8 9.5.29.

**Test 2 — newest stables** (Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0, KSP 2.3.15, BOM 2026.12.00, M3 1.5.0, Nav3 1.2.2, lifecycle 2.11.1, CameraX 1.7.0, Hilt 2.61, Ktor 3.6.2, zxing-cpp 3.2.1, ktlint 15.0.0, dd-plist 1.31, mockito 5.25.0, robolectric 4.18.1; Coil kept at 3.6.3 because of the mirror) [V]
1. `checkDebugAarMetadata` FAILED: "Dependency 'androidx.compose.ui:ui-android:1.13.1' requires libraries and applications that depend on it to compile against version 37.1 or later … :app is currently compiled against android-37.0" (6 compose artifacts).
   **Fix:** `compileSdk = 37` + `compileSdkMinor = 2` (AGP 9 DSL; uses `platforms;android-37.2`). targetSdk can stay 37.
2. `hiltJavaCompileDebug` FAILED: `[Hilt] Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0. To support newer versions, update the kotlin-metadata-jvm library.`
   **Fix A (clean, verified):** `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")` in `dependencies {}`.
   **Fix B (hack, verified working too):** `freeCompilerArgs.add("-Xmetadata-version=2.4.0")`. Don't use it; Fix A is the right one.
3. After fixes: **BUILD SUCCESSFUL**. New warning: Compose `Locale.current` deprecated → use `LocalLocale.current` (`CreateView.kt:878`).
* Release APK: **11,473,610 B (−21.5%)**. `lib/` 6.85 → 3.55 MB (zxing-cpp 3.2.1), dex 6.42 → 6.58 MB (+2.5%, Compose 1.13/M3 1.5 are bigger).

**Test 3 — bleeding edge** (Gradle **10.0.0-20261206002027+0000** nightly, AGP **9.6.0-alpha08**, Kotlin **2.5.20-dev-7447** from `packages.jetbrains.team/maven/p/kt/dev`, KSP 2.3.15, compose-bom-**alpha** 2026.12.00 (ui 1.14.0-alpha02), M3 1.6.0-alpha02, Room3 3.1.0-alpha04, sqlite 2.8.0-alpha04, Nav3 1.3.0-alpha06, lifecycle 2.12.0-alpha07, activity 1.14.0-alpha03, core 1.20.0-rc01, AboutLibraries 15.4.0-rc01, preference 1.3.0-alpha01, robolectric 4.19-beta-1, compileSdk 37.2) [V]
* Needed the same two fixes as test 2 (compileSdkMinor, kotlin-metadata-jvm) plus the JetBrains dev repo in `pluginManagement` and `dependencyResolutionManagement`, limited to `org.jetbrains.kotlin*` groups.
* **BUILD SUCCESSFUL on first try** (373 s incl. Gradle-nightly and dev-artifact downloads). No Gradle-10 deprecation output from AGP 9.6 alpha with `--warning-mode=all`.
* 14 Kotlin deprecations: 8× `OutlinedTextField(value, onValueChange)` (M3 1.6 → `TextFieldState`), `enableEdgeToEdge()` (activity 1.14 → `WindowCompat.enableEdgeToEdge`), `ExistingPeriodicWorkPolicy.REPLACE` → `UPDATE` (`api/UpdateScheduler.kt:51`), `Locale.current`, plus the 3 from upstream.

**Warm compile benchmark** (`:app:compileDebugKotlin --rerun-tasks --no-build-cache --offline`, no daemon, 2 runs each, JDK 21) [V]

| Variant | run 1 | run 2 |
|---|---|---|
| upstream (Kotlin 2.4.21, Gradle 9.9.1) | 72.3 s | 62.8 s |
| stable (Kotlin 2.5.0, Gradle 9.9.3) | 70.9 s | 64.9 s |
| edge (Kotlin 2.5.20-dev, Gradle 10 nightly, AGP 9.6a) | 69.0 s | 62.5 s |

→ On 143 Kotlin files the compiler and Gradle versions make **no measurable build-speed difference** (all within noise on a 2-vCPU box). Note this target includes KSP (Room + Hilt). The speed-up claims are for big multi-module builds and incremental Kotlin DSL script compilation.

### JDK: the JDK that runs Gradle vs the bytecode target (two separate choices)

* **Gradle JDK** (`JAVA_HOME`, or Studio's "Gradle JDK") runs Gradle, AGP, the Kotlin daemon, and (with no toolchain
  configured, as in FossWallet) `javac`/`kotlinc`. It's a *build-machine* choice and never affects what runs on the phone.
* **Bytecode target** (`compileOptions.source/targetCompatibility` + `kotlin.compilerOptions.jvmTarget`, today 17/17/17)
  is the class-file version handed to D8/R8. D8/R8 then translate it to dex, and desugar language features as needed
  for `minSdk` (28). The phone never sees JVM bytecode. Java *library APIs* come from `compileSdk` + core-library
  desugaring, not from the target. The JDK docs say a higher target "lets you use more Java features, possibly with
  better Kotlin performance", may require a higher minSdk, and that Android 14 (API 34) platform = Java 17 APIs [D].

**Test J1 — Gradle daemon on JDK 21 / 25 / 27** (bytecode target unchanged at 17; full `assembleDebug --rerun-tasks
--no-build-cache`, no daemon reuse; daemon JVM verified from `~/.gradle/daemon/*/daemon-*.out.log`) [V]

| Variant | JDK 21.0.13 | JDK 25.0.5.1 (Ubuntu apt) | JDK 27.0.1.1 (jdk.java.net, sha256 verified) |
|---|---|---|---|
| upstream (Gradle 9.9.1, AGP 9.5.1, Kotlin 2.4.21) | ✅ 102 s | ✅ 107 s | ✅ 108 s |
| stable (Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0) | ✅ 105 s | ✅ 103 s | ✅ 98 s |
| edge (Gradle 10 nightly, AGP 9.6.0-alpha08, Kotlin 2.5.20-dev) | ✅ 100 s | ✅ 102 s | ✅ 102 s |

* Every combination builds. There were no JVM warnings (no `sun.misc.Unsafe` / native-access / restricted-method messages) in the logs.
* Build time is the same within noise (±5 s on 2 vCPU). **The Gradle JDK brings no speed gain for this project.**
* Upstream CI's JDK 17 still works for Gradle 9.x/AGP 9.5/9.6 (all require ≥17). But Gradle 10 "will likely require Java 21 to run the daemon" [D], and Kotlin 2.5 needs ≥17 for the compiler [D].
  → **Recommendation: run Gradle on JDK 21 (matches `shell.nix` `pkgs.jdk21`) or 25 (current LTS)**. 25 is fine for local and CI use. For F-Droid reproducibility, what matters is using *the same* JDK as the F-Droid build server, not the newest one. F-Droid warns that mixing JDKs causes diffs [D].
* JDK 27 works too, but it's a non-LTS release. Gradle supports 27 since 9.8.0, while 28 isn't supported yet [D]. AGP 9.2 had to fix a "JdkImageTransform failure with JDK 26" [D], so new non-LTS JDKs can bite AGP before AGP catches up. Use 27 only if you enjoy that.

**Test J2 — bytecode target 21 / 25 / 27** (stable combo: Kotlin 2.5.0, AGP 9.5.3 + bundled R8 9.5.29, Gradle on JDK 27;
`jvmTarget`, `sourceCompatibility`, `targetCompatibility` all raised together) [V]

| Target | assembleDebug (D8) | assembleRelease (R8 full mode) | Kotlin class major version | Release APK | dex bytes |
|---|---|---|---|---|---|
| 17 (upstream) | ✅ | ✅ | 61 | 11,473,610 | 6,579,900 |
| 21 | ✅ | (not run) | — | — | — |
| 25 | ✅ | ✅ | — | 11,473,610 | 6,579,920 |
| 27 | ✅ | ✅ | **71 (= Java 27), so Kotlin 2.5.0 does emit JVM 27** | 11,473,610 | 6,579,920 |

* D8 and R8 9.5.29 accept class files up to Java 27 with no warnings. Hilt's generated Java code compiled fine at `-source/-target 27`.
* Output is **identical in size**. The release APK is byte-for-byte the same length, and the dex differs only by 20 bytes. So **raising the target brings nothing measurable for an Android app.** D8/R8 lower everything to dex for minSdk 28 anyway. Java language features (records, sealed classes, switch patterns, indy string concat) are either compile-time only or desugared by D8. Kotlin emits almost the same bytecode for targets ≥17 [I, consistent with the identical sizes].
* What it *can* cost:
  * newer targets are a risk for tools that parse class files themselves (older Hilt/Dagger, Robolectric, Jacoco, lint checks: AGP 9.2 fixed "Lint fails with custom lint checks compiled to Java 21 bytecode" [D]);
  * any reproducible-build verifier must use a compiler that supports that target;
  * Robolectric/JVM unit tests must then run on a JDK ≥ the target.
* **Recommendation:** keep `jvmTarget`/`targetCompatibility` at **17**. 21 is harmless if you want to use newer Java *syntax* in Java sources (FossWallet has none; it's 100% Kotlin). Raise the Gradle JDK independently. If you want to pin it explicitly, add a toolchain (`kotlin { jvmToolchain(21) }` with the foojay resolver) so the result doesn't depend on whatever `JAVA_HOME` a contributor has. Note that the toolchain JDK becomes part of the reproducible-build inputs.

---

## Recommended combos

**Stable track (ship this)** — verified building debug+release [V]:
Gradle 9.9.3 · AGP 9.5.3 · Kotlin 2.5.0 (via compose/serialization plugin alias) · KSP 2.3.15 · compileSdk 37 + `compileSdkMinor = 2`, targetSdk 37 · build-tools 37.0.0 ·
Compose BOM 2026.12.00 · material3 1.5.0 · Nav3 1.2.2 · lifecycle 2.11.1 · CameraX 1.7.0 · Room3 3.0.3 · Hilt 2.61 **+ `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")`** ·
Ktor 3.6.2 · Coil 3.7.0 (3.6.3 tested) · zxing-cpp 3.2.1 · dd-plist 1.31 · ktlint 15.0.0 · Gradle JDK 21 (or 25) · bytecode target 17.
If you'd rather avoid the Hilt workaround, Kotlin 2.4.21 + everything else above is the zero-hack option.

**Bleeding-edge track (CI canary only)** — verified building debug [V]:
Gradle 10.0.0 nightly · AGP 9.6.0-alpha08 · Kotlin 2.5.20-dev-NNNN (JetBrains dev repo) · KSP 2.3.15 · compose-bom-alpha 2026.12.00 · material3 1.6.0-alpha02 ·
Room3 3.1.0-alpha04 · sqlite 2.8.0-alpha04 · Nav3 1.3.0-alpha06 · lifecycle 2.12.0-alpha07 · activity 1.14.0-alpha03 · core 1.20.0-rc01 · AboutLibraries 15.4.0-rc01 · robolectric 4.19-beta-1.
Not tried: compileSdk 38.0-beta1 (AGP 9.6 lists max API 37).

## PART C — Is migrating worth it?

**Benefits (concrete for this app)**
* **APK size:** zxing-cpp 3.1.1 → 3.2.1 alone cut the release APK by 3.1 MB (−21.5%) [V]. This is the only bump with a large user-visible effect.
* **compileSdk 37.2 / Compose 1.13 / M3 1.5 stable:** you get the Expressive components without `@ExperimentalMaterial3ExpressiveApi` opt-ins, progressive blur, VectorPainter bitmap sharing (helps icon-heavy lists such as pass cards), and Nav3 1.2.x predictive-back/shared-element fixes [D].
* **Security:** Gradle 9.9.1/9.9.2 fixed a *critical* version-catalog code-injection bug and several daemon-registry issues [D]. Upstream is on 9.9.1 → bump to 9.9.3.
* **K2:** already in use. Kotlin 2.x is K2-only, so there is no K1→K2 migration left. 2.5.0 brings language features (unused-return-value checker on by default, name-based destructuring) but no measured speed-up here [V].
* **R8:** AGP 9.x already enables optimized resource shrinking and class repackaging. The R8 versions bundled with 9.5 and 9.6 don't differ much for this app [D].

**Risks**
* Kotlin x.y.0 releases break annotation processors that read metadata (Hilt today; it happened at 2.3 too) → keep the `kotlin-metadata-jvm` override, and drop it when Dagger catches up [V].
* Compose minor releases raise compileSdk (37.1) → every BOM bump can force an SDK-platform bump. Nix `shell.nix` pins `platformVersions = [ "37" ]`, so it would need "37.2" (check that nixpkgs androidenv supports minor platforms) [I].
* Pre-release tooling (AGP alpha, Kotlin dev, Gradle nightly):
  * **F-Droid:** FossWallet is a *reproducible-build* app on F-Droid (`Binaries:` + `AllowedAPKSigningKeys:` in fdroiddata) [V]. F-Droid must rebuild bit-for-bit identical APKs with the same JDK, build-tools and plugin versions. A Gradle **nightly** URL (`distributions-snapshots`) and the **JetBrains dev Maven repo** are poor fits. Nightlies get garbage-collected, and the fdroidserver scanner flags unknown Maven repos [I]. Nondeterminism sources listed by F-Droid: R8 (CPU-count dependent in old versions), baseline.prof/profm, resource shrinker, VCS info. apksigner from build-tools ≥35.0.0-rc1 produces "unverifiable" APKs for their signature-copy workflow, so they recommend BT 34 apksigner [D]. Alphas raise the chance of regressions in exactly these areas.
  * Android Studio stable (Rabbit 3) only supports AGP ≤ 9.5. AGP 9.6 alphas need the Stingray canary [D].
* **Recommendation:** ship from the **stable track**. Run the **edge track** as a non-blocking CI job (canary) so you see breakage early and never release from it.

**Staying current (Renovate/Dependabot)**
* Upstream already runs Dependabot weekly with *one* group for all Gradle deps, plus auto-merge via a shared workflow [V]. One group means one Compose/Kotlin breakage blocks every other bump.
* Suggested for the fork: **Renovate** (handles version catalogs, the Gradle wrapper, GitHub Actions and Nix; `gradle-wrapper` manager, `packageRules` with `matchUpdateTypes`).
  * Groups: `kotlin` (kotlin plugins + KSP + kotlin-metadata-jvm), `androidx-compose` (BOM + M3), `agp`, `androidx-*`, `misc`.
  * Automerge patch/minor for low-risk groups when CI is green. Require manual review for Kotlin x.y.0, AGP minor and Compose BOM bumps (they can force compileSdk/Hilt changes).
  * Use `ignoreUnstable: true` on the release branch. A separate canary branch can enable `unstable` versions plus a scheduled workflow that swaps the wrapper to `services.gradle.org/versions/nightly`.
* CI JDK: upstream CI uses JDK 17 (`actions/setup-java java-version: 17`) while Nix uses JDK 21 [V]. Gradle 10 will likely need 21 [D] → move CI to 21 now (see JDK section).

---

## PART D — Dependencies: better / more native alternatives

What the app actually uses (grep of `app/src/main`) [V]:
* barcode **decode**: `zxingcpp.BarcodeReader` (C++ via JNI) for camera (`ScanActivity`, CameraX ImageAnalysis) and files/PDF (`FileScanner`).
* barcode **encode**: Java `com.google.zxing.MultiFormatWriter`. The `BarcodeFormat` enum is also the persisted model type.
* PDF import: `android.graphics.pdf.PdfRenderer` (platform, PDFium-backed) [I: the PDFium backing].
* pkpass: `java.util.zip.ZipInputStream` (platform zlib); `org.json` (platform); json-sanitizer; `dd-plist` for `.strings`/plist.
* crypto: only `MessageDigest` SHA-256. **The pkpass PKCS#7 `signature` is not verified.**
* network: Ktor `HttpClient(OkHttp)` in `PassbookApi` and `WebviewView` (2 call sites, ~170 lines).
* DB: Room3 + `androidx.sqlite:sqlite-framework` (platform SQLite).
* images: Coil 3 (+ coil-svg → AndroidSVG).

Release dex composition (apkanalyzer, upstream build) [V]: compose.ui 598 KB, foundation 444 KB, app 425 KB, material3 328 KB, camera2 320 KB + camera.core 195 KB, coroutines 141 KB, **appcompat ≈183 KB**, **okhttp3 ≈124 KB + ktor ≈214 KB**, zxing 77 KB, AndroidSVG 74 KB, work 61 KB, **com.google.android.material 52 KB**, aboutlibraries 45 KB, exifinterface 33 KB, dd-plist 14 KB.

| Area | Now | Alternative | Verdict |
|---|---|---|---|
| Barcode decode | zxing-cpp 3.1.1 (native) | **zxing-cpp 3.2.1** | **Do it.** Same API, 52% smaller .so, already 16 KB-aligned [V]. Native is the right call here: a C++ decoder in a camera loop beats Java ZXing. ML Kit/GMS is not FOSS. |
| Barcode encode | ZXing Java 3.5.4 | zxing-cpp writer (C++ `CreateBarcode`, libzint-backed since 3.0) | **Not worth it.** The Android AAR has no writer API [V], so you'd maintain your own JNI build plus libzint (bigger .so). Encoding one barcode per screen is microseconds in Java. Native would *not* help. Optionally decouple the DB from `com.google.zxing.BarcodeFormat` with your own enum. |
| Camera | CameraX 1.6.1 (515 KB dex) | CameraX 1.7.0 | Bump. Raw Camera2 would save dex but costs a lot of code. Keep CameraX. |
| PDF | platform `PdfRenderer` | androidx.pdf (1.0.0-beta01), PdfiumAndroid | **Keep the platform one.** It's native already and costs 0 bytes. Bundled pdfium adds MBs per ABI. androidx.pdf is a viewer UI and still beta [V version]. |
| Images | Coil 3 → BitmapFactory/ImageDecoder | — | Already native (platform Skia/libjpeg-turbo/HW decoders). Nothing to gain. |
| SVG | coil-svg (AndroidSVG, Java) | — | Small (74 KB). Keep. |
| Zip / pkpass | `java.util.zip` (native zlib) | libzip/minizip via JNI | **No.** pkpass files are tiny. JNI overhead and maintenance outweigh any gain. |
| JSON | platform `org.json` + json-sanitizer | kotlinx-serialization-json, simdjson via JNI | **No native.** `org.json` costs 0 dex. Could move to kotlinx-serialization (already on classpath for core) for typed parsing, but that's about readability, not speed. |
| plist | dd-plist 1.30 | dd-plist 1.31 | bump |
| Crypto / signature | none | **Add pkpass signature verification** with platform `java.security` + a minimal CMS/PKCS#7 parser, or BouncyCastle `bcpkix` (~1–2 MB before R8) [I] | It's a feature, not a speed-up. Platform crypto is Conscrypt/BoringSSL, so it's native already. |
| Networking | Ktor 3.6 + OkHttp 5 (~340 KB dex) | (a) OkHttp only; (b) **platform `HttpURLConnection`**; (c) `android.net.http.HttpEngine` (Cronet in a mainline module, "added in S Extensions 7" [D]; HTTP/2+QUIC [I]) with fallback; (d) Cronet-embedded (multi-MB native) | Only a few PassKit web-service calls per day. Native QUIC gains nothing here. **Best size win:** drop Ktor and use plain OkHttp (keeps mockwebserver tests; saves ~210 KB dex [V estimate from dex breakdown]), or use `HttpURLConnection` (saves ~340 KB). HttpEngine adds API-level branching for no real benefit. Never embed Cronet. |
| Database | Room3 + framework SQLite | BundledSQLiteDriver (`androidx.sqlite:sqlite-bundled`, native SQLite per ABI) | **Keep framework.** Bundled adds roughly 1 MB+ per ABI [I] and only pays off if you need newer SQLite features (JSONB, FTS5 extras). |
| Theme / prefs | MDC `Theme.MaterialComponents` (XML) + AppCompatActivity in `ScanActivity` + androidx.preference for `getDefaultSharedPreferences` | `android:Theme.Material.*` / `Theme.DeviceDefault` + `ComponentActivity` + `context.getSharedPreferences("<pkg>_preferences", MODE_PRIVATE)` (same file, so it's compatible) or DataStore | **Do it.** It removes MDC, AppCompat and preference (+fragment/recyclerview transitively): roughly 250–300 KB dex plus resources [V breakdown, I total]. |
| Icons | material-icons-extended 1.7.8 (frozen) | Material Symbols XML drawables for the icons actually used | **Do it.** It's a build-speed win (the debug APK is **101 MB**, mostly dexing this artifact [V size, I cause]) and the library is no longer updated. |
| Permissions | accompanist-permissions 0.37.3 (last release 2025-04) | `rememberLauncherForActivityResult(RequestPermission())` | Drop an unmaintained dep. |
| AboutLibraries | 15.3.0 | — | Fix the "resolved during configuration time" warning if it's this plugin [I]. |

### Device-specific optimisation

* **ABI splits:** native code is ~98% zxing-cpp. With 3.2.1 a universal APK carries 3.55 MB of `.so`; arm64-v8a alone ~0.84 MB + small androidx libs [V sizes]. Options:
  * `splits { abi { isEnable = true; include("arm64-v8a","armeabi-v7a","x86_64"); isUniversalApk = true } }` for GitHub releases. F-Droid supports per-ABI builds with distinct versionCodes, but that complicates the reproducible-build setup [I].
  * Shipping **arm64-only** drops 32-bit ARM phones (still exist at minSdk 28) and emulators. Not recommended as the only artifact.
* **16 KB pages:** all bundled `.so` (zxing-cpp, CameraX `libimage_processing_util_jni`, `libsurface_util_jni`, `libandroidx.graphics.path`) pass `zipalign -c -P 16` in the APK [V]. zxing-cpp LOAD segments are 0x4000 [V]. Play requires 16 KB support for apps targeting API 35+. Per the page, from **2027-02-01** non-compliant updates are blocked [D]. Android 17 adds a `fatal` mode [D]. Re-check whenever you add a native dependency (`readelf -lW lib.so | grep LOAD`).
* **Baseline / Startup Profiles:**
  * The release APK already contains `assets/dexopt/baseline.prof` (merged from libraries such as Compose) [V], but no app-specific profile.
  * Add a `:baselineprofile` module (`androidx.baselineprofile` plugin 1.5.x stable / 1.6.0-alpha03) to profile startup → pass list → pass detail → barcode display. Google cites ~30% faster code execution from first launch [D].
  * **Important for F-Droid/sideload users:** they get *no Play cloud profiles*. Without install-time profile use, ART only applies the profile at background dexopt ("likely overnight") [D]. So a bundled profile matters *more* for this app than for a Play app.
  * Caveats: F-Droid lists baseline.prof/profm as a reproducibility risk [D]. The Startup-Profile DEX-layout optimisation requires R8 with obfuscation enabled [D], and FossWallet ships `-dontobfuscate` in `proguard-rules.pro` [V] → it currently can't benefit from DEX layout.
  **Test O1 [V]:** stable combo with `-dontobfuscate` removed: release APK 11,473,610 → **10,752,311 B (−6.3%)**, dex 6.58 → 5.85 MB (−11%). The build succeeds, but runtime was **not** tested on a device (check kotlinx-serialization Nav3 routes, Room3, Hilt and the `BarcodeFormat.valueOf` string persistence; R8 keeps enum names used via `valueOf` only if rules or usage keep them). Upstream presumably keeps `-dontobfuscate` for readable stack traces and/or reproducibility. If you drop it, ship `mapping.txt` with releases.
* **Combined size estimate [I, from measured components]:** zxing-cpp 3.2.1 + obfuscation + arm64-v8a-only split ≈ 10.75 MB − 2.66 MB (other ABIs' .so) ≈ **8.1 MB**, vs 14.6 MB today. Dropping MDC/AppCompat/preference/Ktor/icons-extended would take a few hundred KB more.
* **ART cloud profiles:** Play-only. Not applicable to F-Droid/GitHub builds.
* **Per-SoC tuning:** **Not realistic.** ART compiles dex to the device ISA on-device. The only native code (zxing-cpp) is upstream-built for generic arm64-v8a. Shipping per-SoC builds (e.g. SVE2, dotprod variants) would mean maintaining your own zxing-cpp builds for a workload that takes milliseconds. Skip it.
* **Dynamic features / size:** Dynamic feature modules need Play (bundles + Play Feature Delivery) and don't work for F-Droid/APK distribution. Not applicable. The real size levers are: zxing-cpp bump, ABI splits, dropping MDC/AppCompat/preference/icons-extended, and dropping Ktor.

---

## Sources
* maven-metadata.xml / POMs: dl.google.com/android/maven2 (AGP, androidx.*), repo.maven.apache.org / maven-central.storage-download.googleapis.com (Kotlin, KSP, Ktor, Coil, zxing-cpp, Dagger, …), plugins.gradle.org (ktlint), jitpack.io, packages.jetbrains.team/maven/p/kt/dev (Kotlin dev)
* services.gradle.org/versions/{current,nightly,release-nightly,all}
* https://developer.android.com/build/releases/gradle-plugin (AGP 9.5)
* https://developer.android.com/build/releases/past-releases/agp-9-0-0-release-notes
* https://developer.android.com/build/releases/agp-preview (AGP 9.6)
* https://developer.android.com/build/releases/about-agp (Studio/AGP/Gradle/API tables)
* https://developer.android.com/build/kotlin-support
* https://developer.android.com/build/jdks
* https://developer.android.com/studio/releases, https://developer.android.com/studio/preview
* https://kotlinlang.org/docs/releases.html, https://kotlinlang.org/docs/whatsnew25.html, https://kotlinlang.org/docs/ksp-overview.html
* https://docs.gradle.org/9.9.3/release-notes.html, https://docs.gradle.org/current/userguide/compatibility.html, https://blog.gradle.org/gradle-is-javamaxxing
* https://developer.android.com/jetpack/androidx/releases/compose-ui, …/compose-material3, …/room3, …/navigation3
* https://github.com/zxing-cpp/zxing-cpp/releases, https://github.com/google/ksp/releases, https://github.com/google/dagger/issues/5059, https://github.com/coil-kt/coil/blob/main/CHANGELOG.md
* https://developer.android.com/guide/practices/page-sizes
* https://developer.android.com/topic/performance/baselineprofiles/overview
* https://developer.android.com/topic/performance/app-optimization/enable-app-optimization
* https://developer.android.com/reference/android/net/http/HttpEngine
* https://f-droid.org/docs/Reproducible_Builds/ ; https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/nz.eloque.foss_wallet.yml
