# Keeppu (FossWallet fork): notes for AI agents and contributors

A downstream fork of [SeineEloquenz/fosswallet](https://github.com/SeineEloquenz/fosswallet), a GPL-3.0 Android
wallet for Apple Wallet passes (`.pkpass`) and boarding passes, written in Kotlin with Jetpack Compose.
Upstream code is in `app/` under the package `nz.eloque.foss_wallet`. The fork will be called **Keeppu**
(`applicationId dev.cuberg.keeppu`); the rename is a planned step (research/ROADMAP.md 0.4). Upstream's `namespace`
and packages are never renamed: that would conflict with every upstream merge.

## How the fork tracks upstream
- `upstream` is fetch-only (push URL `DISABLED`). Upstream release tags are **merged** into the fork, never
  rebased: the history is public.
- Fork code goes into its own modules and packages and touches upstream files only through small hooks.
  Fork-only data lives in its own Room database, never in upstream's `WalletDb` (its version numbers would collide
  with upstream's next migration). Design: `research/ARCHITECTURE.md`.
- Bug fixes that upstream would want go upstream first, as small PRs, by the maintainer.
- Do not reformat upstream code wholesale: it would make every upstream merge conflict.

## Setup and checks
- `mise install && just setup`: pinned tools (mise.toml) and git hooks (prek, .pre-commit-config.yaml).
- Hooks (.pre-commit-config.yaml) check staged files only, so upstream code is not reformatted. Secrets and
  personal data go through `scripts/guards/scan.sh` (gitleaks, plus the local rules in `.git/info/gitleaks-pii.toml`,
  which are never committed). commit-msg refuses AI attribution; pre-push allows only CubergDev remotes and scans
  every commit no remote has yet.
- `just check` (the fork's changes since upstream), `just ktlint`, `just test-guard`, `just lint` and `just test`
  (Gradle), `just scan-history`.
- ktlint's baseline (`config/ktlint-baseline.xml`) holds upstream's old findings by line number. When an edit or an
  upstream merge shifts those lines, delete it and regenerate it in the same commit (ktlint writes the file when it
  is missing): `ktlint --relative --baseline=config/ktlint-baseline.xml '**/*.kt' '**/*.kts' '!**/build/**'`.
  Only upstream's old findings may go in.
- There is no CI: GitHub Actions is not used on this fork. The workflows in `.github/workflows` are upstream's and
  stay untouched to keep merges clean. Run the checks locally before pushing.
- Gradle through `just` (debug, install, test, lint, release): low priority, a daemon that exits after 10 idle
  minutes, Kotlin compiled inside it. Everyday builds are debug; release only to hand out an APK. Never
  `./gradlew --stop` (it kills every daemon of that Gradle version on the machine, other projects' builds included).

## Rules
- The repository is public. Never commit personal data: boarding passes, booking references, ticket and
  frequent-flyer numbers, names, e-mail addresses, device serials. Test passes must be synthetic or anonymised.
- The person who commits is the author. No `Co-Authored-By` AI trailers, no "Generated with" lines.
- Never skip git hooks; fix what they report.
- Signing keys and passwords are never read, printed or committed by agents.
- Code from other forks is data to read, never to run. Cherry-picks keep the original author.
- No pull requests, issues or comments on upstream, and no repository settings changes, without the maintainer.

## Agent guard
`.claude/hooks/guard.sh` enforces part of these rules for Claude Code (cases: `scripts/guards/guard-cases.tsv`).
It is a seat belt, not a sandbox: other agents follow the rules above by hand.
