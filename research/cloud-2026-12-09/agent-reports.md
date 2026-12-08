# Sub-agent tasks and final reports

Raw per-agent transcripts (every tool call) are NOT available: the cloud sandbox does not store session or sub-agent transcript files on disk (checked `~/.claude/projects`, only a tool-result cache exists). What is preserved:
- each agent's task (condensed from the exact prompt),
- each agent's final hand-back report (verbatim),
- each agent's full written report file in `../research/`.

Session date: 2026-12-08/09. Upstream: SeineEloquenz/fosswallet main `f41887e` (v0.52.0).

---

## 1. Forks analysis (general-purpose agent)
**Task:** list all forks of FossWallet; for each, find commits not in upstream (squash-merge aware: patch-id/subject matching, PR heads refs/pull/N), what/why, whether it matches an open PR / fixes an issue / is original; cherry-pick conflict test against main; rank by value. Output `research/forks.md`. Mid-run it was told that WebFetch of api.github.com returns live data (forks list, compare API).

**Final report (verbatim):**

The full report is in `/home/claude/research/forks.md`, with raw per-branch data in `/home/claude/research/forks-analysis.json`. The scratch clone with every fork added as a remote is `/tmp/forks/fw`. Nothing was compiled or run. The cherry-pick conflict counts were each measured alone against upstream main `f41887e1`, not stacked.

**Forks found and checked:** The GitHub forks API (read with WebFetch, same as your finding) lists 44 forks, all on one page. Every fork has 0 forks of its own, so there are no forks of forks. I fetched every branch of 43 of them (all except scsinger) and classified each commit:
- already in main, by patch-id or by commit subject, since upstream squash-merges;
- part of an upstream PR (all 558 PR heads fetched);
- or unique.

Open PRs (12, from the GitHub search API): #822, 776, 739, 718, 681, 669, 667, 666, 638, 622, 546, 532.

