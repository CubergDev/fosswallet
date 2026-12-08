# Toolchain and dependency check, live (2026-12-09)

Branch `cuberg/phase0`. Checked on an aarch64 Linux build host (Debian 13) on 2026-12-09. Nothing was built and Gradle was not run.
Baseline: upstream `f41887e` and the uncommitted patch in the working tree (`git diff`, = fw2.diff without the
`signingConfig = debug` line).

Evidence labels:
- **[L]** fetched live today: maven-metadata.xml, POM `Last-Modified`, `services.gradle.org/versions/all`,
  `repository2-3.xml`, AAR `aar-metadata.properties`, `gh api`.
- **[D]** official documentation page fetched today (URL in section 2).
- **[S]** sandbox build result from `research/cloud-2026-12-09/toolchain.md`. It was not repeated here. Everything that
  says "builds" is [S] only. Coil 3.7.0 has never been built with this project.

Dates are the publish dates (POM `Last-Modified` header or GitHub release time), in UTC.

## 1. Versions

"none newer" means the repository has no pre-release newer than the latest stable. Old betas such as Hilt 2.34-beta are not counted.

### Build toolchain

| Entry | Upstream f41887e | Our patch | Latest stable (date) | Latest pre-release (date) | Recommendation (stable) |
|---|---|---|---|---|---|
| Gradle (wrapper) | 9.9.1 | 9.9.3 | 9.9.3 (2026-11-27) [L] | 9.10.0 release-nightly 20261208 (2026-12-08); 10.0.0 nightly 20261206 (2026-12-06); no open RC or milestone [L] | **keep 9.9.3**, add `distributionSha256Sum` |
| AGP `com.android.application` / `.library` | 9.5.1 | 9.5.3 | 9.5.3 (2026-11-25) [L] | 9.6.0-alpha08 (2026-12-03) [L] | keep 9.5.3 |
| Kotlin (KGP, compose and serialization plugins) `jetbrainsKotlinAndroid` | 2.4.21 | 2.5.0 | 2.5.0 (2026-12-02) [L] | 2.5.20-dev-7447 (JetBrains dev repo, metadata updated 2026-12-08) [L]. Central has only 2.5.0-RC2, which is older | keep 2.5.0 |
| kotlin-metadata-jvm (hardcoded `ksp(...)`) | not present | 2.5.0 (string) | 2.5.0 (2026-12-02) [L] | as Kotlin | **move into the catalog** with `version.ref = "jetbrainsKotlinAndroid"` |
| KSP `com.google.devtools.ksp` | 2.3.14 | 2.3.15 | 2.3.15 (2026-12-02 Central, GitHub release 2026-12-03) [L] | none newer [L] | keep 2.3.15 (fallback 2.3.14, see risk 4) |
| compileSdk | 37 | 37 + `compileSdkMinor = 2` | platform 37.2 r02 (zip 2026-10-28) [L] | 38.0-beta1 (2026-12-04); android-canary-20261104 [L] | keep 37.2. 37.1 is the minimum (Compose 1.13, Coil 3.7) |
| targetSdk | 37 | 37 | 37 | 38.0-beta1 | keep 37 |
| buildToolsVersion | 37.0.0 | 37.0.0 | 37.0.0 (2026-03-26) [L] | 38.0.0-rc1 (2026-12-04) [L] | keep 37.0.0 |
| JDK running Gradle | CI: Temurin 17; `shell.nix`: JDK 21 | unchanged | 25.0.5.1 LTS (2026-11-20); 21.0.13.1 LTS (2026-11-21); 27.0.1.1 feature (2026-11-23) [L Adoptium] | JDK 28 EA build 27 (2026-12-04) [L jdk.java.net]. Gradle 9.9.3 does not run on 28 [D] | use 21 or 25. the aarch64 build host has `/usr/bin/java` 25.0.5.1 |
| Bytecode target (`jvmTarget`, source/target compat) | 17 | 17 | n/a | n/a | keep 17 ([S] showed no size or speed gain from 21/25/27) |

### Libraries and plugins in `libs.versions.toml`

