# Roadmap

Status: 2026-12-09. No time-box: scope is reviewed at each upstream release merge. Base: upstream `f41887e`
(main, 11 commits past v0.52.0). Sources: `cloud-2026-12-09/advisor.md` (phases), `live-2026-12-09/forks-issues-prs.md` (what to take, what to send upstream),
`live-2026-12-09/toolchain.md` (versions, replacements), [ARCHITECTURE.md](ARCHITECTURE.md).
Sizes: XS < 1 h, S < 1 day, M < 1 week, L > 1 week. **UP** = send upstream first, the fork carries it until merged.

## Phase 0: ground (no user-visible change)
| # | Item | Size | State |
|---|---|---|---|
| 0.1 | Repo hygiene: hooks, guard, AGENTS.md, SECURITY.md, fork README | S | done (`b18d059`) |
| 0.2 | Toolchain on newest stable (`b22c399`) | S | committed, **not built** |
| 0.3 | First build + unit tests on the new toolchain; go through the risk list in `live-2026-12-09/toolchain.md` (incl. `shell.nix` still pinning platform 37, not 37.2) | S | waits for "build" |
| 0.4 | Rename to **Keeppu**: `applicationId dev.cuberg.keeppu`, app name override, own versioning, release key | S | decided, after 0.3 |
| 0.5 | Synthetic pkpass/BCBP fixture corpus + JVM tests for the parser | M | |
| 0.6 | GitHub settings: Actions off, ruleset on `main`, private vulnerability reporting, topics | XS | done |
| 0.7 | `foss` / `gms` flavors (empty `gms` until a GMS feature exists) + a dependency check for `foss` | S | after 0.4 |

## Phase 1: fixes and quick wins
Upstream-first fixes, in order (none has an upstream issue or PR yet unless numbered):
1. **UP** Search leak: `flatMapMerge` → `flatMapLatest` in `WalletViewModel.kt:60` (credit adzwoolly `03d0e419`). XS
2. **UP** BCBP `serialNumber = ticketIndicator` ("E") in `ScanViewModel.kt:118`: all BCBP passes share a serial. XS
3. **UP** #823 D-Ticket crash: reproduce on v0.52.0 and `main` with a synthetic pass. S–M
4. **UP** Re-import keeps the pass id when the natural key matches (ARCHITECTURE §3). S
5. **UP** Backup rules: keep `authenticationToken` out of cloud backup (upstream relies on `allowBackup` for
   Seedvault, #788: exclude only the secrets, not the database). S
6. **UP, only with a real pass** posterGeneric / unknown-style field fallback in `PassParser.kt`. XS

Cherry-picks from forks and PRs (original author kept; order from `forks-issues-prs.md`):
1. `8c007ce7` save export to device (7s26simon, #669): clean.
2. #638 Hex colour entry (JSchmerling): clean.
3. `43065620` PassContentSerializer (kl3pt0gr4ph): applies, needs a follow-up for `PassContent.Numeric`.
4. Nav-bar fix (`de17d7b7` / #739), limited to gesture navigation.
5. #667 OLED theme + selector, #666 persistent tag filter (7s26simon): conflicts, port by hand.

Library cleanup (from `toolchain.md`, each its own commit, after Phase 0.3):
accompanist-permissions → Activity Result API (XS), preference-ktx (XS), AppCompat + MDC theme → pure Compose (S),
material-icons-extended → vendored icons (M), unused espresso entry (XS).

## Phase 2: the fork's own features (needs `fork.db`, ARCHITECTURE §1–4)
- Signature and manifest verification; silent replace only for the same signer. M
- Pass semantics model (pkpass semantics + BCBP), stored in `fork.db`. M
- Relevance: next-trigger scheduling, notification channels, a "Now" section. M
- One update coordinator with conditional GET instead of per-pass jobs. S–M
- Auto-group by `groupingIdentifier`; BCBP multi-leg split + airport time zones (offline data, MIT). M
- Backup/restore of the wallet, starting from upstream's `backup` branch (`800af4bd`) as reference. M–L
- Trip timeline. L

## Phase 3: platform
Live Updates (test on One UI), Glance widgets, quick-settings tile prompt and dynamic shortcuts, adaptive two-pane
layout, baseline profile, R8 obfuscation with published mapping.

## Not doing (for now)
Merging adzwoolly's fork whole; #670; anything GMS-based in the `foss` build (geofencing and Wear OS go only into
the `gms` flavor, and only when there is a device to test on); Wallet role / Quick Access Wallet; NFC VAS; Samsung/Xiaomi wallet APIs; paid flight APIs; releases from pre-release toolchains; OCR.