**Forks with unique work, ranked by value:**
1. **7s26simon** (all four are clean, self-contained PRs; upstream has none of these features):
   - `8c007ce7d` save export to device storage (open PR #669), cherry-picks cleanly;
   - `6fea09d75`, `7393695a2`, `762a84e44` OLED black theme plus System/Light/Dark selector (open #667, about 4 conflict hunks);
   - `04a7191f3` tags saved in export bundles (#670, closed, about 4 hunks);
   - `740ea6e9d` tag filter remembered (open #666, about 7 hunks).
2. **JSchmerling** (all unmerged PRs):
   - `Widget`: open #718, Glance-based widget, 16 hunks;
   - `Declutter2`: open #681, 5 hunks;
   - `dm`: dark mode for passes without a background colour, open #546, 1 hunk;
   - `Hex`: hex colour entry for tags, open #638, merges cleanly;
   - `Rtl`: #676 merges cleanly too, but upstream rejected it.
3. **adzwoolly**: 105 AI-assisted commits, 182 behind upstream, not offered as PRs. It has: a visual pass editor; "nearby passes" by location without Google Play services; a home-screen widget; full backup and restore; automatic grouping by `groupingIdentifier` (`bfd642f10`); tappable links in back fields (`2d5f75fcc`). Merging the whole fork conflicts in about 60 files, so port features one at a time. Two risks: it upgrades zxing, which upstream pins on purpose (issue #184) [ADVISOR: this is wrong, upstream is on 3.5.4], and its database schema numbers 26–30 collide with upstream's. One small fix is still needed upstream: `flatMapMerge` → `flatMapLatest` at `WalletViewModel.kt:60`, a search race fixed in `03d0e4197`.
4. **LeechCoder3** (`7a41399`..`5ad9cda`): a classic-API pass widget made of new files only, plus a CI workflow. One trivial conflict in `build.gradle.kts`. Choose it or #718, not both.
5. **Nav-bar fix `de17d7b70`**: by the upstream maintainer, kept only in neuos's fork after the upstream branch was deleted. Upstream `MainActivity` still lacks it. Alternative: Vader77Darth's open PR #739 (`bdc67630`).
6. **IslamKHALIL** `55293fd1d` + `08ca7a88b`: manual drag-to-reorder plus sort by name and by created date (issue #149). 21 hunks, reorder library unmaintained.
7. **mintsoft** `names` branch (`aaa983788`, `8ae5680cc`): passenger name on list cards. Continues closed PR #212.
8. **kl3pt0gr4ph** `430656200`: pass fields back into pass.json, first step toward exporting created passes (issue #405). Cherry-picks cleanly.
9. **toldenburger** (`f0f5920`, `59ded9f`, `b89306c`): location reminders with barcode in lock-screen notification; depends on Google Play services, not F-Droid-compatible.

**No value:** rebrands only (PaperTobi/wallet, demrk58/interwallet); CI-only (ramitha1111); superseded (Airyzz, xmgz, airon90, iByteABit256, most nielstron branches); no unique commits (Beryesa, IchinichiQ, RomanK2311, Shiho-Patch, User858525242, aibroyt, bluebrother, drift8797, julianfeder, jojkoloski, lunyaUwU, makeitstop-no1readspolicy, mhoward540, mohr-m, mrotschi, platelminto, quokkawiki, rondadon, scauloste, sid115, soshial, zaid007320, seb1220, pH-Valiu, weblate).

**Gaps:** scsinger/fosswallet can't be fetched (probably deleted/private); rwetzlmayr/fosswallet known only to ecosyste.ms, can't be fetched; Codeberg search rate-limited; issue numbers/states partly from stale ecosyste.ms data (2026-11-11) and branch names (inferred); fetching a third-party GitHub mirror proxy (gh.r-mj.com) was denied by the permission system, approach dropped.

---

## 2. Issues & PRs map (general-purpose agent, run twice)
**Task:** table of all open issues and PRs, closed-unmerged PRs, themes, maintainer refusals, shortlist of high-value issues without PRs. Output `research/issues-prs.md`. Second run: rebuild only from live api.github.com data (first run partly used 2026-09-27 cached pages because github.com HTML fetches were rate-limited).

**Final report, run 1 (verbatim, abridged headings):**
22 open issues (verified on live GitHub issues page incl. #823 of Dec 5) and 12 open PRs. Nothing new since v0.52.0 (2026-11-08) except dependency bumps.
- Apply cleanly to main: #622 (README), #638 (hex colour), #776 (Weblate), #822 (dependabot).
- Conflict with the Nov-8 refactor: #532 geocoding (owner's own, idle since March), #546 dark mode, #666 tag filter, #667 theme/OLED, #669 export to storage, #681 declutter, #718 widget, #739 gesture-bar.
- Pattern: maintainer often closes a contributor PR and lands his own version (#758→#763, #735→#764); contributor PRs sat 4–5 months.
- Refusals: editing imported passes out of scope (#411); Nextcloud/repeating backups out of scope, use Seedvault (#788); default wallet role impossible without NFC (#203); Google Wallet passes impossible (#119); semantics merged and reverted same day (#806).
- Shortlist: #823 crash (HVV Deutschland-Ticket, v0.52.0), #780 disable swipe-to-archive, #820 date formats, #732 suppress payment NFC while barcode shown (`enableReaderMode`, inferred), #746 barcode size, #405+#596 full export, #505 pass reminders, #748 calendar end time, #476 live barcode preview. Re-check #593, #719, #720 (likely fixed).
- PR patch/diff files download fine from patch-diff.githubusercontent.com with curl.

**Final report, run 2 (verbatim, condensed):**
Rebuilt from live api.github.com data, every item tagged [API]/[git]/[cache→API-checked]/[inferred]. Counts unchanged: 22 issues, 12 PRs; main = `f41887e`. The Sept-27 cached copies turned out complete (all those threads' last update predates Sept 27, except #720 whose new comment only recommends Binary Eye).
What changed:
- New: maintainer has an unpublished `backup` branch (`800af4b`, "Add initial backup impl", 2026-06-22), backup exporter/importer/format + round-trip tests, 88 commits behind main. Closed PR #670 was rejected because of it (own backup format, leave original pass files untouched); #669 probably blocked too. Fork should build full backup (#405, #596, #604) on this branch.
- New refusal about capacity (#513 hide/pin, April): "much less capacity to maintain complex additions, especially those that touch large parts of the app."
- Live reasons on closed PRs: #779 implemented by #757; #676 RTL handled by Android, rejected; #755 done by #756; #735 subsumed by #764; #758 finished as #763; #516 merged via #580; #553 misunderstood autoArchive.
- PR #739: maintainer says 3-button nav bar becomes unreadable; limit to gesture navigation.
- PR #681 depends on PR #30 in maintainer's compose-kit library.
- PR #718: cached review remarks not confirmable (live review-comment list empty) — removed as fact.
- Closed issues: #783 gate/boarding group not in BCBP, use pkpass; #680 closed as stale; #728 not a bug (duplicate scan → same pass; duplicate-scan warning added to shortlist); #710/#818 Fairphone 6 density bug fixed by rebooting twice; #767 storing original PDF out of scope; #411 new user request for editing/templates, no reply.
- #823 confirmed: crash on pass detail page on Samsung, overview works, maintainer asked for anonymized ticket by email.
- Closed-unmerged PRs table from live search (28 since March).
Still not read: full closed-PR list (2.16 MB) not paged; minor closed PR threads (#609, #610, #588…), #701; #604 checklist not visible via API; #780 updated 12-06 with no comments; mergeability from local diff application, not GitHub's field.

---

## 3. Feature landscape & spec gaps (general-purpose agent)
**Task:** FossWallet has/partial/missing vs full Apple PassKit spec (with file paths); competitor matrix (Google/Samsung/Apple Wallet, KDE Itinerary, PassWallet, Pass2U, WalletPasses, Catima, fWallet, PassAndroid); native/optimized Android checklist; unique ideas with API/legal limits. Output `research/features.md`.

**Final report (verbatim):**
Biggest gaps vs the Apple spec [V]:
- Nothing from iOS 18 onward: `semantics` (added then reverted upstream in c6ebd95, 2026-11-08), `preferredStyleSchemes` (no poster event tickets, no semantic boarding passes), `upcomingPassInformation`, `artwork`/`venueMap`, `footerBackgroundColor`/`useAutomaticColors`; also `nfc`, `sharingProhibited`/`sharing`, `groupingIdentifier`.
- iOS 27 additions missing: `posterGeneric`, `footerFields`, `featuredActions`. A pass with only `posterGeneric` shows no fields (`parsing/PassParser.kt`).
- Wrong pass identity: id = sha256(pass.json) not passTypeIdentifier+serialNumber → re-issued passes duplicate.
- Relevance data (relevantDates, locations, beacons) parsed but only used for sorting/calendar/maps; issue #505.
- Updates minimal: no If-Modified-Since, no log endpoint, one periodic WorkManager job per pass (`api/PassbookApi.kt`, `api/UpdateScheduler.kt`).
- Signatures/manifests not checked: TODO in `persistence/loader/PassLoader.kt`.
- No widgets (#434; Glance PR never merged), no Wear OS app (only Gadgetbridge via `contentprovider/CatimaContentProvider.kt`), no Live Updates.
- BCBP import shallow: first leg only, English labels, phone time zone not airport's.
Top 10 features: (1) fix identity, render posterGeneric/footerFields, honour groupingIdentifier/sharingProhibited; (2) time-based relevance notifications + "Now" section; (3) Glance widgets + QS tile opens most relevant pass; (4) offline airport DB (airportsdata, MIT) with multi-leg time-zone-correct BCBP; (5) semantics model driving calendar, auto-archive, boarding UI (check with upstream, they reverted); (6) single update worker, polls more near pass date, conditional requests; (7) Android 16+ Live Updates only at airport/boarding; (8) poster event tickets, upcoming events; (9) trip timeline with transfer times; (10) opt-in live flight status with user's own key (FlightAware AeroAPI Personal, AeroDataBox) — no free global gate/delay source.
Native/perf: no app-specific Baseline/Startup Profile [ADVISOR: method flawed, conclusion holds]; universal APK 14.35 MB (6.0 MB code, 6,223 classes, 392 app; 6.7 MB native libs for 4 ABIs) — split per ABI, drop x86, remove `-dontobfuscate`; AppCompat/MDC only for ScanActivity + window theme → splash screen API; Material3 1.5.0-rc01 (stable 1.5.0 Expressive 2026-12-02); no tablet/foldable layout; `SELECT * FROM pass` re-emits all passes, list items lack `contentType`; already has R8, edge-to-edge, predictive back, dynamic colour, 25 languages; Android 15 wallet role needs payment NFC service — wrong for pass app; reader mode for #732 inferred untested.
Limited ideas: push updates unrealistic (APNs); Google Wallet export only via user's own issuer account in demo mode ("[TEST ONLY]" banner, signing key needs a server); NFC VAS emulation lab-only, reverse-engineered (kormax/apple-vas), legally risky.
airport open data has gate/terminal/check-in aisle but official feed covers up to previous day.

---

## 4. Toolchain & dependencies (general-purpose agent, with real builds)
**Task:** newest stable/beta/alpha of Kotlin, Gradle, AGP, Compose, KSP etc.; official + unofficial compatibility; build FossWallet with current / newest stable / newest pre-release; migration worth; better/native dependency swaps; device-specific optimizations. Later added: JDK 25 and 27 tests, bytecode target. Output `research/toolchain.md`; experiments in `toolchain/`.

**Final report (verbatim):**
| Component | Now | Newest stable | Newest pre-release |
|---|---|---|---|
| Gradle | 9.9.1 | 9.9.3 | 10.0.0 nightly (2026-12-06) |
| AGP | 9.5.1 | 9.5.3 | 9.6.0-alpha08 |
| Kotlin | 2.4.21 | 2.5.0 (2026-12-02) | 2.5.20-dev-7447 |
| KSP | 2.3.14 | 2.3.15 | — |
| Compose BOM | 2026.09.00 | 2026.12.00 (Compose 1.13.1) | alpha BOM: Compose 1.14.0-alpha02 |
| material3 | 1.5.0-rc01 | 1.5.0 | 1.6.0-alpha02 |
| zxing-cpp | 3.1.1 | 3.2.1 | — |
Also behind: Hilt 2.60.1→2.61, CameraX 1.6.1→1.7.0, Coil 3.6.3→3.7.0, Ktor 3.6.1→3.6.2, Nav3 1.2.1→1.2.2. Room3 3.0.3 newest.
Broke/fixed: (1) Compose 1.13 requires API 37.1 → `compileSdkMinor = 2` under `compileSdk = 37` (Nix shell pins API "37", update it). (2) Hilt 2.61 can't read Kotlin 2.5 metadata ("Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0") → `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")`, or stay on Kotlin 2.4.21. (3) Pre-release stack built first try with those two fixes + JetBrains dev repo. (4) Only new deprecation warnings (text fields, `Locale.current`, `enableEdgeToEdge`, a WorkManager policy).
Speed: Kotlin compile ~62–65 s on all three setups; JDK 21/25/27 all 98–108 s — no gain.
JDK vs bytecode: Gradle runs on 21, 25, 27 with stable and alpha AGP, no warnings; use 21 or 25; move CI off 17 (Gradle 10 likely requires 21). Kotlin 2.5.0 emits Java 27 bytecode, D8/R8 accept it, but targets 17/25/27 gave identical APK sizes (20 bytes diff) → keep 17.
Recommendation: ship stable column; pre-release only as non-blocking CI job; nightlies/dev repo bad for F-Droid reproducible builds [I]; current Android Studio supports AGP ≤9.5; Renovate with groups, review Kotlin/AGP/Compose minors by hand.
Top 5 swaps: (1) zxing-cpp 3.2.1: release APK 14.6→11.5 MB (−21.5%) [V], 16 KB-aligned [V]; (2) per-ABI splits (zxing-cpp ~98% of native code) ≈ −2.7 MB more [I]; (3) Ktor+OkHttp → plain OkHttp (−210 KB) or HttpURLConnection (−340 KB); Cronet/HttpEngine brings nothing [I]; (4) drop MDC, AppCompat, androidx.preference (~250–300 KB) [I]; replace material-icons-extended (stopped at 1.7.8; debug APK 101 MB) [I]; (5) app-specific Baseline Profile; removing `-dontobfuscate` −6.3% [V size], untested on device.
Native alternatives that wouldn't help: native barcode writer, PDF library, zip/JSON parser, bundled SQLite, per-chip builds.
Sandbox caveats: Maven Central 429 → Google mirror used; Coil 3.7.0 not on mirror yet (3.6.3 used); release builds debug-signed.

---

## 5. Android & OEM platform features (general-purpose agent)
**Task:** Android 12→17(+18 preview) features useful for a wallet, Wear OS, OEM skins (One UI Now Bar / Live Notifications, Samsung Wallet partner, Edge panels, HyperOS Super Island, OPPO Fluid Cloud, Honor/Huawei, Pixel); public vs allowlisted; breaking changes; what FossWallet already uses. Output `research/platform.md`.

**Final report (verbatim):**
Upstream already: targets SDK 37; edge-to-edge, predictive back, per-app language, themed icon, dynamic color, Quick Settings tile, pinned shortcuts, lock-screen pass view, max brightness, WorkManager updates, explicit URI grants. No date-based notifications, Live Updates, widgets, Wear OS, Quick Access Wallet.
Top 10: (1) reminders on relevant date (WorkManager, no exact alarms) — high/S–M, public [V]; (2) Live Updates (Android 16 QPR1+, `setRequestPromotedOngoing`, `POST_PROMOTED_NOTIFICATIONS`, status-bar chip via `setShortCriticalText("G23")` or `setWhen` countdown), public, no approval; Google guidance: boarding pass only once boarding started / at gate; also reaches Samsung Now Bar on One UI 8+ [S], OnePlus Live Alerts (per-app toggle) [S], Wear OS 7 mirroring where OEM allows [V] — M; (3) MetricStyle (Android 17, NotificationCompat in androidx.core 1.19) Gate/Seat/Boards-at + semantic colors (orange gate change) — S on top of #2 [V]; (4) Glance widget + generated previews (15+) — M [V]; (5) lock-screen widget hub (16 QPR2), barcodes opt-in [V]; (6) `requestAddTileService` (13) — S [V]; (7) dynamic shortcuts + calendar intent — S [V]; (8) Wear OS Tile/Widget (glance-wear, Wear OS 7; Galaxy Watch 8 → One UI 9 Watch [S]) — L; Data Layer needs Play services → separate flavor [V]; (9) Quick Access Wallet + Android 15 Wallet role — implementing service qualifies [V], but role holder gets tap-to-pay; Pixel/AOSP only, probably nothing on One UI [I]; (10) ProgressStyle timeline — S [V].
Gated/closed: Samsung One UI 7 private Now Bar extras [S, low]; since One UI 8 standard Live Updates — test on a One UI 9 phone; Xiaomi Focus/Super Island apply by email, reapply yearly [V]; OPPO Fluid Cloud, vivo Atomic Island, Huawei Live View per-scenario approval [S]; Add to Samsung Wallet business accounts only, own cards [V]; Samsung Edge panel SDK shut down 2023-12-05 [V]; no public API for Good Lock, Galaxy AI, Pixel At a Glance [I]; AppFunctions experimental, Gemini needs early access [V]; Digital Credentials Holder API only mdoc/SD-JWT VC [V]; NFC/HCE store readers use closed Apple/Google protocols [I].
Breaking: at targetSdk 37 — widget bitmap limit 6×w×h bytes (ALPHA_8/RGB_565 or content URI) [V]; new `ACCESS_LOCAL_NETWORK` runtime permission [V]; Certificate Transparency and ECH on by default [V]. Android 18 (Beta 1 Dec 3–4 2026, platform stability ~Feb 2027): no implicit URI grant on share (upstream already sets flag); stricter ART: sealed classes verified, locking on value-based classes blocked [V]. Don't rely on SCHEDULE_EXACT_ALARM; confirm zxing-cpp and CameraX 16 KB compliance [requirement V; advisor later confirmed alignment].

---

## 6. Advisor (Plan agent, independent)
Full text: `../research/advisor.md`. It was read-only, so the main session saved its text.