| Entry | Upstream f41887e | Our patch | Latest stable (date) | Latest pre-release (date) | Recommendation (stable) |
|---|---|---|---|---|---|
| aboutLibraries (lib + 2 plugins) | 15.3.0 | 15.3.0 | 15.3.0 (2026-10-13) [L] | 15.4.0-rc01 (2026-12-07) [L] | keep |
| accompanistPermissions | 0.37.3 | 0.37.3 | 0.37.3 (2025-04-28) [L] | none newer | keep for now. Replace later (section 4) |
| activityCompose | 1.13.0 | 1.13.0 | 1.13.0 (2026-03-11) [L] | 1.14.0-alpha03 (2026-09-23) [L] | keep |
| androidxHilt (hilt-compiler, -work, -lifecycle-viewmodel-compose) | 1.4.0 | 1.4.0 | 1.4.0 (2026-07-01) [L] | none newer | keep |
| bcbpParser (JitPack) | 0.2.1 | 0.2.1 | v0.2.1 (latest GitHub tag) [L] | none | keep |
| coil (coil, coil-compose, coil-svg) | 3.6.3 | 3.6.3 | **3.7.0 (2026-12-08)** [L] | none newer | **bump to 3.7.0** (see risk 6) |
| color-picker | 1.3.0 | 1.3.0 | 1.3.0 (2026-09-16) [L] | none | keep |
| composeBom | 2026.09.00 | 2026.12.00 | 2026.12.00 (2026-12-02): ui 1.13.1, material3 1.5.0, icons-extended 1.7.8 [L] | `compose-bom-alpha` 2026.12.00 (2026-12-02): ui 1.14.0-alpha02, material3 1.6.0-alpha02 [L] | keep |
| composeKit (JitPack) | v0.6.0 | v0.6.0 | v0.6.0 (latest GitHub tag) [L] | none | keep |
| dd-plist | 1.30 | 1.31 | 1.31 (2026-11-23) [L] | none | keep |
| zxing (core) | 3.5.4 | 3.5.4 | 3.5.4 (2025-11-11) [L] | none | keep |
| zxingcpp (android) | 3.1.1 | 3.2.1 | 3.2.1 (2026-12-03) [L] | none | keep |
| cameraX | 1.6.1 | 1.7.0 | 1.7.0 (2026-11-18) [L] | none newer | keep |
| espressoCore | 3.7.0 | 3.7.0 | 3.7.0 (2025-07-30) [L] | 3.8.0-alpha04 (2026-11-11) [L] | keep. The entry is not used in any build file |
| hiltAndroid (dagger hilt-android, -compiler, plugin) | 2.60.1 | 2.61 | 2.61 (2026-12-02) [L] | none newer | keep 2.61 **plus** the metadata override |
| json (org.json, tests only) | 20260814 | 20260814 | 20260814 (2026-08-14) [L] | none | keep |
| json-sanitizer | 1.2.3 | 1.2.3 | 1.2.3 (2021-05-12) [L] | none | keep |
| junit | 4.13.2 | 4.13.2 | 4.13.2 (2021-02-13) [L] | none newer | keep |
| junitVersion (androidx.test.ext:junit) | 1.3.0 | 1.3.0 | 1.3.0 (2025-07-30) [L] | 1.4.0-alpha04 (2026-11-11) [L] | keep |
| kotlinxCoroutines (coroutines-test) | 1.11.0 | 1.11.0 | 1.11.0 (2026-05-07) [L] | none newer | keep |
| kotlinxSerialization | 1.13.0 | 1.13.0 | 1.13.0 (2026-11-11) [L] | none newer | keep |
| ktx (core-ktx) | 1.19.1 | 1.19.1 | 1.19.1 (2026-09-23) [L] | 1.20.0-rc01 (2026-12-02) [L] | keep |
| ktlint (Gradle plugin) | 14.2.0 | 15.0.0 | 15.0.0 (2026-12-07) [L] | none newer | keep |
| material (MDC views) | 1.14.0 | 1.14.0 | 1.14.0 (2026-05-13) [L] | none newer | keep for now. Remove later (section 4) |
| material3 | 1.5.0-rc01 | 1.5.0 | 1.5.0 (2026-11-19) [L] | 1.6.0-alpha02 (2026-12-02) [L] | keep. The same version is in the BOM, so the explicit ref is redundant |
| mockito | 5.24.0 | 5.25.0 | 5.25.0 (2026-11-26) [L] | none newer | keep |
| lifecycleNavigation3 | 2.11.0 | 2.11.1 | 2.11.1 (2026-11-19) [L] | 2.12.0-alpha07 (2026-12-02) [L] | keep |
| navigation3 | 1.2.1 | 1.2.2 | 1.2.2 (2026-11-19) [L] | 1.3.0-alpha06 (2026-12-02) [L] | keep |
| ktor (client-core, client-okhttp) | 3.6.1 | 3.6.2 | 3.6.2 (2026-11-25) [L] | none newer | keep |
| okhttp (mockwebserver3, tests only) | 5.5.1 | 5.5.1 | 5.5.1 (2026-10-22) [L] | none newer | keep |
| preferenceKtx | 1.2.1 | 1.2.1 | 1.2.1 (2023-08-09) [L] | 1.3.0-alpha01 (2026-12-02) [L] | keep for now. Remove later (section 4) |
| robolectric | 4.18 | 4.18.1 | 4.18.1 (2026-11-18) [L] | 4.19-beta-1 (2026-11-29) [L] | keep |
| room (room3 runtime, compiler, plugin) | 3.0.3 | 3.0.3 | 3.0.3 (2026-09-09) [L] | 3.1.0-alpha04 (2026-11-18) [L] | keep |
| sqlite (async, framework) | 2.7.1 | 2.7.1 | 2.7.1 (2026-09-09) [L] | 2.8.0-alpha04 (2026-11-18) [L] | keep |
| work | 2.12.0 | 2.12.0 | 2.12.0 (2026-09-23) [L] | none newer | keep |
| material-icons-extended (no version, from BOM) | 1.7.8 | 1.7.8 | 1.7.8 (2025-02-12), frozen in every BOM [L] | none | keep for now. Replace later (section 4) |

