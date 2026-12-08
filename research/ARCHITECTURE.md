# Architecture of the downstream fork

Status: proposal, 2026-12-09, against upstream `f41887e` (v0.52.0). The maintainer's decisions are at the end. Roadmap: [ROADMAP.md](ROADMAP.md).

## Goals and constraints
1. **Cheap upstream merges.** Upstream is active (a release every 3–6 weeks: v0.48.0 2026-07-13 … v0.52.0 2026-11-08). Every line we change in an upstream file is a
   possible conflict on every merge. Target: fewer than ~30 changed lines in upstream files, each one a call into
   fork code.
2. **Upstream-first.** A fix that every FossWallet user needs goes upstream as a small PR; the fork carries it only
   until upstream merges it.
3. **No data loss on upgrade, ever.** The fork must survive upstream adding migrations at any time.
4. **Public repo.** Test passes are synthetic; no personal data in fixtures.
5. One maintainer: every layer must be justified by a concrete feature on the roadmap.

## What upstream looks like (facts used below)
- One Gradle module `:app`, package `nz.eloque.foss_wallet`, Hilt DI (`app/AppModule.kt`), Room `WalletDb`
  **version 31** with auto-migrations, Navigation 3 (`ui/Route.kt`, `ui/WalletApp.kt`), WorkManager.
- `PassStore` is the single write path: `add`, `update`, `backfill`, `delete`, `import`, `create`. It is a concrete
  class with no events or listeners.
- Pass id (`Pass.id`, the Room primary key) is `sha256(pass.json)` for imported passes, `sha256(barcodes)` for
  created passes, and the old id is reused only on web-service updates and backfill (`overridingId`). The id is also
  the folder name under `filesDir`, the WorkManager job name, the shortcut URI and the Catima provider key.
- BCBP (boarding-pass barcode) passes get `serialNumber = bcbp.ticketIndicator` (`ui/screens/scan/ScanViewModel.kt:118`),
  usually `"E"`: they share serials.
- `allowBackup="true"` and both backup rule files are the unedited samples: everything, tokens included, goes to
  cloud backup.

## 1. Module layout

**Recommended: fork Gradle modules + a thin glue package inside `:app`.**

```
:app                                   upstream, edited only at the hook points listed in §5
  └─ src/main/java/dev/cuberg/keeppu/glue/    fork-only files inside :app: adapters Pass ↔ fork model, Hilt modules,
                                       UI entry points. New files only, so no merge conflicts.
:fork:core        (Kotlin/JVM)         pure logic, no Android: pass identity keys, BCBP semantics, relevance rules,
                                       trip grouping. Unit-tested on the JVM, fast.
:fork:data        (Android library)    the fork's own Room database, DAOs, repositories, its own schema exports.
:fork:ui          (Android library)    fork screens and components (Compose), only when the first fork screen
                                       lands. Not before.
```

Why: `:app` cannot be split without rewriting upstream (the model, the DB and the UI live together), and fork
modules cannot depend on `:app` (cycle). So fork modules define their own small model (`PassRef`: id, type ids,
serial, dates, barcode) and the glue package in `:app` maps upstream's `Pass` onto it. Upstream renames then break
only the glue, at compile time, in one place.

Alternatives considered:
- *Everything in `:app` under a fork package.* Simplest; no Gradle work. But no compile-time wall: fork code starts
  calling upstream internals everywhere, and merges get harder over time. Acceptable only if the fork stays tiny.
- *Extract upstream's model/DB into `:core` modules.* Best structure, but it moves every upstream file: each upstream
  merge becomes a manual port. That is a hard fork in disguise. Rejected while we track upstream.
- *Fork code in product-flavor source sets.* Flavors are used only for `foss`/`gms` (decision E), not as the home
  of fork code: every flavor doubles the build variants and the code paths to test.

Module creation is deferred until the first feature needs it (Phase 2); Phase 0–1 changes are upstream-first fixes
and branding, which need no new modules. Decided (A): modules when needed.

## 2. Fork database

**Recommended: a separate Room database `fork.db` in `:fork:data`, version 1, own schema exports.**

- Upstream's `WalletDb` stays untouched: a table or migration of ours in it would take version 32, and upstream's
  next migration 31→32 would then be skipped or fail on every fork user's device. This is the worst merge hazard
  of all, because it surfaces on users' phones, not at compile time.
- Fork tables (all keyed by upstream's `passId` as plain TEXT, no cross-database foreign keys):
  `pass_identity` (natural key → passId), `pass_semantics`, `relevance_state` (next trigger, last shown),
  `trip` / `trip_member`, `update_schedule` (next check, ETag/Last-Modified).
- Consistency without cross-DB transactions: fork rows are derived data. A reconciler (§4) rebuilds or drops them
  from upstream's pass list; every fork write is idempotent. Losing `fork.db` loses no user data, only caches and
  fork-only settings.
- Fork settings: DataStore (own file), never upstream's `SharedPreferences` keys.

Alternatives: tables in `WalletDb` (rejected, above); a second set of entities in the same SQLite file with its own
`RoomDatabase` class (two Room instances on one file fight over `user_version`; rejected); JSON files (fine for a
handful of settings, not for queries over trips and triggers).

## 3. Pass identity

Problem: re-importing a newer version of a pass (new pass.json, same `passTypeIdentifier` + `serialNumber`) creates
a second pass with a new sha256 id. Created and BCBP passes have no stable natural key at all.

**Recommended:** keep upstream's `Pass.id` as the primary key forever (it is a folder name, job name, shortcut URI
and provider key), and add a **natural key** used only to find an existing pass:

