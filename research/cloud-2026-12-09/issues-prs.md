# FossWallet (SeineEloquenz/fosswallet): open issues and pull requests

Refreshed 2026-12-08 from live data. Upstream `main` is at `f41887e` (2026-12-02); the live branches API confirms this is also the remote head. The latest release is **v0.52.0 (2026-11-08)**, and since then `main` has only received dependency bumps.

## Source tags (every item below carries one)

- **[API]**: live `api.github.com` JSON, fetched via WebFetch on 2026-12-08. Endpoints used:
  - `/issues?state=open` (2 parts)
  - `/issues/comments?since=2026-09-27` (36 comments)
  - `/issues/N/comments` for #739, #553, #535, #710, #690, #670, #513, #516
  - `/pulls/718/comments` (review comments; returned empty)
  - search for `is:pr is:closed is:unmerged closed:>2026-03-01` (28 hits)
  - `/branches`
  - `/compare/main...backup`
- **[git]**: the local upstream clone and its `refs/pull/*`, plus `.patch`/`.diff` files from `patch-diff.githubusercontent.com` (fetched live today). Conflict checks ran `git apply --3way` against `f41887e` in a scratch clone at `/tmp/fw`.
- **[cache→API-checked]**: issue and PR page text that came from GitHub HTML copies cached on 2026-09-27. For each such thread, the live API `updated_at` is **before** 2026-09-27, or every later comment appears in the live comments feed. So the cached text is complete, but it was not re-read from the API itself.
- **[inferred]**: my reading of code or history, not a statement found in the data.

"Age" is measured to 2026-12-08.

---

## 1. Open issues: 22 [API]

The live `/issues?state=open` returned 34 items: 22 issues and 12 PRs.