**Result:** our patch is already at the latest stable for every entry except **Coil (3.6.3, latest 3.7.0)**. The other
two stable-track changes are housekeeping. The kotlin-metadata-jvm override moves into the catalog, and the wrapper
gets a checksum.

## 2. Compatibility matrix

| Pair | Official statement | Our stable combo | Status |
|---|---|---|---|
| AGP 9.5 ↔ Gradle | AGP 9.5 needs Gradle ≥ 9.6.0 (default 9.6.0) [D1]. Gradle 9.9.3 "is tested with AGP 9.0 through 9.5.0-alpha10" [D3] | AGP 9.5.3 + Gradle 9.9.3 | Officially satisfied by AGP. Gradle has not tested 9.5 final. Built OK [S] |
| AGP 9.5 ↔ JDK | min JDK 17, default 17 [D1] | JDK 21/25 | OK |
| Gradle 9.9.3 ↔ JDK | "A JVM version between 17 and 27 is required to execute Gradle. JVM 28 and later versions are not yet supported." [D3] | 21/25 | OK. the aarch64 build host java 25.0.5.1 |
| AGP 9.5 ↔ build-tools / API | min build-tools 36.0.0. Max API level 37 [D1]. API 37.2 needs AGP ≥ 9.4.0, 37.1 needs ≥ 9.3.1 [D2] | BT 37.0.0, compileSdk 37.2 | OK |
| AGP 9.6 (pre-release) | Max API 37 [D4]. Its Compose-alpha needs AGP ≥ 9.4.0 and compileSdk 37.2 (`minCompileMinorSdk=2`) [L aar] | pre-release diff | OK |
| AGP 9 built-in Kotlin | AGP 9.5.3 POM depends on `kotlin-gradle-plugin` 2.2.10 (runtime) [L, cached POM]. A higher KGP on the classpath wins (we get 2.5.0 through the compose/serialization plugin aliases) | KGP 2.5.0 | Worked [S]. `buildEnvironment` showed `2.2.10 -> 2.5.0` [S] |
| Kotlin 2.5.0 ↔ Gradle / AGP | KGP 2.5.0: Gradle **8.14–9.8.1**, AGP **8.8.2–9.4.1** "minimum and maximum fully supported" [D5] | Gradle 9.9.3, AGP 9.5.3 | **Outside the documented range on both axes.** Upstream's 2.4.21 (Gradle ≤ 9.7.0, AGP ≤ 9.3.1) was outside too. Built OK [S]. See risk 2 |
| Kotlin ↔ R8 (AGP) | Table stops at Kotlin 2.4 → AGP 8.5.2+, R8 9.1.29 [D6]. No row for 2.5 | R8 bundled with AGP 9.5.3 | Release build OK [S]. Unlisted |
| Gradle ↔ Kotlin DSL | "Gradle is tested with Kotlin 2.0.0 through 2.5.0-Beta1" [D3] | 2.5.0 | Unlisted, but newer than tested Beta |
| KSP ↔ Kotlin | The docs page still describes KSP 2.3.12: KGP 2.3.20–2.4.x, AGP ≥ 8.13.0, Gradle ≥ 8.13, JDK ≥ 17 [D7]. KSP 2.3.15 release notes: "Enforce minimum supported Gradle (8.13+) and KGP (2.2.10+)" [L GitHub]. KSP 2.3.x is KSP2 and no longer tied to one Kotlin version | KSP 2.3.15 + Kotlin 2.5.0 | Docs are stale (2.4.x). Works [S]. Open issue google/ksp#3334 on 2.3.15 (risk 4) |
| Compose compiler ↔ Kotlin | "The Compose compiler has been merged into the Kotlin repository since Kotlin 2.0.0 … ships simultaneously with Kotlin and will always be compatible with Kotlin of the same version." [D8]. `compose-compiler-gradle-plugin` 2.5.0 published 2026-12-02 with Kotlin [L] | plugin alias uses `jetbrainsKotlinAndroid` | OK by construction |
| Compose 1.13 / Coil 3.7 ↔ compileSdk | Compose UI 1.13 notes: "compileSdk for Compose libraries updated to 37.1. This will require transitively updating compileSdk for all apps and libraries using Compose." [D9]. AAR metadata: `ui-android` 1.13.1 and `coil-core-android` 3.7.0 have `minCompileSdk=37, minCompileMinorSdk=1`. `ui-android` 1.14.0-alpha02 has `minCompileMinorSdk=2` and AGP ≥ 9.4.0. material3 1.5.0, core 1.19.1 and zxing-cpp 3.2.1 have `minCompileMinorSdk=0` [L] | 37.2 | OK. `compileSdkMinor = 2` is required (1 would be enough for stable) |
| Hilt/Dagger ↔ Kotlin metadata | `dagger-compiler` 2.61 POM depends on `kotlin-metadata-jvm` **2.3.21** (not shaded) [L]. It reads metadata up to 2.4.0. Kotlin 2.5 writes 2.5.0 → `[Hilt] Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0`. Issue **google/dagger#5415 "Kotlin 2.5.0 support" is open** (2026-12-04). A maintainer (bcorso) says to override it yourself: "so that you're not constantly blocked by Dagger's own version" [L GitHub] | override to 2.5.0 | **Override still needed** with the latest Dagger (2.61 is the latest; no newer pre-release) |
| androidx.hilt 1.4.0 ↔ Kotlin | `hilt-compiler` 1.4.0 uses KSP API + `room-compiler-processing` 2.8.4. It does not depend on kotlin-metadata-jvm [L POM] | | OK |
| Room3 3.0.3 ↔ KSP / Kotlin | KSP-only. Compiler POM: `kotlin-stdlib` 2.3.20, `symbol-processing-api` 2.0.10-1.0.24 (API only) [L POM]. 3.1.0-alpha04 notes mention Kotlin 2.5 ("Removed the watchosArm32 target, which Kotlin 2.5 no longer supports") [D10] | | OK [S] |
| Coil 3.7.0 ↔ Kotlin | Changelog: "Update Kotlin to 2.5.0", "minimum Kotlin language version to 2.3", "minimum SDK version to 24", "compile SDK to 37.1" [L CHANGELOG] | Kotlin 2.5.0, minSdk 28 | OK. Coil 3.7.0 classes carry metadata `mv=[2,3,0]` (`coil3/ImageLoader.class`, javap) [L], so Kotlin 2.4.x can read it too |
| aapt2 on an aarch64 host | AGP 9.5.3 `Aapt2FromMaven` contains `linux_arm64` [L, cached jar]. `aapt2-9.5.3-16666295-linux_arm64.jar` exists, and its binary is `ELF 64-bit … ARM aarch64` [L]. The SDK's `build-tools/37.0.0/aapt2` is x86-64 [L] | AGP 9.5.3 | Should work. Not yet exercised on the aarch64 build host (only the 9.6.0-alpha08 arm64 aapt2 is in the Gradle cache). Risk 1 |