| Origin | Natural key |
|---|---|
| pkpass | `pkpass:` + `passTypeIdentifier` `|` `serialNumber` `|` `teamIdentifier` |
| BCBP scan | `bcbp:` + PNR `|` carrier `|` flight number `|` Julian date `|` from `|` to `|` passenger name hash |
| created by hand | none (upstream behaviour: barcode hash) |

On import: compute the key, look it up, and if found pass the existing id as `overridingId` (the update path already
does exactly this). Security: replace silently only when the signer certificate matches the stored one (needs
signature verification, Phase 2); until then, ask the user "replace the existing pass?".

Where it lives: this is an upstream bug (duplicates on re-import; BCBP serial "E"), so the **identity lookup goes
upstream first** as a PR touching `PassStore.add` and the BCBP serial in `ScanViewModel`. If upstream declines, the fork keeps
the lookup in `pass_identity` (fork.db) behind the import hook (§5). Decided (B): upstream PR first.

## 4. How fork code sees upstream data

**Recommended: observe, don't intercept, except at two hooks.**

- **Reconciler (no upstream change).** A `@Singleton` in glue collects `PassStore.allPasses()` (a Room flow),
  diffs the id set against fork.db, derives fork rows for new/changed passes, deletes rows of removed passes. Runs
  on app start and on every flow emission. This covers semantics, relevance, trips and cleanup.
- **Hooks (upstream change, minimal).** Only where behaviour must change before upstream acts:
  1. *Import*: before `insert` in `PassStore.add`, ask an injected `ImportPolicy` for an `overridingId`
     (identity, §3). Default implementation = upstream behaviour.
  2. *Navigation*: one entry in the settings screen and one slot on the pass screen that render fork composables.
  Both are injected through Hilt (`@BindsOptionalOf` or a default binding), so upstream code compiles and runs
  unchanged without the fork modules. The interface shape is itself upstreamable ("extension points").

Alternatives: a listener interface called from every `PassStore` method (more upstream lines, and the flow already
gives the same information); Room `InvalidationTracker` on upstream tables (works, but couples us to upstream table
names); subclassing `PassStore` (it is final, and Hilt binds the concrete class).

## 5. Hook points in upstream files (budget)

| File | Change | Lines |
|---|---|---|
| `settings.gradle.kts` | `include(":fork:core", ":fork:data")` | 1 |
| `app/build.gradle.kts` | `applicationId`, `versionCode/Name` from a fork properties file, deps on fork modules, signing config | ~10 |
| `persistence/PassStore.kt` | `ImportPolicy` call in `add` (only if upstream declines §3) | ~4 |
| `ui/WalletApp.kt`, settings screen | fork entry points | ~6 |
| `res/xml/backup_rules.xml`, `data_extraction_rules.xml` | exclude auth tokens / include fork.db (security fix: upstream first) | ~8 |

Everything else is new files.

## 6. Identity of the app (name, id, signing)

- `applicationId = dev.cuberg.keeppu` (decision C) so the fork installs next to upstream.
  **`namespace` stays `nz.eloque.foss_wallet`**: changing it rewrites every `R` import in upstream code. Fork modules get `dev.cuberg.keeppu.*` namespaces.
- App name: `app_name` is a single non-translatable string, so one override in a fork resource set is enough.
- Version: own SemVer from 1.0.0; `versionCode` from a fork scheme (never lower than a previously released code);
  "based on FossWallet x.y.z" on the About screen.
- Signing: a new release key, kept outside the repo and backed up offline; the debug build keeps `.dev`.
- Flavors `foss` / `gms` (decision E) only add `src/gms/` and the GMS module; branding is shared.

## 7. Testing

- `:fork:core`: JVM unit tests (no Robolectric), the bulk of fork logic.
- A synthetic pkpass/BCBP fixture corpus under `fork/testdata/` (generated, never real passes). The PII hook guards it.
- `fork.db`: Room migration tests from the first schema version on.
- Upstream tests keep running unchanged (`just test`).

## Decisions (2026-12-09, maintainer)
- **C. Name and id:** **Keeppu** (keep + kippu, "ticket"), `applicationId = dev.cuberg.keeppu` (same scheme as the
  maintainer's other fork; the domain is owned). Fork module namespaces: `dev.cuberg.keeppu.*`. §6 is updated.
- **D. Distribution:** GitHub Releases + Obtainium first, IzzyOnDroid at 1.0, F-Droid main repo only after the
  build is reproducible.
- **E. Google Play services:** FOSS by default **plus a separate `gms` flavor**. Flavor dimension `distribution`:
  `foss` (GitHub, Izzy, F-Droid; no proprietary dependency anywhere in its classpath) and `gms` (GitHub only).
  GMS code lives only in `src/gms/` and in a `:fork:gms` module that `foss` never depends on; features reach it
  through an interface with a no-op `foss` implementation. Each release checks the `foss` dependency tree for
  `com.google.android.gms` / `com.google.firebase` (a `just` recipe, once builds are allowed).
- **Time-box:** none; scope is reviewed at each upstream release merge instead.
- **A. Modules:** created when needed. Phase 0–1 = branding + upstream-first fixes in `:app`; `:fork:core` and
  `:fork:data` come with the first Phase 2 feature.
- **B. Pass identity:** upstream PR first (`PassStore.add` + BCBP serial); the fork carries the same change until
  upstream merges it; `pass_identity` in `fork.db` only if upstream declines.
