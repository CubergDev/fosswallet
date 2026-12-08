# Local tasks. GitHub Actions is not used: these and the git hooks (.pre-commit-config.yaml) are the checks.
# `just` lists the recipes. Gradle recipes use --no-daemon (see AGENTS.md).
set shell := ["sh", "-eu", "-c"]

default:
    @just --list

# Install the git hooks (run `mise install` first: it provides just itself and the hook tools).
setup:
    prek install

# The fork's own work since upstream: hooks over the changed files, then secrets and personal data in its commits.
check base="upstream/main":
    prek run --from-ref {{ base }} --to-ref HEAD
    scripts/guards/scan.sh --log-opts="$(git merge-base {{ base }} HEAD)..HEAD"

# ktlint over the whole tree against the baseline (no Gradle needed).
ktlint:
    prek run ktlint --all-files

# Cases for the agent guard (.claude/hooks/guard.sh).
test-guard:
    scripts/guards/test-guard.sh

# Android Lint (Gradle).
lint:
    ./gradlew --no-daemon lintDebug

# Unit tests (Gradle).
test:
    ./gradlew --no-daemon testDebugUnitTest

# Secrets and personal data in the whole history.
scan-history:
    scripts/guards/scan.sh --log-opts=--all