Sources:
- D1 AGP 9.5 release notes: https://developer.android.com/build/releases/gradle-plugin (9.5.3: "No public issues were marked as fixed")
- D2 AGP/Gradle/API tables: https://developer.android.com/build/releases/about-agp
- D3 Gradle 9.9.3 compatibility matrix: https://docs.gradle.org/current/userguide/compatibility.html
- D4 AGP 9.6 preview notes: https://developer.android.com/build/releases/agp-preview
- D5 KGP ↔ Gradle/AGP table: https://kotlinlang.org/docs/gradle-configure-project.html
- D6 Kotlin ↔ AGP/R8: https://developer.android.com/build/kotlin-support
- D7 KSP overview: https://kotlinlang.org/docs/ksp-overview.html; KSP releases: https://github.com/google/ksp/releases
- D8 Compose compiler: https://kotlinlang.org/docs/compose-compiler-migration-and-setup.html (source `JetBrains/kotlin-web-site/docs/topics/compose-compiler-migration-guide.md`)
- D9 Compose UI release notes: https://developer.android.com/jetpack/androidx/releases/compose-ui
- D10 Room3 release notes: https://developer.android.com/jetpack/androidx/releases/room3
- Dagger: https://github.com/google/dagger/releases/tag/dagger-2.61, https://github.com/google/dagger/issues/5415
- Coil: https://github.com/coil-kt/coil/blob/main/CHANGELOG.md
- Icons: https://developer.android.com/develop/ui/compose/graphics/images/material
- Raw data: maven-metadata.xml from dl.google.com/android/maven2, repo1.maven.org/maven2, plugins.gradle.org/m2,
  packages.jetbrains.team/maven/p/kt/dev; services.gradle.org/versions/all; dl.google.com/android/repository/repository2-3.xml;
  api.adoptium.net; jdk.java.net/28.

