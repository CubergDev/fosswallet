#!/bin/sh
# Secrets and personal data: runs `gitleaks git <args>` with the default rules, then again with the local
# personal-data rules in .git/info/gitleaks-pii.toml if that file exists (it is local on purpose: the list itself is
# personal). The common git dir is used, so the rules also apply in linked worktrees.
# Usage: scan.sh --pre-commit --staged | scan.sh --log-opts="<rev-list args>"
set -eu

pii="$(git rev-parse --path-format=absolute --git-common-dir)/info/gitleaks-pii.toml"
fail=0
gitleaks git --no-banner --redact "$@" . || fail=1
if [ -f "${pii}" ]; then
  gitleaks git --no-banner --redact --config "${pii}" "$@" . || fail=1
elif [ -z "${FORK_NO_PII_RULES:-}" ]; then
  echo "scan.sh: no local personal-data rules at ${pii}; only secrets were scanned" >&2
fi
exit "${fail}"
