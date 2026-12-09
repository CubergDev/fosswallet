# Local tasks. GitHub Actions is not used: these and the git hooks (.pre-commit-config.yaml) are the checks.
# `just` lists the recipes. Gradle runs at low priority with a daemon that exits after 10 idle minutes, and Kotlin
# compiles inside it, so a series of builds stays warm without leaving JVMs behind (see AGENTS.md).
set shell := ["sh", "-eu", "-c"]

gradle := "nice -n 15 ./gradlew --daemon -Dorg.gradle.daemon.idletimeout=600000 -Pkotlin.compiler.execution.strategy=in-process"
device := env("ANDROID_SERIAL", "")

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

# Debug APK, the everyday build (installs as dev.cuberg.keeppu.dev next to the release).
debug:
    {{ gradle }} assembleDebug

# Build the debug APK and install it on the device adb sees (ANDROID_SERIAL picks one of several).
install: debug
    adb {{ if device == "" { "" } else { "-s " + device } }} install --user 0 -r app/build/outputs/apk/debug/app-debug.apk

# Unit tests; a filter runs only some: just test 'dev.cuberg.keeppu.*'
test filter="":
    {{ gradle }} testDebugUnitTest {{ if filter == "" { "" } else { "--tests '" + filter + "'" } }}

# Android Lint.
lint:
    {{ gradle }} lintDebug

# Release APKs (arm64 and universal), signed with the local keys (scripts/sign-release.sh). Only for handing out.
release:
    {{ gradle }} -Pkeeppu.abis=arm64-v8a assembleRelease
    for apk in app/build/outputs/apk/release/*-release-unsigned.apk; do scripts/sign-release.sh "$apk"; done

# Secrets and personal data in the whole history.
scan-history:
    scripts/guards/scan.sh --log-opts=--all