## 3. Proposed edits

### Stable (`catalog-stable.diff`, relative to the current working tree)

What it does:
1. Coil 3.6.3 → 3.7.0. This is the only version change.
2. The hardcoded `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")` becomes a catalog entry tied to
   `jetbrainsKotlinAndroid`. A Kotlin bump then moves it too. The comment is corrected: Dagger does not "bundle" the
   library. It declares unshaded 2.3.21.
3. Optional: the wrapper gets `distributionSha256Sum` for gradle-9.9.3-bin.zip (value from
   `services.gradle.org/distributions/gradle-9.9.3-bin.zip.sha256`, fetched today). With it, the wrapper refuses a
   tampered download. Cost: when an upstream merge bumps `distributionUrl`, the checksum goes stale and the wrapper
   stops until it's updated (risk 9). Drop this hunk if that's unwanted.

`git apply --check` passes against the current tree.

```diff
--- a/gradle/libs.versions.toml
+++ b/gradle/libs.versions.toml
@@ -5,7 +5,7 @@
 androidGradlePlugin = "9.5.3"
 androidxHilt = "1.4.0"
 bcbpParser = "0.2.1"
-coil = "3.6.3"
+coil = "3.7.0"
 color-picker = "1.3.0"
 composeBom = "2026.12.00"
 composeKit = "v0.6.0"
@@ -83,6 +83,8 @@
 hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hiltAndroid" }
 hilt-android-compiler = { module = "com.google.dagger:hilt-android-compiler", version.ref = "hiltAndroid" }
 json = { module = "org.json:json", version.ref = "json" }
+# Hilt/Dagger reads Kotlin metadata with this library; keep it at the Kotlin version (google/dagger#5415).
+kotlin-metadata-jvm = { module = "org.jetbrains.kotlin:kotlin-metadata-jvm", version.ref = "jetbrainsKotlinAndroid" }
 json-sanitizer = { module = "com.mikesamuel:json-sanitizer", version.ref = "json-sanitizer" }
 junit = { module = "junit:junit", version.ref = "junit" }
 kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "kotlinxCoroutines" }
--- a/gradle/wrapper/gradle-wrapper.properties
+++ b/gradle/wrapper/gradle-wrapper.properties
@@ -2,5 +2,6 @@
 distributionBase=GRADLE_USER_HOME
 distributionPath=wrapper/dists
 distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip
+distributionSha256Sum=4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b
 zipStoreBase=GRADLE_USER_HOME
 zipStorePath=wrapper/dists
--- a/app/build.gradle.kts
+++ b/app/build.gradle.kts
@@ -149,8 +149,10 @@
     // hilt
     implementation(libs.hilt.android)
     ksp(libs.hilt.android.compiler)
-    // WORKAROUND: Hilt 2.61 bundles kotlin-metadata-jvm that only reads metadata <= 2.4
-    ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")
+    // WORKAROUND: Dagger/Hilt 2.61 depends on kotlin-metadata-jvm 2.3.21, which reads metadata only up to 2.4.
+    // Kotlin 2.5 writes 2.5 metadata, so pin the reader to the Kotlin version. Drop when Dagger ships >= 2.5
+    // (https://github.com/google/dagger/issues/5415).
+    ksp(libs.kotlin.metadata.jvm)
     ksp(libs.androidx.hilt.compiler)
 
     // http requests
```

Alternatives for the override, from the #5415 thread:
- `dependencies { constraints { ksp(libs.kotlin.metadata.jvm) } }` only raises the version if Dagger still pulls the
  library. It adds nothing once Dagger drops it.