| # | Title | Type | Labels | Opened (age) | Cmts | Last update | PR addressing it | Notes / what it would take | Source |
|---|---|---|---|---|---|---|---|---|---|
| 823 | Latest version crashes when importing Deutschland-Ticket from HVV | **Bug: crash/regression** | none | 2026-12-05 (3 d) | 5 | 12-05 | none | **The pass detail page crashes on Samsung; the overview list and other passes work.** Blanking serialNumber, webServiceURL, authToken and the barcodes still crashes it. The maintainer asked for the ticket by email, anonymized if possible. The likely cause is the 2026-11-08 refactor (#797 pass data model, #798–#802 field/view changes) [inferred]. To fix it: get a D-Ticket pkpass, reproduce, and add a view/parser test. | API |
| 820 | Let the user chose the date format | Feature (with a bug underneath) | none | 2026-11-26 (12 d) | 1 | 11-26 | none | DD.MM.YYYY and MM/DD/YYYY appear together, sometimes within one event (the reporter's follow-up screenshot). Probable cause: some fields are formatted with `ofLocalizedDateTime` while others show the pass's raw strings, and the create form uses a fixed `yyyy-MM-dd` [inferred]. Fix with one central formatter plus a setting. Small to medium. | API + git |
| 780 | Swipe Gesture | Feature (UX) | none | 2026-10-20 (49 d) | 0 | **12-06** (no comment; probably a label/project change) | none | Swiping to archive is too sensitive and triggers while scrolling; the reporter wants a way to turn it off. `WalletView` already passes `allowLeftSwipe/allowRightSwipe` to `SwipeToDismiss`, so this is one setting. **Trivial.** | API + git |
| 748 | Eurostar – add to calendar issue | Bug | none | 2026-09-22 (77 d) | 5 | 09-22 | none. #805 built calendar entries from semantic tags but was **reverted by #806** | The calendar end falls back to `expirationDate` when `relevantDate` has no range. The maintainer asked for heuristic suggestions. Small. | API + cache→API-checked + git |
| 746 | request: Add configuration to specify size of barcode | Feature | none | 2026-09-19 (80 d) | 0 | 09-19 | none | The inline barcode is too small for UK station barriers. Add a size slider. Small. | API |
| 739 | *(this is PR #739; see §2)* | | | | | | | | |
| 733 | Improved dark mode compatibility for passes | Feature | none | 2026-09-03 (96 d) | 1 | 09-08 | **#546** (open, conflicts) | Extends #546 so that black-on-white passes count as colourless. | API + cache→API-checked |
| 732 | Surpressing NFC when barcode on screen | Feature | enhancement | 2026-09-03 (96 d) | 1 | 09-03 | none | Dutch gates use one combined barcode/NFC reader. The maintainer said he would look into it. Calling `NfcAdapter.enableReaderMode()` while a barcode is shown turns off card emulation [inferred approach]. Small. | API + cache→API-checked |
| 720 | Fosswallet failed to scan barcode | Bug | none | 2026-08-14 (116 d) | 2 | 10-27 | indirectly #621, #757, #775 (all merged) | A CODE_128 code is misread as UPC_A. The newest comment (2026-10-27) just recommends using the Binary Eye app. Probably improved in v0.52.0; needs a retest. | API |
| 719 | Cannot swipe between multiple barcodes in fullscreen mode | Feature | enhancement | 2026-08-14 (116 d) | 0 | 08-14 | **#763 merged 2026-10-04** (the maintainer's redo of #758) | Probably fixed but not closed. Check whether the requested page dots exist. | API + git |
| 665 | Persistant drop down | UX bug | enhancement | 2026-07-05 (156 d) | 0 | 07-05 | **#666** (open, conflicts) | The tag filter and panel state reset after opening a pass. | API |
| 619 | Feature Request: OLED theme for dark mode | Feature | none | 2026-05-23 (199 d) | 0 | 05-23 | **#667** (open, conflicts) | | API |
| 608 | Feature request: Writing colour code | Feature | enhancement | 2026-05-17 (205 d) | 0 | 05-22 | **#638** (open, applies cleanly) | #638 covers the TagCreator only; card colour in the create form is not covered [inferred]. | API + git |
| 604 | Export tracking issue | Tracking | none | 2026-05-17 (205 d) | 0 | 05-17 | partly #669 (open). **The maintainer's unpublished `backup` branch** (see §3) | Body: "tracks remaining to-do items to get export working in all cases". No checklist is visible through the API (it probably uses sub-issues). | API |
| 599 | Idea for decluttering the wallet screen | Feature (UX) | none | 2026-05-12 (210 d) | 7 | 07-13 | #628 merged 2026-07-12. **#681** open, conflicts, and **depends on compose-kit PR #30** | The maintainer said: "I think the idea is good, feel free to open a PR!" | API + cache→API-checked |
| 596 | Export attachments | Feature | none | 2026-05-05 (217 d) | 0 | 05-05 | none (the `backup` branch may cover it) | `PassBundler` only zips the original `.pkpass` files, so attachments and tags are dropped. | API + git |
| 593 | Adding a boarding pass archives by default | Bug | none | 2026-05-02 (220 d) | 4 | 06-23 | #553 closed. The maintainer said: "This is not how the autoArchive property works." | `AutoArchiver` on `main` now archives only passes that expired *while held* (`addedAt < expiration`). **Likely fixed in v0.52.0, but not confirmed or closed** [inferred]. | API + git |
| 528 | Search for locations | Feature | enhancement | 2026-03-05 (278 d) | 1 | 03-05 | **#532** (the maintainer's own, open, conflicts; branch `528-search-for-locations`) | The maintainer said: "Searching for locations is not implemented as of now." | API + cache→API-checked |
| 505 | Feature Request: Notifications for passes | Feature | none | 2026-02-19 (292 d) | 0 | 02-19 | none | Reminders before a pass is used, with a lead time per pass or type. Only a "pass updates" channel exists. Medium. | API + git |
| 476 | Preview bar code | Feature | enhancement | 2026-01-21 (321 d) | 0 | 01-24 | partly #775 (file preview before scanning) | Add a live barcode preview to the create form. Small. | API |
| 434 | Feature Request – Widget | Feature | enhancement | 2025-12-26 (347 d) | 9 | 09-01 | **#718** (open, conflicts); #712 closed | The maintainer favours Glance (Android's Compose-style widget library) with two widgets (short and full PassCard) and no seat-number logic. | API + cache→API-checked |
| 405 | Implement export for created passes | Feature | enhancement | 2025-12-18 (355 d) | 0 | 12-18-2025 | none (#669 only *reports* skipped passes; the `backup` branch may cover it) | Created passes have no original pkpass, so they cannot be exported. | API |
| 241 | [Feature request] Better pass organisation | Feature | none | 2025-08-24 (471 d) | 0 | 08-24-2025 | partial | Asks for an "expired" section, separating dated from undated passes, and offering to group passes from the same date or issuer. | API |

Counts [API]: 22 issues, 7 labelled `enhancement`, none labelled `bug`. My classification: about 6 bugs, 15 features and 1 tracking issue.

---

## 2. Pull requests

### 2a. Open PRs: 12 [API list; conflict checks from git]

| # | Title | Author | Created → updated [API] | Cmts [API] | Applies to `f41887e`? [git] | Status / why stalled |
|---|---|---|---|---|---|---|
| 532 | Add initial geocoding implementation | SeineEloquenz | 2026-03-09 → 03-09 | 0 | **Conflicts** (AppModule, Pass, PassRepository) | The owner's own parked work; empty body. [API] |
| 546 | Make passes without background color reactive to the dark mode | JSchmerling | 2026-03-26 → 09-08 | 6 | **Conflicts** (PassViewComponents) | The maintainer asked what problem it solves, since uncoloured passes already switch theme. The author answered that behaviour differs by device. Unresolved. [cache→API-checked] |
| 622 | Readme: Fix typos and adjust the logo | JSchmerling | 2026-05-24 → 07-02 | 0 | Clean | No discussion; docs only. [API] |
| 638 | Manually entering the hex code in TagCreator (solves #608) | JSchmerling | 2026-06-04 → 07-16 | 3 | Clean | No code review. The only maintainer comment notes that compose-kit was bumped. [cache→API-checked] |
| 666 | Persist tag filter and filter panel visibility | 7s26simon | 2026-07-05 → 07-05 | 0 | **Conflicts** (FilterBlock, WalletView, WalletViewModel) | Never commented on or reviewed. [API] |
| 667 | Add theme selector and pure black (OLED) dark theme (fixes #619) | 7s26simon | 2026-07-05 → 07-05 | 0 | **Conflicts** (MainActivity, SettingsStore, SettingsView, strings) | Never commented on. [API] |
| 669 | Add option to save pass export to device storage | 7s26simon | 2026-07-05 → 07-05 | 0 | **Conflicts** (Loader, PassSharing, SettingsView, strings) | Never commented on. This PR's sibling #670 (tags in bundles) was closed the same day because the maintainer is building **his own backup format on the `backup` branch** (see §3), so #669 is probably also blocked by that [inferred]. It also bundles an unrelated `gradle-daemon-jvm.properties`. [API + git] |
| 681 | Declutter the main screen (fixed) | JSchmerling | 2026-07-19 → 10-04 | 0 | **Conflicts** (WalletScaffold, ArchiveScreen, WalletScreen) | Body: "Needs SeineEloquenz/compose-kit#30" (the actual fix lives there). [API] |
| 718 | Add Widget (ref #434) | JSchmerling | 2026-08-13 → 09-01 | 1 | **Conflicts** (MainActivity, PassStore; the ShortcutService hunk fails) | The live review-comment endpoint is **empty**, so I could not confirm the earlier cached text ("inject LauncherButton via the ViewModel", "update widgets on pass deletion"). It may have been a review summary or been deleted. No commits since 09-01. [API + git] |
| 739 | Gesture Bar background fixed (ref #535) | Vader77Darth | 2026-09-12 → 09-13 | 1 | **Conflicts** (MainActivity) | Maintainer (2026-09-13): it looks fine with gesture navigation, but the 3-button navigation bar becomes "non-legible". Apply it only for gesture navigation and keep the backdrop for buttons. Not updated since. [API] |
| 776 | Translations update from Hosted Weblate | weblate | 2026-10-10 → 12-02 | 0 | Clean | Rolling translation PR. [API] |
| 822 | Bump the kotlin group across 1 directory with 15 updates | dependabot | 2026-12-02 | 0 | Clean | Replaces #819. [API] |

### 2b. Closed-unmerged PRs since 2026-03-01 (the live search reports 28)

| # | Title | Author | Closed | Reason | Source |
|---|---|---|---|---|---|
| 819 | Bump kotlin group (10 updates) | dependabot | 12-02 | Superseded by #822 | API |
| 779 | Support DataMatrix barcodes in imported passes | neuos | 11-07 | "This has been already implemented by #757" | API |
| 676 | Add RTL-language-aware string concatenation | JSchmerling | 11-07 | "This is not the correct approach to dealing with RTL". Android handles text direction; send a screenshot if ordering actually breaks. | API |
| 758 | Allow swiping between fullscreen barcodes | nielstron | 10-04 | Fixed up and merged as **#763** ("minor issues and merge conflicts resolved on #763") | API |
| 755 | Encode scanned barcode fields when navigating to the editor | nielstron | 10-04 | "Should be done by merging #756" | API |
| 735 | BUGFIX: Error message if no matching app was found | JSchmerling | 10-04 | "Subsumed by #764". The earlier dispute was about hoisting `SnackbarHostState` to MainActivity. | API + cache→API-checked |
| 712 | Glance | JSchmerling | 08-09 | Replaced by #718 | API |
| 671 | Declutter the main screen (alternative) | JSchmerling | 07-12 | The other variant, #628, was merged | API (reason [inferred]) |
| 670 | Export and restore pass tags in pass bundles | 7s26simon | 07-05 | **A full backup feature is in progress on the `backup` branch and will make this obsolete. The maintainer will use his own backup format and keep pkpass files unmodified.** | API |
| 640 | Add thumbContent to SettingsSwitch | JSchmerling | 06-10 | Not read | API (listing only) |
| 635, 636 | Dye the tags of the tag row | JSchmerling | 06-02, 06-10 | Not read | API (listing only) |
| 629, 630 | Improve the pager indicator / swipe-to-dismiss behaviour | scauloste | 06-10 | Not read | API (listing only) |
| 610 | Fix back navigation for pass additions | nielstron | 05-21 | Not read (2 comments). Later superseded by typed routes and Nav 3 [inferred] | API (listing only) |
| 609 | Improve image barcode scanning | nielstron | 05-24 | Not read (11 comments). #621 "harder trying" landed instead [inferred] | API (listing only) |
| 588 | Fix newest/oldest sort options being opposite | iByteABit256 | 05-05 | Not read (5 comments) | API (listing only) |
| 585 | Backhandler focus | JSchmerling | 04-21 | Not read | API (listing only) |
| 576 | Improve localization parsing and matching | stevenlele | 05-22 | No comments. Localization was later reworked in #792/#796 | API |
| 560 | Localize barcode altText (closes #559) | daniele-athome | 08-07 | Superseded by #707 [inferred] | API + git |
| 553 | Import into the archive (Toast) | JSchmerling | 04-09 | "This is not how the autoArchive property works." Every imported pass has autoArchive=true; the flag only means "may be auto-archived". | API |
| 533 | Upgrade JVM version | JSchmerling | 03-13 | Not read | API (listing only) |
| 524 | Allow more file formats in the ImagePicker | JSchmerling | 05-17 | No comments. SVG support landed later in #761 | API + git |
| 516 | Auto-detect BCBP codes from boarding passes (BCBP = the IATA boarding-pass barcode format) | nielstron | 04-17 | Not rejected: "superseded and finally merged by #580" | API |
| 513 | Hide feature + Pin feature | JSchmerling | 04-11 | **Capacity refusal:** "I now have much less capacity to maintain complex additions, especially those that touch large parts of the app." | API |
| 415 | Prevent text scaling on pass card | SeineEloquenz | 04-10 | Not read | API (listing only) |
| 406 | Disable text selection on ShortPassCard | JSchmerling | 03-23 | Not read | API (listing only) |
| (2 more) | | | | The search reported 28 hits but the summarizer listed 26 numbers, so 2 are unidentified | API |

**Pattern** [API]: the maintainer usually lands contributors' work through his own PR or a rebase (#758→#763, #735→#764, #755→#756, #516→#580, #757 rebased by him). Larger UI or feature PRs get closed or sit untouched (#513, and #666/#667/#669 with 0 comments for 5 months).

---

## 3. Themes and maintainer direction

### Most-requested features
1. **Backup / export / sync**: #604, #405, #596; PRs #669 and #670; #788 (Nextcloud, refused).
   - **New [API]:** the maintainer has an unpublished branch `backup` with one commit, "Add initial backup impl" (`800af4b`, 2026-06-22). It touches 23 files and adds `persistence/backup/{BackupExporter, BackupImporter, BackupFormat, BackupSerializers}` plus round-trip tests. It is **88 commits behind `main`** and has had no PR for 5+ months.
   - A fork could finish this, but must expect upstream to define its own format.
2. **Theming**: #619 (+#667), #733 (+#546), #739/#535 (gesture bar).
3. **Main-screen UX**: #599 (+#681, which needs compose-kit#30), #665 (+#666), #241, #780, #608 (+#638).
4. **Widget**: #434 (+#718).
5. **Barcode usability at gates**: #746 size, #732 NFC, #719 (done), #720.
6. **Reminders**: #505.
7. **Location search**: #528 (+#532).
8. **Date and calendar correctness**: #820, #748.

### Most painful bugs
- **#823**: v0.52.0 crashes on the HVV D-Ticket detail page. Fresh regression, highest priority. [API]
- **#593**: boarding passes vanish into the archive. Likely fixed, unconfirmed. [API + git]
- **#720**: scanning failures. Possibly improved. [API]
- **#748, #820**: wrong calendar end times and mixed date formats. [API]
- Closed but informative:
  - **#728**: this was *not* a bug. Scanning the same code twice produces the same pass ID (`sha256(barcodes)`). The reporter could not reproduce it otherwise. A contributor (nielstron) suggested a duplicate warning or a redirect to the existing pass. [API + git]
  - **#710 / #818**: Fairphone 6 cards render "tablet-sized" because of an OS density bug. Rebooting twice fixes it. [API]

### Maintainer refusals and direction [API unless noted]
- **Limited capacity (2026-04-11, #513):** "much less capacity to maintain complex additions, especially those that touch large parts of the app." Expect large feature PRs to be declined.
- **Nextcloud and recurring backups are out of scope (#788):** "Adding a nextcloud integration or repeating backup tasks is out of scope of the project". He suggests Seedvault.
- **Own backup format, pkpass files stay pristine (#670).**
- **Editing imported passes is out of scope (#411)** [cache]. The reason: updates would have to reconcile with edits, and the pkpass standard has no "pass name" field. A new comment on 2026-09-28 (LeLawnGames) asks for editing or pass templates; there has been no maintainer reply. [API]
- **Gate and boarding group are not in BCBP; seat is read from the barcode. Use the airline's pkpass instead (#783).**
- **RTL is handled by Android, not by manual string ordering (#676).**
- **Storing the imported PDF itself in the app is out of scope for now (#767, item 1).** Picking one of several barcodes found in a PDF is implemented via #775 (#766).
- **#680 GDPR requests:** closed as *stale*, not as a refusal. Reopen if an API or pkpass field turns up.
- **Default-wallet role is impossible without NFC (#203); Google Wallet is impossible (#119)** [cache].
- **#535 gesture-bar background:** closed 2026-07-25 because "the fix works on modern Android". The reporter disputes this for floating windows. PR #739 is awaiting a gesture-only variant.
- **Semantic tags removed:** #804/#805 were reverted by #806 on release day. [git]
- **CONTRIBUTING.md:** discuss in an issue first, split unrelated changes, change only what is needed. [git]

---

## 4. Fork shortlist: issues with no PR, high value and feasible

| Prio | Issue | Why | Effort |
|---|---|---|---|
| 1 | **#823** detail-page crash (HVV D-Ticket) | Regression in the current release, on a very common German pass | S–M (needs a sample pass) |
| 2 | **#780** setting to disable swipe actions | The flags already exist | XS |
| 3 | **#820** one date formatter plus a format setting | Visible on every pass | S–M |
| 4 | **#732** suppress NFC card emulation while a barcode is shown | Real gate problem; the maintainer is open to it | S |
| 5 | **#746** barcode size slider | Gate scanning reliability | S |
| 6 | **#405 + #596 (+#604)** full backup: created passes, attachments, tags | Biggest functional gap. Start from upstream's `backup` branch (`800af4b`) to stay close to its eventual format | M |
| 7 | **#505** pass reminders | Common wallet feature | M |
| 8 | **#748** calendar end-time heuristic | Correctness | S |
| 9 | **#476** live barcode preview in the create form | Small UX win | S |
| 10 | Duplicate-scan warning (#728 follow-up) | Avoids confusing "pass replaced" reports | XS |

**Cheap wins from existing PRs** (rebase onto `f41887e`):
- #638 (applies cleanly).
- #666 and #667 (no upstream feedback at all).
- #739, made gesture-navigation-only as the maintainer asked.
- #681, which needs compose-kit#30.
- #718 (widget).
- #669, which may clash with the upstream `backup` design.

Also verify and close #593, #719 and #720 against v0.52.0.

**Fork-only opportunities that upstream refused**, at the cost of diverging from upstream:
- pass rename or overlay edits and templates (#411)
- automatic or WebDAV/Nextcloud backup (#788)
- the hide/pin feature (#513)
- storing the original PDF (#767)
- a logo/favicon picker for loyalty cards (#701)

---

## Could not read / caveats
- **The full closed-PR list** (`/pulls?state=closed`, 2.16 MB) was not paged through. I used the search API instead, which reported 28 closed-unmerged PRs; 2 of them were not identified.
- **Not read:** comment threads of #640, #635/636, #629/630, #610, #609, #588, #585, #533, #415, #406 (titles only) and #701 (the cached copy was used).
- **#604:** has no checklist visible through the API.
- **#718:** the cached review remarks could not be confirmed. The live review-comment endpoint returned `[]`; the remarks may have been a review summary or deleted.
- **#780:** `updated_at` is 2026-12-06 with 0 comments; the cause of the update is unknown.
- **Not taken from GitHub:** mergeability comes from local `git apply` against the live `main` SHA, not from GitHub's `mergeable` field.
- **Superseded sources:** issues.ecosyste.ms data (synced 2026-11-11, with gaps and stale "open" flags) and the old `/pulls` HTML copy from 2026-10-03 are no longer used for any state shown above.
