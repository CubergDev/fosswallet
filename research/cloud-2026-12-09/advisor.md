# Advisor review: "ultimate" FossWallet fork

Independent Plan agent (read-only; did not see the research being produced). Full final report, verbatim.

## 1. Critique: what is wrong or weak in the reports

I checked these claims against upstream `f41887e` myself:

- **WRONG, forks.md says upstream pins zxing 3.3.3 because of #184.** Upstream is on 3.5.4 since #811 (`b3841a4`). So adzwoolly's zxing bump is not a risk.
- **Bad method, features.md finds "0 `nz/eloque` entries in baseline.prof".** A binary profile stores dex indexes, not class names. The only string in it is `classes.dex`, so a text search can't show anything. The conclusion still holds for another reason: there is no `baseline-prof.txt` and no baselineprofile plugin.
- **Overstated, "a posterGeneric pass renders empty".** It falls back to `PassType.Generic`, then `optJSONObject("generic")` returns null, so only the **fields** are missing. Barcode, logo and colours still render. The fix is XS.
- **Incomplete, the BCBP time-zone issue.** BCBP is the airline boarding-pass barcode format. The displayed date is already `Floating`, which is correct. But the reminder date and expiry are set to device-zone midnight. The bigger gap: **BCBP has no departure time at all.** An airport database gives you the time zone, not the time. So Live Updates for passes built from a BCBP scan need the time from somewhere else (a pkpass, the user, or a flight API).
- **Missed bug.** For BCBP passes, `serialNumber = bcbp.ticketIndicator`. That is the one-character "E" (e-ticket) flag, so most BCBP passes share the same serial. This breaks any dedup by (type, serial).
- **Half-truths about pass identity.** Imported passes use `sha256(pass.json)`; created passes use `sha256(barcodes)`. Each report gives only one of the two. Also, the pass id is used as the folder name under `filesDir`, the WorkManager job name, the shortcut URI and the Catima provider key. So **the primary key must not change.**
- **Understated search bug.** `flatMapMerge` over Room flows that never complete keeps piling up collectors. After 16 queries (the default concurrency limit), new searches are never collected. It is a leak, not only a race. Fix it upstream first.
- **Contradiction on #669.** forks.md says it applies cleanly as one cherry-pick; issues-prs.md says the PR conflicts. Re-test before relying on either.
- **Not verified:** "Startup-profile DEX layout needs obfuscation"; One UI 9 Now Bar acceptance (secondary sources only, test on a One UI 9 phone); the date of M3 1.5.0 stable (11-18 vs 12-02).
- **Confirmed:** native libraries are 16 KB-aligned. I checked both the zip alignment and the ELF LOAD segments (0x4000 in all four arm64 `.so` files).
- **Overreach.** Live flight status and airport open data (which officially covers up to the previous day only) don't belong in the early roadmap.

**What the reports missed:**

- **Security.**
  - Replace-on-reimport without checking the signature lets a hostile pass take over a real one, including its `webServiceURL` and auth token.
  - Exported or shared `.pkpasses` bundles leak `authenticationToken`.
  - `allowBackup` is on with empty rules, so tokens go to cloud backup.
  - The Catima provider exposes all passes to any app the user grants that permission.
  - Barcodes shown on the lock screen are readable by anyone holding the phone.
- **Database schema collisions.** Any Room migration in the fork collides with upstream's next version number (31→32). This is the number-one merge hazard.
- **Testing.** No plan for a fixture corpus, migration tests or benchmarks.
- **Licence and branding.** GPL-3 only needs source, licence and notices kept. But keeping the same applicationId with a different signing key means the fork can't install next to upstream, and keeping the name confuses users. Rename both.
- **Reproducibility.** Nightly or dev toolchains can't be used for reproducible F-Droid builds.
- **Bandwidth.** One maintainer with other projects. Time-box the work.

## 2. Strategy

**Recommendation: a downstream fork that tracks upstream, with an "upstream first" rule for fixes.** Don't hard-fork now:

- upstream is active, already on the newest SDK, and does the parser and spec work;
- the user has little time;
- re-evaluate if upstream's backup format or data model diverges from yours.

**Workflow:**

1. Keep an `upstream` mirror branch and a fork `main`.
2. **Merge** each upstream release tag into `main`. Don't rebase; the history is public.
3. Put fork code in new packages and modules; only touch upstream files through thin hooks.
4. Send bug fixes upstream as small PRs: the search fix, pass identity, posterGeneric, #823.

**Naming, versions and releases:**

- New name, and `applicationId io.github.cubergdev.<name>` (a GitHub-based id avoids needing a domain).
- Own SemVer starting at 1.0.0, with "based on FossWallet x.y" on the About screen. Use a versionCode scheme that encodes the ABI.
- New signing key, backed up offline, stored as a CI secret.
- Release channels in order: GitHub Releases + Obtainium first, then IzzyOnDroid at 1.0. The official F-Droid repo only after the reproducible build passes.

## 3. Roadmap

**Phase 0: setup (about 1–2 weeks)**
- Rename and new applicationId. (S)
- CI on JDK 21: ktlint, unit tests, release build, plus a non-blocking canary job on Gradle 10 nightly / AGP 9.6 alpha. (S)
- Toolchain on the stable track (S): versions exactly as tested in toolchain.md; `compileSdkMinor = 2` plus a `kotlin-metadata-jvm` override for Hilt; zxing-cpp 3.2.1, which cuts the APK by about 21%.
- Renovate with grouped updates. (S)
- Signing and ABI splits. (S)
- Anonymized pkpass fixture corpus with JVM tests. (M)