- `resolutionStrategy.force(...)` on all configurations. This is broader than needed. Don't use it.

The direct `ksp(...)` form is the one that was built [S], so the diff keeps it.

Not in the diff: `compileSdkMinor = 2` stays as is. `shell.nix` `platformVersions = [ "37" ]` should become 37.2 for Nix
users (risk 7). That is outside the catalog/wrapper/app scope and needs a check that nixpkgs `androidenv` accepts minor
platforms.

### Pre-release (`catalog-prerelease.diff`, do not apply)

Checked live: the dev repo has `2.5.20-dev-7447` for KGP, the compose and serialization plugin markers,
`compose-compiler-gradle-plugin` and `kotlin-metadata-jvm` (HTTP 200). The nightly URL equals `downloadUrl` in
`services.gradle.org/versions/all`.

Relative to the current tree. It contains the stable changes (Coil, metadata entry) plus: Gradle 10.0.0 nightly
20261206 (`distributions-snapshots` URL), AGP 9.6.0-alpha08, Kotlin 2.5.20-dev-7447 (and the JetBrains dev repo in
`settings.gradle.kts`, limited to `org.jetbrains.kotlin*`), `compose-bom-alpha` 2026.12.00 (module name change, not only
version), material3 1.6.0-alpha02, Room3 3.1.0-alpha04, sqlite 2.8.0-alpha04, Nav3 1.3.0-alpha06, lifecycle
2.12.0-alpha07, activity 1.14.0-alpha03, core 1.20.0-rc01, AboutLibraries 15.4.0-rc01, preference 1.3.0-alpha01,
Robolectric 4.19-beta-1, espresso 3.8.0-alpha04, androidx.test.ext:junit 1.4.0-alpha04. `git apply --check` passes.
The sandbox built the same set except Coil 3.7.0, espresso and test-ext junit [S]. It has never been built on the aarch64 build host.
Not for release: F-Droid reproducible builds cannot use a Gradle nightly or the JetBrains dev repo.

## 4. Replacing deprecated or redundant libraries

Counts are import lines and files in `app/src` (187 .kt files, 44 under test). Grep only. Nothing was changed.

