# Handoff (2026-12-09)

State of the Keeppu work for the next session, local or cloud. Rules: AGENTS.md. Plan: ROADMAP.md, design:
ARCHITECTURE.md.

## Branches
- `cuberg/phase0`: hygiene, research, 22 upstream bug fixes (one commit each), the Keeppu build
  (app/keeppu.gradle: applicationId dev.cuberg.keeppu, versions `<upstream>-keeppu.<forkRevision>`, unsigned release,
  ABI splits), the `:fork:core` module (offline airport table, flight legs) and the flight card under boarding
  passes (app/src/main/java/dev/cuberg/keeppu/glue), signing scripts, `just` recipes. Built with the stable
  toolchain (AGP 9.5.3, Kotlin 2.5.0, Gradle 9.9.3): 306 app + 7 core unit tests pass. Release 0.52.0-keeppu.1 runs
  on Android 17.
- `cuberg/prerelease-toolchain` (one commit on top): AGP 9.6.0-alpha08, Kotlin 2.5.20-dev-7447 (JetBrains kt/dev
  repository), Gradle 10.0.0 nightly, Compose BOM alpha, Material 3 1.6.0-alpha02, Room 3.1.0-alpha04 and other
  alphas. **Never built yet.** Build it, fix what breaks (risk list: live-2026-12-09/toolchain.md), then merge
  into phase0.

## Open, in order
1. Build the pre-release toolchain (`just debug`, `just test`).
2. Code review of `51ae698..cuberg/phase0`, focus: WalletApplication `runBlocking` + `enableSync()` at start, WebView
   cookie replay, PassCard images via `produceState` (commit "Resolve pass card image files off the main thread",
   can be dropped), the `PassParser.VERSION` bump with the 4096 px image cap during backfill, re-import returning
   `Replaced` ("already imported"). Then a second review and a simplify pass.
3. Design close to Google Wallet, Material 3 Expressive: a fork-owned boarding-pass screen hooked by one line
   (airline header, big route with cities, one line boarding · gate · seat · zone, barcode on a white rounded plate,
   tap for fullscreen at max brightness, a status card with the countdown in hours and minutes, details as a
   Material list); Expressive theme app-wide with dynamic color; wallet list cards next; other pass types later.
4. Optional online flight status (gate, status, baggage belt) behind a switch, keyless free sources only.
5. Not possible without a Room migration (upstream first): attachment primary key, If-Modified-Since for updates.
6. Docs: ROADMAP still says "no releases from pre-release toolchains" (stale), ARCHITECTURE needs the rename and
   `:fork:core`.

## Notes
- Builds: debug for work (`just debug`, `just install`), release only to hand out (`just release`, needs the
  maintainer's local signing keys; a cloud session cannot sign).
- Every fix in the bug list is an upstream PR candidate, but nothing goes upstream without the maintainer.
- The repository is public: test data stays synthetic.
