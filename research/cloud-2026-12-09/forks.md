# FossWallet forks: what is ahead of upstream, and is it worth taking?

Upstream: https://github.com/SeineEloquenz/fosswallet, `main` at `f41887e1` (2026-12-02).
Research date: 2026-12-08. Scratch clone with every fork as a remote: `/tmp/forks/fw`.
Raw per-branch data (every fork branch, its commits and their status): `/home/claude/research/forks-analysis.json`.

## How this was done

- **Fork list.** The GitHub forks API was read with WebFetch (`api.github.com/repos/SeineEloquenz/fosswallet/forks`). It listed 44 forks (the repository page says `forks_count: 43`). Every fork has `forks_count: 0`, so there are **no forks of forks**. Two other sources gave the same names:
  - the PR and issue authors on issues.ecosyste.ms, probed with `git ls-remote`;
  - the ecosyste.ms per-owner fork lists.
- **Comparison.** Every branch of every fork was fetched (blob-less partial clone). For each branch, `git log origin/main..<branch> --no-merges` gave the candidate commits. Each commit was then classified as follows:
  - **in main by patch-id**: `git cherry` shows the same change is already in `origin/main`;
  - **in main by subject**: the same commit subject is in `origin/main`, ignoring the `(#NNN)` suffix. This matters because upstream squash-merges PRs;
  - **in PR #N**: the commit is reachable from an upstream PR head (`refs/pull/N/head`; all 558 were fetched). The PR is marked *merged* when `(#N)` appears in a main commit subject.
- **Open PRs.** The open PR list came from the GitHub search API through WebFetch. There are 12 open PRs: #822, #776, #739, #718, #681, #669, #667, #666, #638, #622, #546, #532. Any other PR that is not in main is **closed without merging**.
- **Cherry-pick test.** Each interesting item was applied onto current `origin/main` in a scratch worktree, with `cherry-pick` for single commits or `merge --no-commit` for whole branches. The tables report conflicts as the number of conflicted files and `<<<<<<<` hunks. Nothing was compiled or run, so build status and behaviour are **not verified**.

Glossary:
- **ahead**: commits on the fork that upstream main does not have.
- **behind**: upstream commits the fork does not have.
- **superseded**: upstream later solved the same problem in a different way.
- **BCBP**: the IATA Bar Coded Boarding Pass format.
- **geofence**: a radius around a location; the OS signals when the phone enters it.
- **Glance**: Jetpack's Compose-style API for home-screen widgets.
- **RemoteViews**: the classic XML-based widget API.

## Fork inventory (45 names)

### Forks with real unique work (not in upstream main)