| Library | Status | Usage | Native replacement | Effort | Recommendation | Order |
|---|---|---|---|---|---|---|
| accompanist-permissions 0.37.3 | Last release 2025-04-28. Repo last push 2025-08-18. API is `@ExperimentalPermissionsApi` | 1 file (`MainActivity.kt`: 2 imports, 1 `rememberPermissionState(POST_NOTIFICATIONS)`) | `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` + `ContextCompat.checkSelfPermission` | XS | Replace | 1 |
| androidx.preference:preference-ktx 1.2.1 | 2023 release. Pulls fragment and recyclerview | 1 file (`AppModule.kt:77`, `getDefaultSharedPreferences`) | `context.getSharedPreferences("${packageName}_preferences", MODE_PRIVATE)`. This is the same file, so existing settings are kept | XS | Replace | 2 |
| AppCompat (transitive via MDC) | Not needed in a Compose app | 1 file (`ScanActivity : AppCompatActivity`) | `ComponentActivity` (activity-compose is already a dependency) | XS–S (check that `ScanActivity` uses no AppCompat-only API) | Replace | 3 |
| com.google.android.material 1.14.0 (MDC views) | Not deprecated, but no code uses it | 0 code imports. 2 XML themes (`values/` and `values-night/themes.xml`, parent `Theme.MaterialComponents.DayNight.DarkActionBar`) | `android:Theme.Material.Light.NoActionBar` / `Theme.DeviceDefault.DayNight` (platform). Compose `MaterialTheme` already styles the UI | S (do it together with AppCompat. Check the status bar and splash colours) | Remove after step 3 | 4 |
| material-icons-extended 1.7.8 | "no longer maintained or recommended … can also increase the build time of your apps significantly" (D: Compose icons page). Frozen at 1.7.8 | 27 files, 56 distinct icon imports, about 90 `Icons.*` uses | Material Symbols vector XML in `res/drawable` + `painterResource`. Or a small Kotlin file of `ImageVector`s copied from the icon sources for the 56 icons used | M (mechanical, but touches 27 files) | Replace. Google says it slows builds. The sandbox saw a 101 MB debug APK and suspected this artifact [S, cause inferred] | 5 |
| Ktor client 3.6.2 + OkHttp engine | Current, not deprecated. Two HTTP stacks are in the APK | 2 main files (`PassbookApi.kt`, `WebviewView.kt`) + 1 test (`PassbookApiTest.kt` uses `mockwebserver3`). No direct okhttp3 imports | OkHttp only (keeps mockwebserver3 tests). Or `HttpURLConnection` | S | Optional. Drop Ktor, keep OkHttp: about 210 KB dex less ([S] estimate) | 6 |
| zxing core 3.5.4 (encode) vs zxing-cpp 3.2.1 (decode) | Both current. zxing-cpp's Android AAR has no writer API [S] | Main: 8 files (only `MultiFormatWriter` in `BarCode.kt` + the `BarcodeFormat` enum. It is **persisted by name**: `Pass.barCodes` is a JSON column via `persistence/TypeConverters.kt`, read back with `BarcodeFormat.valueOf`). Test: 10 files (`MultiFormatReader`, `HybridBinarizer` in decode tests) | zxing-cpp writer needs our own JNI build. A local enum would decouple the DB from zxing | M | **Keep both.** At most, introduce an own `BarcodeFormat` enum later. If it keeps the same constant names, stored data still parses and no DB migration is needed | — |
| org.json (platform) + org.json:json (tests) | Platform API, 0 dex. Test artifact only replaces the android.jar stubs | Main 13 files, test 11 files | kotlinx-serialization-json (already have serialization core) | M (24 files of parsing code) | Keep. It's readability only, no size or speed gain | — |
| json-sanitizer 1.2.3 | Old (2021) but stable. All 3 GitHub advisories (GHSA-g8jj-899q-8x3j, GHSA-mm8j-9x84-m9cv, GHSA-8rf5-92jh-3vc9) affect < 1.2.2 only [L] | 1 file (`JsonLoader.kt`) | none needed | — | Keep. It makes broken pass.json from issuers parse | — |
| dd-plist 1.31 | Current | 1 file (`LocalizationParser.kt`, ASCII plist `.strings`) | hand-written `.strings` parser | S | Keep | — |
| mockito 5.25.0 vs mockk 1.14.13 (2026-12-01) | Both current | mockito: 4 test files | mockk | S | Keep mockito. No gain from switching | — |
| robolectric 4.18.1 | Current | 18 test files | — | — | Keep | — |
| espresso-core 3.7.0 | Catalog entry only | 0 uses. Not referenced in `app/build.gradle.kts` (no `androidTest` source set) | — | XS | Delete the catalog line (cleanup, no version change) | with step 1 |
| androidx.test.ext:junit 1.3.0 | Current | 0 direct imports, but `androidx.test.core.app` (`ApplicationProvider`) is imported 9 times. It most likely comes through this artifact | `androidx.test:core` directly | — | **Keep.** Don't drop it without adding `androidx.test:core` | — |

Suggested order: 1 (accompanist) → 2 (preference) → 3 + 4 (AppCompat + MDC theme, one change) → 5 (icons) → 6 (Ktor,
optional). Each step is one commit and one build. Do these after the first successful build on the stable track, not
together with the version bump.

## 5. Risks for the first real build

1. **aapt2 on aarch64 (the aarch64 build host).**
   - What: AGP 9.5.3 picks `aapt2-…-linux_arm64` (string in `Aapt2FromMaven`, verified). The artifact exists and is an
     aarch64 ELF. But only the 9.6.0-alpha08 arm64 aapt2 has ever run on the aarch64 build host. The SDK's build-tools 37.0.0 aapt2 is
     x86-64, so `android.aapt2FromMavenOverride` cannot point there.
   - Detect: `processDebugResources` / `mergeDebugResources` fails with an exec or "AAPT2 … Daemon startup failed" error.
   - Fallback: none at the same AGP on this host. Use AGP 9.6.0-alpha08 locally (its arm64 aapt2 has already run on this
     host for another project), or build on an x86-64 machine.
2. **Kotlin 2.5.0 is outside the documented range.** KGP 2.5.0 lists Gradle 8.14–9.8.1 and AGP 8.8.2–9.4.1. We use
   Gradle 9.9.3 and AGP 9.5.3.
   - Detect: KGP deprecation or "unsupported Gradle/AGP" warnings with `--warning-mode=all`, or plugin-apply errors.
   - Fallback in order:
     - Gradle 9.8.1, the documented ceiling (9.8.2 is already outside it; AGP 9.5 needs ≥ 9.6.0). This loses the 9.9.1/9.9.2
       security fixes (version-catalog code injection, daemon registry) unless 9.8.x got backports. Not checked: the earlier
       research reports the fixes for 9.9.1/9.9.2 only [S].
     - AGP 9.4.1. It still allows compileSdk 37.2 (needs ≥ 9.4.0) and Compose 1.13 (AAR min AGP 9.1.0).
     - Kotlin 2.4.21. Then the metadata override can go. Coil 3.7.0 can stay (its metadata is 2.3).
