# Local tasks. GitHub Actions is not used: these and the git hooks (.pre-commit-config.yaml) are the checks.
# `just` lists the recipes. Gradle recipes use --no-daemon and never `--stop` (that kills every daemon of the
# same Gradle version on the machine, other projects' builds included).
set shell := ["sh", "-eu", "-c"]

default:
    @just --list

# Install the pinned tools and the git hooks.
setup:
    mise install
    prek install

# Hooks over every file changed since upstream (the fork's own work), not over upstream code.
check base="upstream/main":
    prek run --from-ref "$(git merge-base {{ base }} HEAD)" --to-ref HEAD

# ktlint over the whole tree against the baseline (no Gradle needed).
ktlint:
    ktlint --relative --baseline=config/ktlint-baseline.xml '**/*.kt' '**/*.kts' '!**/build/**'

# Android Lint (Gradle).
lint:
    ./gradlew --no-daemon lintDebug

# Unit tests (Gradle).
test:
    ./gradlew --no-daemon testDebugUnitTest

# Secrets and personal data in the whole history (run before every first push of a new branch).
scan-history:
    gitleaks git --no-banner --redact --log-opts=--all .
    pii="$(git rev-parse --absolute-git-dir)/info/gitleaks-pii.toml"; \
    if [ -f "$pii" ]; then gitleaks git --no-banner --redact --config "$pii" --log-opts=--all .; \
    else echo "no local PII rules ($pii): personal data not scanned" >&2; fi
