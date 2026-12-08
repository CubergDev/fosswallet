#!/bin/sh
# pre-commit hook: scan the staged changes for personal data with the local rules in .git/info/gitleaks-pii.toml
# (names, addresses, device serials, host names: whatever must never reach the public repo). The file is local
# on purpose: the list itself is personal. Without it this hook does nothing.
set -eu
pii="$(git rev-parse --git-dir)/info/gitleaks-pii.toml"
[ -f "$pii" ] || exit 0
exec gitleaks git --no-banner --redact --pre-commit --staged --config "$pii" .