3. **Hilt and Kotlin metadata.**
   - What: without the override, `hiltJavaCompileDebug` fails with "Provided Metadata instance has version 2.5.0, while
     maximum supported version is 2.4.0".
   - Detect: that message.
   - Fallback: keep the override (already in the tree), or use `-Xmetadata-version=2.4.0` (a hack, [S]), or Kotlin 2.4.21.
   - Also: Dagger 2.61 turned on strict `@AssistedInject` validation, duplicate map-key detection, and rejection of
     private Kotlin declarations. The app has 3 `@AssistedInject` classes (`CreateViewModel`, `BackfillWorker`,
     `UpdateWorker`) in the same module that runs the processor. It has no `@IntoMap` and no private injected
     members (grep). Low risk.
   - Escape hatch: `-Adagger.strictAssistedInjectValidation=DISABLED`, or Hilt 2.60.1.
4. **KSP 2.3.15 intermittent failure.**
   - What: google/ksp#3334 (open, 2026-12-04): `KspAATask fails intermittently with "Number of loaded files in snapshots
     differs" in ClasspathSnapshot.diff`.
   - Detect: `kspDebugKotlin` fails with that text, and a rerun passes.
   - Fallback: KSP 2.3.14 (supports KGP ≥ 2.2.10 and is version-independent).
5. **Configuration cache and Gradle 9.9 / AGP 9.5 differences.**
   - What: `gradle.properties` has `org.gradle.configuration-cache=true` with `problems=warn`. The sandbox saw
     "debugCompileClasspath was resolved during configuration time" (likely AboutLibraries) [S].
   - Detect: warnings in the CC report (`build/reports/configuration-cache`).
   - Fallback: none needed while `problems=warn`. Don't switch it to `fail` in the same change.
6. **Coil 3.7.0 is one day old (2026-12-08) and has never been built here.**
   - What: it was compiled with Kotlin 2.5.0, requires compileSdk 37.1 (we have 37.2) and minSdk 24 (we have 28). It
     adds a new disk-cache sizing rule.
   - Detect: compile errors in Coil call sites, or images not loading at runtime.
   - Fallback: Coil 3.6.3 (built [S]).
7. **SDK platform 37.2 must be installed.**
   - What: the aarch64 build host has `platforms/android-37.2` and build-tools 37.0.0 (checked). Nix users get only platform "37" from
     `shell.nix`.
   - Detect: "failed to find target with hash string 'android-37.2'", or a `checkDebugAarMetadata` error about 37.1.
   - Fallback: install `platforms;android-37.2` (sdkmanager, when allowed), or update `shell.nix`. Don't lower
     `compileSdkMinor` below 1: Compose 1.13.1 and Coil 3.7.0 need 37.1.
8. **New deprecation warnings.**
   - What: Compose 1.13 deprecates `Locale.current` (`CreateView.kt:878`), plus 3 older deprecations (`DataDetection.kt`,
     `PassLinks.kt:39`) [S]. The `mise.toml` comment says ktlint plugin 15.0.0 runs engine 1.8.0 by default, the same as the
     hook (not checked here), so formatting rules should agree.
   - Detect: compiler warnings. They only fail the build if `allWarningsAsErrors` is set (it is not) or `ktlintCheck` fails.
   - Fallback: fix the one-line `LocalLocale.current` change, or ktlint plugin 14.2.0.
9. **Gradle wrapper checksum.**
   - What: after the stable diff, a wrong or stale `distributionSha256Sum` stops the wrapper.
   - Detect: "Verification of Gradle distribution failed".
   - Fallback: compare with `https://services.gradle.org/distributions/gradle-9.9.3-bin.zip.sha256` and fix the value.
     Never remove the line to get past it.
10. **RAM on a small shared build host and the shared daemons.**
    - What: the first build downloads several hundred MB and runs the Kotlin daemon and KSP. 8 GB are shared with
      other sessions. `org.gradle.jvmargs=-Xmx2048m`.
    - Detect: OOM / "Gradle build daemon disappeared".
    - Fallback: a lower-priority `./gradlew --no-daemon …` in its own resource scope. Check
      `free -h` first. **Never `./gradlew --stop`**.
