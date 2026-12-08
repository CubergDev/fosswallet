# FossWallet forks, issues and PRs: live refresh

Date: 2026-12-09. Source: live GitHub API through `gh` (read-only), plus a blob-less cache repo at
`~/.cache/fosswallet/forks.git` (upstream + all 44 reachable forks as remotes, upstream `refs/pull/*` and tags).
Baseline for the delta: `research/cloud-2026-12-09/` (forks.md, forks-analysis.json, issues-prs.md, advisor.md).
Nothing from the forks was built or run. "Applies" means a textual cherry-pick or squash-merge test only.
Raw data: `raw/` (232 KB; issue bodies and non-maintainer comment bodies removed, the maintainer's e-mail redacted).

## Summary

- Upstream did not move: `main` is still `f41887e` (2026-12-02) and the latest tag is `v0.52.0` (2026-11-08).
- Correction: `main` is 11 commits past `v0.52.0`, incl. 6 unreleased maintainer migrations (Nav 3, Coil 3, Room 3, zxing 3.5.4, Ktor, compose-kit 0.6.0; #808–#813).
- Forks did not move: every fork branch has the same commits as in the cloud snapshot; the only new fork is ours; no forks of forks.
- The same 12 PRs and 22 issues are open; nothing was opened, closed or merged after 2026-12-02.
- #669 resolved: its first commit `671e4127` is already in main as #668, so the PR conflicts, but the feature commit `8c007ce7` applies cleanly.
- Clean applies on `f41887e`: `8c007ce7`, #638 Hex, `43065620`, #622, #676 (rejected), `486a7f8` (superseded); all else conflicts as cloud said.
- `43065620` (PassContentSerializer) applies but will not compile: no `PassContent.Numeric` branch (#793).
- Upstream-first: the `flatMapMerge` search leak and the BCBP `serialNumber` bug are confirmed on `main`; no issue or PR covers them.
- Corrections: upstream `backup` is the rebased copy (not 7s26simon's); the maintainer's nav-bar fix `de17d7b7` also clears the 3-button scrim.
- compose-kit PR #30 is still open, so #681 stays blocked.

## Upstream state

| Item | Value |
|---|---|
| `main` | `f41887e1` "Bump nixpkgs … (#821)", 2026-12-02. The same as the cloud baseline |
| Latest release / tag | `v0.52.0` (`c3cbc9b6`), published 2026-11-08. Before it: v0.51.0 (10-10), v0.50.0 (09-17), v0.49.1 / v0.49.0 (08-01) |
| Commits on `main` after `f41887e` | none |
| Commits on `main` after `v0.52.0` | 11. Six maintainer PRs merged on 2026-11-08 **after** the release commit `c3cbc9b6`: #808 Navigation 3, #809 Coil 3, #810 Room 3, #811 zxing 3.5.4 / no ECI, #812 OkHttp→Ktor, #813 compose-kit v0.6.0. Then 5 dependabot bumps (#814–#817, #821). **Cloud said "only dependency bumps"; that is wrong.** So v0.52.0 users (and #823) run the pre-migration code, and our base `f41887e` contains unreleased migrations |
| Repo | 478 stars, `forks_count` 44 (the forks API lists 45; `scsinger` is listed but 404 on fetch). Every fork has `forks_count` 0: no forks of forks |

Branches (ahead/behind relative to `main`, by `git rev-list --left-right`):

| Branch | Ahead | Behind | Last commit | What it does |
|---|---|---|---|---|
| `main` | 0 | 0 | 2026-12-02 | protected default branch |
| `backup` | 1 | 88 | `800af4bd`; authored 2026-06-22, re-committed 2026-08-02 | "Add initial backup impl" by SeineEloquenz. `persistence/backup/{BackupExporter,BackupImporter,BackupFormat,BackupSerializers}`, serializers on the model classes, round-trip tests. 15 files, +730. Cherry-pick: 9 files / 11 hunks (model classes changed under #797) |
| `528-search-for-locations` | 1 | 253 | `009243e5`, 2026-03-09 | PR #532 "Add initial geocoding implementation" (the maintainer's, parked). Cherry-pick: 3 files / 8 hunks |
| `dependabot/gradle/kotlin-797f4b2755` | 1 | 1 | `080c6d47`, 2026-12-02 | PR #822: kotlin group, 15 updates. GitHub says mergeable |

No new upstream branch since the cloud snapshot.

## Forks with work

Method:
1. Every branch of every fork was fetched (blob-less).
2. For each branch, the commits in `upstream/main..branch` (no merges) were classified:
   - in main by patch-id (`git cherry`);
   - in main by subject, ignoring the `(#N)` suffix, because upstream squashes;
   - unique.
3. Each unique commit was mapped to the upstream PR heads that contain it, using the live PR states.

Results:
- 94 fork branches are ahead of main.
- After dropping our own fork's copies, 77 branches have unique commits.
- Most of these are already merged through squashed PRs, or closed. Full list: `raw/fork-branches.json`.

All conflict counts below were measured one item at a time against `f41887e`. Multi-commit cherry-picks stop at the first conflicting commit. For noisy branches a squash-merge was used instead.

| Fork | Branch / commit | Unique | What | Applies on `f41887e`? | Symbols still match? | Verdict |
|---|---|---|---|---|---|---|
| 7s26simon | `8c007ce7` (PR #669) | 1 | "Save to device (.pkpasses)" via CreateDocument, next to share-export | **clean** (3 files, +78) | yes: `originalPassFile`, `PassBundler.bundle`, `BundleShareResult`, `nothing_to_export`, `export_skipped_passes` exist; it adds its own 3 strings | **Take** |
| 7s26simon | PR #669 as a whole (`671e4127`, `37957ffa`, `8c007ce7`) | 3 | `671e4127` = #668, already merged (identical patch-id to `ea15961b`); `37957ffa` adds a stray `gradle-daemon-jvm.properties` | conflict: 4 files / 6 hunks (squash) | n/a | Do not apply the PR head; take `8c007ce7` only |
| 7s26simon | `6fea09d7` `7393695a` `762a84e4` (#667) | 3 | OLED black theme + System/Light/Dark selector | conflict: first commit 3 files / 4 hunks; PR squash 4 files / 6 hunks | not checked (conflicts) | Take, rebase by hand |
| 7s26simon | `740ea6e9` (#666) | 1 | Persist tag filter + filter panel state | conflict: 3 files / 7 hunks | not checked | Take, rebase by hand |
| 7s26simon | `04a7191f` (#670, closed) | 1 | `tags.json` inside exported bundles | conflict: 3 files / 4 hunks | not checked | Skip. Maintainer: own backup format, pkpass stays pristine |
| JSchmerling | `Hex` / PR #638 (tip `fcea3315`) | 23 (noisy) | Hex entry + validation in TagCreator | **clean** (squash, 1 file) | yes: `nz.eloque.compose_kit.input.SimpleTextField` exists in compose-kit v0.6.0 (signature not compared); icons-extended is a dependency | **Take** (squash) |
| JSchmerling | `dm` / PR #546 (tip `b4c246d7`) | 10 | Colourless passes follow dark mode | conflict: 1 file / 1 hunk (`PassViewComponents.kt`) | not checked | Maybe; the maintainer questioned the need |
| JSchmerling | `Widget` / PR #718 (tip `2b53ff3e`) | 126 | Glance widgets (QR + pass card), LauncherService | conflict: 9 files / 16 hunks | n/a | Reference only (Phase 3) |
| JSchmerling | `Declutter2` / PR #681 (tip `6fd8e56e`) | 11 | Filter UI into WalletScaffoldWithFilter | conflict: 3 files / 5 hunks | needs compose-kit#30 (still **open**) | Wait |
| JSchmerling | `readme-update` / #622 | 6 | README typos, logo SVG | clean | docs | Not needed for our fork (we rewrite README) |
| JSchmerling | `Rtl` / #676 (closed) | 4 | RTL-aware string joins | clean | n/a | Skip; rejected upstream |
| JSchmerling | `suspend-addendum` | 10 | suspend settings/VM calls | conflict: 4 files / 7 hunks | n/a | Skip |
| JSchmerling | `Triple-toggle` | 1 | unused component | n/a | n/a | Skip |
| kl3pt0gr4ph | `43065620` (`feat/405-export-created-passes`) | 1 | `PassContentSerializer` (PassField → pass.json) + round-trip test | **clean** (2 new files) | **drifted**: no `PassContent.Numeric` branch (added by #793), so the `when` is not exhaustive and will not compile; `textAlignment`, `dataDetectorTypes` and `row` on `PassField` are not serialized | Take, then fix by hand (XS) |
| SeineEloquenz (kept in neuos) | `de17d7b7` (`neuos/535-…`) | 1 | Transparent status and navigation bars; contrast enforcement off | conflict: 1 file / 1 hunk (`MainActivity.kt`; context moved to Nav 3) | yes | Take only as a gesture-nav-only variant. As written it also clears the 3-button scrim, which the maintainer objected to on #739 |
| Vader77Darth | `bdc67630` (#739) | 1 | `navigationBarStyle = SystemBarStyle.light(0,0)` | conflict: 1 file / 1 hunk | yes | Same caveat as above |
| adzwoolly | `03d0e419` | 1 | 5 fixes incl. search `flatMapMerge`→`flatMapLatest` | conflict: 8 files / 11 hunks | mostly obsolete (ktor, no printlns) | Re-type the one-line search fix only |
| adzwoolly | `bfd642f1` | 1 | Auto-group by `groupingIdentifier` | conflict: 7 files / 19 hunks (Room schema 29/30 collide) | n/a | Re-implement in fork DB (Phase 2) |
| adzwoolly | `2d5f75fc` | 1 | Tappable URLs in back fields | conflict: 2 files / 5 hunks | n/a | Re-check first: upstream #802/#803 added links and data detectors |
| adzwoolly | `15f69701` | 1 | Full `.fosswallet` backup | conflict: 2 files / 2 hunks | n/a | Reference only; start from upstream `backup` |
| adzwoolly | `b91aeac2`, `e55f2230`, `6b617e24`, `03c96731`, `21f4bb51` | — | editor, logoText, strip images, code quality | conflicts (2–7 files each) | n/a | Ideas only |
| LeechCoder3 | `main` (`7a41399`…`5ad9cda`, 20 commits) | 20 | RemoteViews pass widget + config activity | conflict: 1 file / 1 hunk (`app/build.gradle.kts` only); 13 files, +1018 | n/a | Option for Phase 3 (drop the build.gradle hunk and CI). Commits have no linked GitHub account; credit the fork owner |
| mintsoft | `names` (`aaa9837` etc.) | 17 (12 without PR) | Passenger name on list cards | conflict: `ui/card/PassContent.kt`, no `<<<` hunks (conflict kind not inspected) | n/a | Re-type (~45 lines) |
| toldenburger | `worktree-geofence-passes` | 3 | Geofence reminders | conflict: 10 files / 22 hunks | n/a | Skip (Play services) |
| IslamKHALIL | `copilot/*` (`55293fd1`, `08ca7a88`) | 15 | Manual reorder sort | conflict: 10 files / 21 hunks | n/a | Reference only. **Correction:** the commits are only in `copilot/build-testing-pipeline` and `copilot/fix-failing-checks`. `main` and `pass-manual-reorder` are 0 ahead |
| iByteABit256 | `486a7f8` (#588, closed) | 1 | Swap newest/oldest comparators | clean | applies, but upstream relabelled them Latest/Earliest (#597), so applying it would now invert "Latest" | Skip |
| nielstron | `feat/edit-pass-view` (#494, closed) | 9 | Edit created passes | conflict: 12 files / 60 hunks | n/a | Reference only |
| 7s26simon / neuos / ramitha1111 | `backup` copies | 1 | upstream `backup` | — | — | Use upstream's `800af4bd` |
| PaperTobi, demrk58 | `main` | 15 / 2 | Rebrands | — | — | Skip |
| ramitha1111 | `cloudtune/*`, `main` | 1–2 | Delete CI workflows (eval harness) | — | — | Skip |
| nielstron (19 branches), seb1220, pH-Valiu, Airyzz, airon90, weblate, xmgz | various | — | merged via squashed PRs, or closed and superseded | — | — | Nothing to take |

## PRs

Open (12, unchanged). GitHub `mergeable_state` was read twice; `blocked` means mergeable but needs approval.

| # | Author | Title | GitHub state | Our test | Verdict for us |
|---|---|---|---|---|---|
| 822 | dependabot | kotlin group, 15 updates | mergeable (blocked) | — | Covered by our own toolchain work |
| 776 | weblate | Translations | **clean**, base `f41887e1` | — | Take after upstream merges it, or merge the tag |
| 739 | Vader77Darth | Gesture bar background | dirty | 1 hunk | Gesture-only variant (see forks table) |
| 718 | JSchmerling | Add Widget | dirty (30 files, 129 commits) | 9 files / 16 hunks | Reference. The only review is the author's description of the two widgets; there are no review comments, which settles the cloud caveat |
| 681 | JSchmerling | Declutter (fixed) | dirty | 3 / 5 | Blocked on compose-kit#30 (open, last update 2026-08-01) |
| 669 | 7s26simon | Save export to device | dirty | head 4 / 6; `8c007ce7` clean | Take `8c007ce7` |
| 667 | 7s26simon | Theme selector + OLED | dirty | 4 / 6 | Take, rebase |
| 666 | 7s26simon | Persist tag filter | dirty | 3 / 7 | Take, rebase |
| 638 | JSchmerling | Hex in TagCreator | mergeable (blocked) | clean | Take |
| 622 | JSchmerling | README | mergeable (blocked) | clean | No. One maintainer review question: "Why duplicate the icon?" |
| 546 | JSchmerling | Dark-mode colourless passes | dirty | 1 hunk | Maybe |
| 532 | SeineEloquenz | Geocoding | dirty | 3 / 8 | No; maintainer's parked work |

Closed or merged in the last 90 days (since 2026-09-10): 71.
- 65 merged:
  - 20 dependabot bumps;
  - 2 Weblate updates (#708, #745);
  - #744 share targets;
  - the 2026-10-04 wave: #705, #761–#765, #768–#773;
  - the 2026-11-07/08 v0.52.0 wave: #790–#813;
  - contributor PRs: #751 and #752 (seb1220), #753, #756, #757 and #775 (nielstron).
- 6 closed without merging:
  - 4 superseded by maintainer redos: #779 (by #757), #758 (by #763), #755 (by #756), #735 (by #764);
  - #676 rejected;
  - #819 superseded by #822.

All of these were already in the cloud report. **No PR was opened, closed or merged after 2026-12-02.** `gh pr list` stopped at #398. The full REST list (`raw/pr-states.tsv`, all 558 PRs) shows no older PR that is open or was closed after 2026-09-10.

Maintainer stances found in comments since 2026-09-10:
- **#739:** gesture navigation only; 3-button navigation keeps the backdrop.
- **#676:** RTL is handled by Android.
- **#775:** multi-select across passes, images and PDFs was reverted; only passes go through the file picker.
- **#788:** Nextcloud and repeating backups are out of scope. "Use Seedvault (Android backup)". So upstream relies on `allowBackup` on purpose. That matters for the advisor's token-leak point.
- **#783:** gate and boarding group are not in BCBP.
- **#748:** calendar end falls back to `expirationDate`; the maintainer is open to a better heuristic.
- **#766:** "we should add all detected barcodes to the created pass" (not done yet).

## Issues

Open (22, unchanged): #823, #820, #780, #748, #746, #733, #732, #720, #719, #665, #619, #608, #604, #599, #596, #593, #528, #505, #476, #434, #405, #241.

What changed since cloud: nothing. #780's `updated_at` of 2026-12-06 has no visible cause (no timeline events, labels or comments).

Closed in the last 90 days (19). The fixing PR is named by the maintainer only for #754, #766/#767 and #591; the others are matched by title:

| Issue | Closed as | Why |
|---|---|---|
| #818 | duplicate | Fairphone density bug (#710) |
| #789 | completed | Fixed by #790 (content provider notify) [inferred from titles] |
| #788 | not planned | Nextcloud sync |
| #783 | not planned | BCBP gate and seat |
| #767, #766 | completed | Fixed by #775 |
| #754 | completed | Fixed by #756 |
| #747 | completed | SVG images, #761 [inferred] |
| #743 | completed | 400 Bad Request; probably #705 [inferred] |
| #742 | completed | Gadgetbridge sync, probably #790 [inferred] |
| #728 | not planned | Same barcode gives the same id |
| #725 | completed | AZTEC UTF, probably #768 [inferred] |
| #724 | completed | Fullscreen-only brightness, #762 [inferred] |
| #723 | completed | Codabar, #757 [inferred] |
| #702 | completed | Device registration / HTTP 204, #705 [inferred] |
| #699 | completed | Share targets, #744 [inferred] |
| #680 | not planned | Stale |
| #591 | completed | Fixed by #605 |
| #557 | completed | Update date, #765 [inferred] |

Issues that matter for us, in order:
1. **#823** D-Ticket detail crash (S–M; needs a sample pass; upstream-first).
2. **#780** swipe toggle (XS).
3. **#732** NFC reader mode while a barcode is shown (S).
4. **#746** barcode size (S).
5. **#820** date format (S–M).
6. **#748** calendar end (S; maintainer invites ideas).
7. **#604 / #405 / #596** backup and export of created passes. Fork work from the `backup` branch plus `43065620`.
8. **#434** widget (Phase 3).
9. **#593, #719, #720**: probably fixed in v0.52.0; verify on device.

## Delta vs cloud-2026-12-09

New:
- Our fork CubergDev/fosswallet, created 2026-12-08 22:54Z. It carries copies of the upstream branches.
- No other new fork, branch, commit, PR, issue, comment, tag or release.

Already merged upstream (drop from any todo):
- `671e4127` "Make pass bundle export/import honest and resilient" = #668 (`ea15961b`). Do not cherry-pick it with #669.
- `7s26simon/fix-backup-import` = #668 plus the gradle-daemon file add/delete. Nothing left.
- `JSchmerling/Spruce-up-insert` = #649, merged 2026-07-13. Cloud listed the branch without its status.
- seb1220 (#751, #752) and nielstron's #756, #757, #775 branches: merged.

Corrected:
- **Main after v0.52.0 is not only dependency bumps.** #808–#813 (Nav 3, Coil 3, Room 3, zxing 3.5.4, Ktor, compose-kit 0.6.0) were merged after the release commit and are unreleased. A downstream that merges only release tags would not have them yet; our phase-0 base `f41887e` has them.
- **#669 contradiction.** The PR head conflicts: 4 files / 6 hunks squashed, or 2 files / 2 hunks when picking `671e4127` first. The reason is that `671e4127` is already in main as #668. The feature commit `8c007ce7` alone applies cleanly, and every symbol it uses exists on main. Our verdict: take `8c007ce7` only.
- **`43065620`** is not usable as is. It applies cleanly, but #793's `PassContent.Numeric` breaks its exhaustive `when`, and it does not serialize the newer `PassField` attributes.
- **Backup direction.** `upstream/backup` `800af4bd` is the rebased one (author date 2026-06-22, commit date 2026-08-02, parent v0.49.1). `7s26simon/backup` `a9177b13` is the original 2026-06-22 snapshot.
- **IslamKHALIL.** The reorder work lives only on `copilot/*` branches, not on `main` or `pass-manual-reorder`.
- **Nav-bar fix.** `de17d7b7` (the maintainer's) is not automatically better than #739. Both remove the 3-button backdrop. A gesture-only condition must be added.
- **#718 review remarks.** The cached text could not be confirmed. Live, the PR has no reviews and only one comment, by the author.
- **`486a7f8`** applies cleanly but must not be taken: it would invert the renamed "Latest" option.
- **Fork count.** 45 forks listed including ours. 44 are reachable; `scsinger` returns 404.

## Take list (ordered)

Base: upstream `f41887e`. Keep the original author on cherry-picks (`git cherry-pick -x`). None of this is built yet.

1. `8c007ce7d7f82f48ae30a44977c00a337fb3b06c`: save export to device. Author: 7s26simon (#669). Clean.
2. JSchmerling `Hex` / PR #638 (tip `fcea3315ab`). Squash; author JSchmerling. Clean.
3. `430656200e2686654046ff41ce5fa37d2ff94fed`: PassContentSerializer. Author: kl3pt0gr4ph. Applies cleanly, but needs a follow-up commit: add the `Numeric` case and the new `PassField` attributes.
4. Nav-bar: base it on `de17d7b70a115dade650b3f65117bbf6709276b9` (SeineEloquenz) or `bdc67630` (Vader77Darth, #739). 1 hunk. Make it gesture-only as the maintainer asked on #739.
5. #667, OLED theme + selector: `6fea09d7559c08b8234858887ef4b793c3dd161e`, `7393695a29810b8125572d84a31bb34eea585a73`, `762a84e447b5b5e8c9d5192c0eaf61f8e956bdc0`. Author: 7s26simon. Conflicts: 3–4 files.
6. #666, persist tag filter: `740ea6e9d46a8c9d3b97e4662bc39bc56480e8cc`. Author: 7s26simon. Conflicts: 3 files / 7 hunks.
7. #546, dark-mode colourless passes: squash of `JSchmerling/dm` (tip `b4c246d7a1`). Author: JSchmerling. 1 hunk. Optional; the maintainer was unconvinced.
8. Later (Phase 2–3, reference or re-implement, not cherry-pick):
   - upstream `backup` `800af4bd` (SeineEloquenz);
   - adzwoolly `bfd642f1` (groupingIdentifier) and `2d5f75fc` (URLs; re-check against #802/#803);
   - LeechCoder3 widget (`7a41399`..`5ad9cda`) or JSchmerling #718;
   - mintsoft `aaa9837` (passenger name).

## Upstream-first list

Upstream is still on the same `main`. Items 1, 2 and 4 were read in the code on `f41887e`. No existing issue or PR was found for items 1, 2 and 4. GitHub search (issues and PRs, open and closed) was run with: flatMapMerge, flatMapLatest, search, serialNumber, ticketIndicator, duplicate, replaced, poster, generic fields, semantic, leak, BCBP.

1. **Search uses `flatMapMerge`** (`ui/screens/wallet/WalletViewModel.kt:60`: `queryState.flatMapMerge { passStore.filtered(it.query) }`).
   - `PassStore.filtered` maps `PassRepository.filtered`, which returns a Room `Flow<List<PassWithMetadata>>`. Room flows never complete.
   - So every keystroke adds a collector that stays alive. Old queries keep emitting, and once 16 are active, new queries are never collected.
   - Fix: `flatMapLatest`. XS.
   - Existing: none. #503 and #442 are older, closed search bugs and not this one.
   - Credit: adzwoolly `03d0e419` found it first.
2. **BCBP pass `serialNumber = bcbp.ticketIndicator`** (`ui/screens/scan/ScanViewModel.kt:118`).
   - The meaning of `ticketIndicator` (the one-character e-ticket flag, usually "E") comes from the cloud review. I did not re-check it against the BCBPParser library.
   - If that is right, most scanned boarding passes share one serial.
   - The pass id is `sha256(barcodes)`, so ids do not collide. Any later (type, serial) logic would break.
   - Suggested serial: PNR + flight + date + seq.
   - Existing: none. Related, closed: #728 and #210, both about duplicate handling.
3. **#823** D-Ticket detail crash. Existing issue #823, open; the maintainer asked for the pass by e-mail.
   - It is reported on v0.52.0, which is before the Nav 3 / Room 3 / Coil 3 migrations, so reproduce on both v0.52.0 and `main`.
   - If we get a sample, the fix and a regression test should go upstream.
4. **Fields lost for an unknown style key** (`parsing/PassParser.kt:66–86`). **Code path confirmed, real trigger not verified.**
   - Any pass whose style key is none of eventTicket, boardingPass, coupon or storeCard becomes `PassType.Generic`.
   - `optJSONObject("generic")` then returns null, so all field lists are empty.
   - Apple's newer poster and semantic styles are, as far as I know, declared via `preferredStyleSchemes` while the standard style key stays. If so, real passes do not hit this. Check with a real iOS 26 poster pass before filing.
   - Existing: none.
5. Smaller candidates:
   - #780 swipe toggle (issue exists, no PR);
   - #732 NFC reader mode (issue exists; the maintainer said he would look);
   - #748 calendar-end heuristic (the maintainer asked for suggestions).

   Read CONTRIBUTING.md first: discuss in the issue, one change per PR.
