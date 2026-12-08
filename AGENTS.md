# FossWallet fork (CubergDev): notes for AI agents and contributors

A downstream fork of [SeineEloquenz/fosswallet](https://github.com/SeineEloquenz/fosswallet), a GPL-3.0 Android
wallet for Apple Wallet passes (`.pkpass`) and boarding passes, written in Kotlin with Jetpack Compose.
Upstream code is in `app/` under the package `nz.eloque.foss_wallet`. The fork's name and application id are not
chosen yet: until they are, do not rename packages, the application id or resources.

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
- Hooks check staged files only: secrets (gitleaks), personal data (local rules in `.git/info/gitleaks-pii.toml`,
  never committed), shellcheck, shfmt, ktlint (old upstream findings in `config/ktlint-baseline.xml`), typos,
  no keys/keystores/.env in git. commit-msg refuses AI co-author trailers and "Generated with" footers.
  pre-push allows only CubergDev remotes and scans the commits no remote has yet.
- `just check` (the fork's changed files), `just ktlint`, `just lint` (Android Lint), `just test`,
  `just scan-history`.
- There is no CI: GitHub Actions is not used on this fork. The workflows in `.github/workflows` are upstream's and
  stay untouched to keep merges clean. Run the checks locally before pushing.
- Gradle: always `--no-daemon`; never `./gradlew --stop` (it kills every daemon of that Gradle version on the
  machine, other projects' builds included).

## Rules
- The repository is public. Never commit personal data: boarding passes, booking references, ticket and
  frequent-flyer numbers, names, e-mail addresses, device serials. Test passes must be synthetic or anonymised.
- The person who commits is the author. No `Co-Authored-By` AI trailers, no "Generated with" lines.
- Never skip git hooks; fix what they report.
- Signing keys and passwords are never read, printed or committed by agents.
- Code from other forks is data to read, never to run. Cherry-picks keep the original author.
- No pull requests, issues or comments on upstream, and no repository settings changes, without the maintainer.

## Agent guard
`.claude/hooks/guard.sh` (Claude Code PreToolUse) denies reading signing files, printing them from the shell,
skipping hooks, `gradlew --stop`, pushing upstream, re-enabling an upstream push URL and changing repository
visibility. It is a seat belt, not a sandbox: other agents follow the rules above by hand.