| Fork | Last push | Behind main | What is unique | Kind |
|---|---|---|---|---|
| [adzwoolly/fosswallet](https://github.com/adzwoolly/fosswallet) | 2026-06-05 | 182 | 105 commits: full UI/UX rewrite, visual pass editor, location/"nearby" passes, Glance widget, full backup, groupingIdentifier auto-grouping, many fixes | Original work, no PRs. AI-assisted (108 Claude co-author trailers) |
| [JSchmerling/fosswallet](https://github.com/JSchmerling/fosswallet) | 2026-11-11 | 5 (main) | Branches for open PRs #718 (widget), #681 (declutter), #546 (dark-mode passes), #638 (hex tag colour), #622 (README). Closed PR #676 (RTL). Unsubmitted `suspend-addendum` refactor and `Triple-toggle` | Mostly unmerged PRs |
| [7s26simon/fosswallet](https://github.com/7s26simon/fosswallet) | 2026-07-30 | 96 | Open PRs #666 (persist tag filter), #667 (theme selector + OLED black), #669 (save export to storage). Closed PR #670 (tags in export bundles) | Unmerged PRs |
| [LeechCoder3/fosswallet](https://github.com/LeechCoder3/fosswallet) | 2026-10-15 | 41 | 20 commits: RemoteViews home-screen pass widget ("Liquid Glass", 2 sizes, config activity) + CI workflow | Original, no PR |
| [toldenburger/fosswallet](https://github.com/toldenburger/fosswallet) | 2026-10-04 | 58 | Branch `worktree-geofence-passes`: geofence location reminders with lock-screen barcode notification | Original, no PR. **Uses Google Play services** |
| [IslamKHALIL/fosswallet](https://github.com/IslamKHALIL/fosswallet) | 2026-02-15 | 301 | Manual drag-to-reorder sorting plus Name/Created sort options (for open issue #149). Also Copilot-generated CI/test/docs | Original, no PR |
| [mintsoft/fosswallet](https://github.com/mintsoft/fosswallet) | 2026-12-02 | 96 (`names`) | Passenger-name display on list cards with a heuristic key lookup (continues closed PR #212). Fork auto-sync workflows | Closed PR + own |
| [kl3pt0gr4ph/fosswallet](https://github.com/kl3pt0gr4ph/fosswallet) | 2026-08-12 | 79 | `PassContentSerializer` (field → pass.json), first step toward exporting created passes (issue #405 per branch name) | Original WIP, no PR |
| [Vader77Darth/fosswallet-fork](https://github.com/Vader77Darth/fosswallet-fork) | 2026-09-12 | 68 | Gesture-bar background fix (open PR #739) | Unmerged PR |
| [neuos/fosswallet](https://github.com/neuos/fosswallet) | 2026-10-17 | 39 | Mostly copies of maintainer branches. One maintainer commit deleted upstream: `de17d7b` "Fix navigation bar issue" (branch `535-full-screen-indicators-background-is-wrong`). DataMatrix commit (PR #779, closed) is superseded by #757 | Preserved maintainer WIP |

### Forks with unique commits but little or no value for an app fork

| Fork | Why it's not useful |
|---|---|
| [PaperTobi/wallet](https://github.com/PaperTobi/wallet) | Rebrand only: app name "Wallet", `applicationId com.fivius.wallet`. Deletes fastlane metadata and CI workflows, bumps versions. No app code changes. Up to date (1 behind) |
| [demrk58/interwallet](https://github.com/demrk58/interwallet) | Rebrand only, to "Interwallet" (manifest, strings, theme names) |
| [ramitha1111/fosswallet](https://github.com/ramitha1111/fosswallet) | "[skip ci] CloudTune eval" commits that only delete `.github/workflows/*`. Looks like an automated evaluation harness. Also copies of upstream maintainer branches |
| [airon90/fosswallet](https://github.com/airon90/fosswallet) | Stale 2025 copies of maintainer branches (#82 D-Ticket layout = closed PR #101; #83 swipe prototype). Both superseded |
| [weblate/fosswallet](https://github.com/weblate/fosswallet) | Weblate translation bot fork. Same 2025 maintainer-branch copies as airon90 |
| [iByteABit256/fosswallet](https://github.com/iByteABit256/fosswallet) | `486a7f8` "Fixed newest/oldest sort options being opposite" (PR #588, closed). Upstream instead renamed the options to Latest/Earliest in #597, so this is superseded *(my inference from the commit subjects and the current `SortOption.kt`)*. Cherry-picks cleanly, but don't apply it on top of #597 without checking |
| [xmgz/fosswallet](https://github.com/xmgz/fosswallet) | es/gl strings (PR #48). Superseded: upstream has `values-es` and `values-gl` via Weblate |
| [Airyzz/fosswallet](https://github.com/Airyzz/fosswallet) | `webview` branch (PR #382) superseded by upstream #389/#395. Other branches merged |
| [nielstron/fosswallet](https://github.com/nielstron/fosswallet) | 23 branches, all merged or closed. Closed and not superseded: **#494 edit-pass-view** (editing created passes). Superseded: #502/#516 (BCBP; upstream has #580 BCBP importer), #609 (image scanning; `ImageScanner.kt` replaced by #775), #610 (back navigation; upstream #615) |

### Forks with no unique work (identical to or behind upstream)

Beryesa, IchinichiQ (its `shortcut_adaptive_icons` is merged), RomanK2311, Shiho-Patch, User858525242, aibroyt, bluebrother, drift8797, julianfeder (`fix-time-zones` merged), jojkoloski, lunyaUwU, makeitstop-no1readspolicy, mhoward540, mohr-m, mrotschi, platelminto, quokkawiki, rondadon, scauloste, sid115, soshial (BCBP back-fields branches merged), zaid007320 (patch merged), seb1220 (#751 and #752 both merged), pH-Valiu (relevantDates = #387, merged).

**PR comment facts relayed by the coordinator** (live GitHub data that I did not read myself):
- #779 (neuos DataMatrix) was declared already implemented by #757. This matches my check: `PKBarcodeFormatDataMatrix` came into main in #757.
- #735 was subsumed by #764. No fork branch I found points at #735.
- #755 was superseded by #756. This matches: nielstron's `typed-barcode-navigation` is merged as #756.
- #676 (RTL ordering) was rejected.

### Could not inspect

- **scsinger/fosswallet**: listed by the forks API, but `git fetch` returns an auth prompt (HTTP 404). It is probably disabled, deleted or made private since.
- **rwetzlmayr/fosswallet**: known to ecosyste.ms but missing from the GitHub forks list, and the fetch fails the same way. Probably deleted.
- **Codeberg**: the search API returned 429 (rate limited). WebSearch found no Codeberg or GitLab FossWallet mirror or fork. The GitLab search API returned nothing. (gitlab.com/TheOneWithTheBraid/f_wallet is a different Flutter project, and j4imefoo/PassWallet is a PassAndroid fork.)
- Fork lookup by name only covered GitHub. A renamed fork would only show up if the GitHub forks API listed it; it did list the renamed ones (PaperTobi/wallet, demrk58/interwallet, Vader77Darth/fosswallet-fork).

## Detailed notes on the valuable items

### 1. adzwoolly/fosswallet: the biggest divergent fork

105 commits, May 17 to June 5 2026, forked at a point 182 commits behind current main. 108 files changed, +11,177/−2,063. `applicationId` changed to `uk.adamwoollen.fosswallet`. It adds AGENTS.md and CLAUDE.md, and every commit carries a Claude co-author trailer. Commit messages are good: conventional-commit style with explanations.

Feature groups:
- **Visual pass editor** (replaces CreateView): `b91aeac` adds editing, custom fields and hex colour input; then `d62d2b7` and `61921fa`. Upstream has **no pass editing** at all. nielstron's PR #494 attempted it and was closed.
- **Location / "nearby" passes**:
  - `65127d6` location-based pass surfacing;
  - `f88c06d` foreground service;
  - `e604e8a` per-pass `maxDistance`;
  - `2a04bf5` `relevantText` in notifications;
  - `a91b06f` "nearby passes" Glance widget.

  It uses Android location APIs plus a foreground service, not Play services (checked the imports of `LocationUpdateManager.kt`). It requests `ACCESS_BACKGROUND_LOCATION`.
- **Full backup export/import (`.fosswallet` file)**: `15f6970`, `023bb1c`, `9a2ed19`, `12ecc58`. Upstream only has the maintainer's unfinished `backup` branch.
- **Spec fixes**:
  - `bfd642f` auto-groups boarding passes and event tickets by `groupingIdentifier`. Not in upstream; upstream only groups passes imported together from one `.pkpasses` bundle.
  - `6b617e2` shows strip images on generic and store-card passes.
  - `03c9673` uses the strip aspect ratio from the spec.
  - `2d5f75f` makes URLs in back fields tappable.
  - `87b5463` removes a 29-char name limit; this limit only existed in its own editor.
  - `e55f223` fixes logoText being overwritten. Note that upstream #575 *deliberately* sets `logoText = name`, so this only makes sense together with the editor.
- **Code-quality fixes**:
  - `03d0e41` "five critical bugs". The `flatMapMerge` → `flatMapLatest` search race is **still present upstream** (`WalletViewModel.kt:60`). The println/OkHttp parts are obsolete: upstream no longer has printlns and moved to ktor.
  - `21f4bb5` (singleton ImageLoader, `@Singleton SettingsStore`, suspend DAO inserts).
- **Big UI redesign**: card "pile/stack" home, fanned groups, perforation and detail card, blob backdrop, noise grain, monochrome header icon, chip filter row. This is opinionated and visually very different from upstream.
- **Dependency changes**:
  - zxing 3.3.3 → 3.5.3. Upstream pins 3.3.3 on purpose because of issue #184, so this is a **risk**.
  - Coil 2 → 3, Glance 1.1.1, DataStore replacing SharedPreferences.
  - `androidx.ui.text.google.fonts`, which loads fonts through Google Play services; there is a fallback, but it matters for a FOSS build.
  - Compose screenshot-test plugin.
  - Room schemas 26–30. These **collide** with upstream's own schema numbers, so a database migration path must be redone.

**Cherry-pick reality:**

| What | Result |
|---|---|
| Merging the whole fork | conflicts in about 60 files |
| `bfd642f` alone (groupingIdentifier) | 7 files, 19 hunks (mostly Room schema JSON + PassStore/DAO) |
| `03d0e41` | 8 files, 11 hunks |
| `2d5f75f` | 2 files, 5 hunks |
| `e55f223` | 3 files |

Best used as a **source of ideas and re-implementations**, not as a merge base. The highest-value ports:
1. `flatMapLatest` search fix (one line, by hand);
2. groupingIdentifier auto-grouping;
3. tappable back-field URLs;
4. the nearby/location feature (Play-free);
5. backup format;
6. pass editor.

### 2. JSchmerling/fosswallet: the most active contributor's unmerged PRs

JSchmerling is the second-largest upstream contributor. Branch tips:

| Branch | PR / status | What | Applies to main? |
|---|---|---|---|
| `Widget` (`2b53ff3e11`, 126 commits) | **#718 open** "Add Widget" | Glance pass-card widget. Refactors ShortcutService into LauncherService, adds Share/Launcher buttons on the pass card footer, Material transit icons, boarding-pass card shape. Relates to open issue #434 | merge: 9 files, 16 hunks |
| `Declutter2` (`6fd8e56e6b`) | **#681 open** "Declutter the main screen (fixed)" (issue #599) | Moves filter UI into a WalletScaffoldWithFilter, ArchiveSearch icon | merge: 3 files, 5 hunks |
| `dm` (`b4c246d7a1`) | **#546 open** (issue #733) | Passes without a background colour follow dark mode (colour-deriving helpers) | merge: 1 file, 1 hunk |
| `Hex` (`fcea3315ab`) | **#638 open** (issue #608) | Hex code entry in TagCreator, with validation | **clean merge** |
| `Rtl` (`b8b20fcbb0`) | #676 closed, unmerged. Per the coordinator, who read the PR comments, the maintainer **rejected** the RTL ordering approach | `joinToStringRtlAware` for export toast text | **clean merge**, but upstream rejected the approach |
| `readme-update` | **#622 open** | README typos, logo SVG | clean merge |
| `suspend-addendum` (`312c0a3`) | never submitted | Turns settings/ViewModel calls into suspend functions on viewModelScope/IO. Appears to follow upstream #536 "Launch coroutines from the viewmodel" *(inferred)* | merge: 4 files, 7 hunks |
| `Triple-toggle` | never submitted | Only adds a `TripleToggleButton` component, unused | n/a |

Commit history is noisy (many tiny web-UI commits like "fixing" and "fine-tuning"). Squash when importing.

### 3. 7s26simon/fosswallet: small, clean, self-contained PRs

All commits are dated 2026-07-05, with good commit messages.

| Commit | PR | What | Cherry-pick onto main |
|---|---|---|---|
| `740ea6e9d` | **#666 open** | Persist tag filter and filter-panel visibility in the wallet view | 3 files, 7 hunks |
| `6fea09d75`, `7393695a2`, `762a84e44` | **#667 open** | Pure-black (OLED) dark theme + System/Light/Dark theme selector. Upstream has **no theme selector** | 3 files, 4 hunks (first commit) |
| `8c007ce7d` | **#669 open** | "Save to device (.pkpasses)" via the system file picker (CreateDocument), next to share-export | **clean** |
| `04a7191f3` | #670 closed, unmerged | Writes `tags.json` into exported `.pkpasses` bundles and restores tags on import. Backward compatible | 3 files, 4 hunks |

`7s26simon/backup` (`a9177b1`) is a rebased copy of the maintainer's `backup` branch (see §9).

### 4. LeechCoder3/fosswallet: RemoteViews pass widget

- `7a41399` → `5ad9cda` (20 commits, 2026-10-14/15, author "Raspberry Pi OS" + LeechCoder3).
- Adds `PassWidgetProvider` (401 lines), `PassWidgetConfigActivity` for picking a pass, and two layouts (normal + compact "aligned to launcher grid"). It shows the original pass colours and logo, uses a "Liquid Glass" look and rounded corners. Plus `build-pass-widget.yml`, a CI workflow that builds debug APKs.
- `build.gradle.kts` is modified for CI debug signing and a build-number versionCode (the only merge conflict: 1 hunk). Drop that part.
- Compared with JSchmerling's #718: classic RemoteViews instead of Glance, with snapshot data stored in SharedPreferences per widget. It is self-contained (new files only), so it is much easier to integrate. Quality: functional-looking, no tests; commit messages like "Fix size2".
- Relates to open issue #434 (Widget). **Not PR'd upstream.**

### 5. toldenburger/fosswallet: geofence location reminders

Branch `worktree-geofence-passes`, 3 commits, written with Claude Sonnet:

| Commit | What |
|---|---|
| `f0f5920` | Opt-in "Location reminders" setting. Registers a geofence for each location of each non-archived pass (capped at 100). Entering one posts a high-priority, lock-screen-visible notification with the barcode. Geofences are refreshed on start, pass changes and boot |
| `59ded9f` | Per-pass toggle + radius (100–1000 m). Room schema 28 |
| `b89306c` | `docs/location_reminders.md`, a spec that discusses Google-free options |

- **Blocker for a FOSS/F-Droid fork:** it depends on `com.google.android.gms:play-services-location` (`GeofencingClient`). The author's own spec says the Google-free version is not implemented yet.
- Schema number 28 may collide with upstream migrations.
- Cherry-pick: the first commit conflicts in 4 files, 7 hunks.
- adzwoolly's "nearby passes" is the Play-free alternative.

### 6. IslamKHALIL/fosswallet: manual reorder sorting

- `55293fd1d` (human) + `08ca7a88b` (Copilot follow-up fixes). They add SortOption `Name`, `CreatedAt` and `Manual`, drag-to-reorder in WalletView, and a "show barcode" tooltip button on the pass card. This addresses open issue #149 "Sort options / Allow rearranging"; upstream still has only TimeAdded/Latest/Earliest.
- It uses `org.burnoutcrew.composereorderable:reorderable:0.9.6`, which is **unmaintained**. Its successor is `sh.calvin.reorderable`.
- It is 301 commits behind; the cherry-pick conflicts in 10 files, 21 hunks. Treat it as a reference implementation.
- The rest of the fork is Copilot-agent work: CI pipelines, "comprehensive" docs, tests and a branch-protection script, 3.4k lines. It also reverts AGP and fixes a Tooltip API break. Low value.

### 7. mintsoft/fosswallet: passenger name on list cards

- Branch `names`: closed PR #212 "Adding the name onto the list view" (`9cb0493`…`a838962`). Later commits:
  - `aaa9837` `Pass.nameGuess()`: looks up the keys paxname, fullname, passenger, passengerheading, passenger-name, sec_passenger and back_name, which the author checked against EasyJet, TUI, Swiss and Brussels Airlines passes;
  - `8ae5680` show it only on the list view;
  - `3648c1a` moved into the footer.
- Useful when a family has several boarding passes for the same flight.
- Tiny (about 45 lines of app code). The first commit conflicts in 4 files, 3 hunks; it is easiest to re-type.
- Branches `main`, `master` and `upstream-old` are only GitHub Actions fork-auto-sync workflows.

### 8. kl3pt0gr4ph/fosswallet: PassContentSerializer

- `430656200` (2026-08-13), branch `feat/405-export-created-passes`.
- Adds `PassContentSerializer`, the inverse of `FieldParser` (PassField → pass.json `JSONObject`: plain, currency, date/time/datetime with PK styles), and a parameterized round-trip test.
- **Cherry-picks cleanly.** It is only a building block; nothing calls it yet. It targets exporting user-created passes; upstream currently warns that created passes can't be exported (#563).

### 9. Navigation-bar fix (maintainer WIP preserved in neuos fork) and PR #739

- `de17d7b70`, by the upstream maintainer Alexander Linder (2026-08-10). It survives only in `neuos/535-full-screen-indicators-background-is-wrong`; the upstream branch was deleted.
- It calls `enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT), navigationBarStyle = …)` and sets `window.isNavigationBarContrastEnforced = false` on Q+.
- Upstream `MainActivity` still has a bare `enableEdgeToEdge()`, so the problem is presumably still there.
- Vader77Darth's open PR #739 (`bdc67630`) is a one-line alternative: `navigationBarStyle = SystemBarStyle.light(0, 0)`.
- Both conflict in a single hunk in `MainActivity.kt` (context drift only); this is trivial to apply by hand. I prefer the maintainer's version.
- Issue #535 is inferred from the branch name; I did not check its state.

Also maintainer WIP: the upstream `backup` branch (`800af4bd6`, "Add initial backup impl") still exists upstream and is mirrored in neuos/ramitha1111. The rebased copy in 7s26simon is `a9177b1`. Cherry-picking it conflicts in 9 files, 11 hunks.

## Ranking for an "ultimate fork"

1. **7s26simon**: four small, well-described features that upstream lacks:
   - OLED theme + theme selector;
   - save export to storage (clean);
   - tags in export bundles;
   - persistent tag filter.

   Best value for the effort.
2. **JSchmerling**: widget (#718), declutter (#681), dark-mode passes (#546, 1 hunk), hex tag colour (#638, clean). RTL (#676) merges cleanly but upstream rejected it. They are submitted upstream and may land eventually; check before porting.
3. **adzwoolly**: the largest feature set:
   - pass editor;
   - Play-free nearby/location + widget;
   - full backup;
   - groupingIdentifier;
   - tappable URLs;
   - search race fix.

   It is heavily diverged, so port feature by feature. Watch the zxing bump and schema numbering.
4. **LeechCoder3**: the easiest-to-integrate widget (new files only). Pick it or #718, not both.
5. **Maintainer nav-bar fix `de17d7b70`** (neuos), or PR #739: a one-hunk fix.
6. **IslamKHALIL**: a manual-reorder reference implementation (switch the reorder library).
7. **mintsoft**: passenger-name heuristic, a tiny quality-of-life change.
8. **kl3pt0gr4ph**: the serializer foundation for exporting created passes (clean).
9. **toldenburger**: a well-specified geofence reminder, but Play-services-only.
10. Everything else has no unique value: rebrands, superseded work, CI-only changes, or no commits.

## Quick-start cherry-pick list (onto upstream `main` f41887e1)

```
git remote add 7s26simon   https://github.com/7s26simon/fosswallet
git remote add JSchmerling https://github.com/JSchmerling/fosswallet
git remote add kl3pt0gr4ph https://github.com/kl3pt0gr4ph/fosswallet
git remote add neuos       https://github.com/neuos/fosswallet
git fetch --all
git cherry-pick 8c007ce7d7f82f48ae30a44977c00a337fb3b06c   # save export to storage (clean)
git cherry-pick 430656200e2686654046ff41ce5fa37d2ff94fed   # PassContentSerializer (clean)
git merge --squash JSchmerling/Hex                         # hex tag colour #638 (clean)
# (JSchmerling/Rtl #676 merges cleanly, but upstream rejected the approach; left out on purpose)
git cherry-pick de17d7b70a115dade650b3f65117bbf6709276b9   # nav bar fix (1 trivial hunk)
git merge --squash JSchmerling/dm                          # dark-mode passes #546 (1 hunk)
git cherry-pick 6fea09d7559c08b8234858887ef4b793c3dd161e 7393695a29810b8125572d84a31bb34eea585a73 762a84e447b5b5e8c9d5192c0eaf61f8e956bdc0  # OLED + theme selector (#667, ~4 hunks)
git cherry-pick 04a7191f358132c981804b68ba142c584edc77cb   # tags in export bundles (#670, ~4 hunks)
git cherry-pick 740ea6e9d46a8c9d3b97e4662bc39bc56480e8cc   # persist tag filter (#666, ~7 hunks)
# by hand: WalletViewModel.kt line 60 flatMapMerge -> flatMapLatest (from adzwoolly 03d0e419)
```

The conflict counts were measured against `f41887e1` one item at a time, not stacked, so they can change when several items are applied together. Nothing was built.
