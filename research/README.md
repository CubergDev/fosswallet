# Research for the CubergDev FossWallet fork

Fork of [SeineEloquenz/fosswallet](https://github.com/SeineEloquenz/fosswallet). Model: **downstream**, tracking
upstream (merge upstream release tags, fork code in its own modules, bug fixes sent upstream first).

## Start here
- [ROADMAP.md](ROADMAP.md): phases, what is done, what to take from forks, what goes upstream first.
- [ARCHITECTURE.md](ARCHITECTURE.md): fork modules, the separate `fork.db`, pass identity, hook points.

## live-2026-12-09/
Live recheck on 2026-12-09 with the GitHub API and the Maven repositories (read-only; nothing built or run).
- `forks-issues-prs.md` + `raw/`: forks and all their branches, upstream branches, PRs and issues; delta to the
  cloud research (four of its claims corrected), take list with hashes and authors, upstream-first list.
- `toolchain.md`: every catalog entry (stable and pre-release), compatibility matrix with sources, library
  replacements, risks for the first build. `catalog-stable.diff` is applied (`b22c399`);
  `catalog-prerelease.diff` is for reference only.

## cloud-2026-12-09/

Research done on 2026-12-08/09 in a Claude cloud session against upstream `f41887e` (v0.52.0), by five research
agents and one independent reviewer. Facts in it are as of that date: recheck against live upstream before acting.

| File | Contents |
|---|---|
| `advisor.md` | Independent review of the reports: errors found, strategy, phased roadmap, architecture, open decisions. **Start here.** |
| `forks.md`, `forks-analysis.json` | 44 forks: commits ahead of upstream, hashes, what they fix, conflicts |
| `issues-prs.md` | 22 open issues and 12 PRs (live GitHub API), maintainer rejections, shortlist |
| `features.md` | Gaps against the Apple PassKit spec (with file paths), competitors, ideas |
| `platform.md` | Android 12–18, Wear OS, One UI and other OEM skins: what to use, what breaks |
| `toolchain.md` | Kotlin/Gradle/AGP/Compose versions, real builds, JDK 21/25/27 matrix, dependency replacements |
| `agent-reports.md` | Each agent's task and final report, verbatim |
| `toolchain/patches/` | `fw.diff` current versions, `fw2.diff` newest stable, `fw3.diff` pre-release. fw2 sets release signing to debug: that line is a sandbox workaround, do not apply it |
| `toolchain/logs/`, `scripts/`, `meta/` | Build logs, benchmarks, scripts from the sandbox (paths like `/tmp/toolchain` are the sandbox's) |
| `fork-work/` | Upstream main log, refs of all PRs, remotes of the forks |

Known corrections (from `advisor.md`): upstream already uses zxing 3.5.4; `posterGeneric` loses only fields;
BCBP passes share `serialNumber` ("E"); the search `flatMapMerge` leak stops collecting after 16 queries;
#669 clean-apply status is contradictory between reports (resolved in `live-2026-12-09`: its first commit is
already upstream as #668, the feature commit `8c007ce7` applies cleanly).

## Decisions so far
- 2026-12-09: fork created (CubergDev/fosswallet), downstream model.
- 2026-12-09: name **Keeppu**, `applicationId dev.cuberg.keeppu`; GitHub Releases + Obtainium → IzzyOnDroid →
  F-Droid; FOSS by default plus a `gms` flavor; no time-box; fork modules created when needed; pass identity fixed
  upstream first. Details: ARCHITECTURE.md, "Decisions".