**Phase 1: quick wins, in this order**
1. `flatMapLatest` search fix. (XS)
2. Reproduce #823 with a sample pass. (S–M)
3. posterGeneric / footerFields fallback. (XS)
4. Identity-preserving re-import (see §4). (S)
5. Navigation-bar fix `de17d7b` (neuos fork), gesture-navigation only as the maintainer asked. (XS)
6. `JSchmerling/Hex` (#638). (XS)
7. #667 OLED theme + theme selector, then #666 persistent tag filter. (S)
8. `8c007ce` save export to device. (XS)
9. #780 swipe toggle, #746 barcode size, #732 NFC reader mode while a barcode is shown. Test #732 on a One UI 9 phone. (S each)
10. Remove `-dontobfuscate` and ship `mapping.txt`, after a device test. (S)
11. Drop AppCompat, MDC, accompanist and icons-extended. (M)
12. Baseline profile module. (M)

**Phase 2: core differentiators**
- Signature and manifest verification. (M)
- Semantics model. (M)
- Relevance engine, notification channels and a "Now" section. (M)
- Single update scheduler with conditional GET. (S–M)
- Auto-group by `groupingIdentifier`. (S)
- BCBP multi-leg split plus airport database. (M; BCBPParser already exposes `legs`)
- Backup, starting from upstream's `backup` branch `800af4b`, with its own format version. (M–L)
- Export of created passes using kl3pt0gr4ph `4306562`. (S)
- Trip timeline. (L)

**Phase 3: platform**
- Live Updates with MetricStyle, tested on the One UI 9 Now Bar. (M)
- Glance widgets: write fresh, using #718 as the reference, and stay inside the bitmap budget. (M)
- `requestAddTileService` prompt and dynamic shortcuts. (S)
- Adaptive two-pane layout. (M)

**Don't do, or defer:**
- Merging adzwoolly's fork whole, or its UI redesign.
- #670 (tags inside bundles).
- Google Play services geofencing, background location, Wear OS (Play services only).
- Quick Access Wallet / Wallet role: no effect on One UI.
- NFC VAS emulation, Samsung Wallet, Xiaomi/OPPO/vivo allowlisted APIs, AppFunctions, Digital Credentials.
- Paid flight APIs.
- Releases from pre-release toolchains, a higher bytecode target, bundled SQLite, Cronet.
- Tesseract OCR (text recognition; adds about 10–20 MB per language).

## 4. Architecture

- **Module boundaries.** Leave upstream `:app` as is. Fork code goes in new modules: `:core:pkpass-ext` (semantics, signature check); `:core:relevance` (pure Kotlin); `:data:airports`; `:data:forkdb`.
- **Fork database.** Use a **separate Room database** for fork-only tables: identity index, semantics, reminder state, trips, update schedule, flight overlay. This avoids version collisions with upstream. Hook into `PassStore.add/delete` for cleanup.
- **Pass identity.** Key = `passTypeIdentifier|serialNumber|teamIdentifier`. On re-import, look up the key and pass the existing id as `overridingId` (the update path already does this). Same verified signer: replace silently. Otherwise: ask the user. BCBP key = PNR + flight + date + leg + passenger.
- **Semantics.** A typed `PassSemantics` model, parsed from pkpass or synthesized from BCBP, stored in the fork database. Ask the maintainer why #806 reverted semantics.
- **Relevance engine.** `evaluate(pass, semantics, now) → triggers`. Schedule only the next trigger with OneTimeWork; no exact alarms. Promote to a Live Update only when the boarding time is known and imminent, or the user taps "I'm at the airport".
- **Trip timeline.** Group passes by PNR, `groupingIdentifier`, or chains where one leg's arrival airport is the next leg's departure with a gap under 24 h. airportsdata (MIT) is turned into a SQLite asset at build time, with a pinned data hash. The BCBP date has no year: infer the nearest one.
- **Update worker.** One periodic coordinator job with a network constraint, per-pass next-check times and `If-Modified-Since`. Cancel the old per-pass jobs (tag "update").

## 5. Decisions for the user (my default in bold)

1. Fork model: **downstream, tracking upstream**, or a hard fork.
2. Name and id: **new name + `io.github.cubergdev.*`**.
3. Distribution: **GitHub + Obtainium → IzzyOnDroid**, F-Droid main repo later.
4. Google Play services: **FOSS only**. Add a `gms` flavor only if you get a watch.
5. Scope: **time-box Phases 0–2 (about 3 months) and upstream the fixes** so the work outlives the fork.

### Critical files (upstream paths)
- app/src/main/java/nz/eloque/foss_wallet/persistence/PassStore.kt
- app/src/main/java/nz/eloque/foss_wallet/parsing/PassParser.kt
- app/src/main/java/nz/eloque/foss_wallet/ui/screens/scan/ScanViewModel.kt
- app/src/main/java/nz/eloque/foss_wallet/api/UpdateScheduler.kt
- app/src/main/java/nz/eloque/foss_wallet/ui/screens/wallet/WalletViewModel.kt
