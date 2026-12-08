#!/bin/sh
# pre-push hook: push only to the fork's own remotes, and scan what is about to leave the machine.
#   - the push URL must match FORK_PUSH_ALLOW (default: the CubergDev GitHub org); upstream remotes have their
#     push URL set to DISABLED, this is the second lock;
#   - commits not yet on any remote: no AI attribution in messages (commit-msg.sh), no secrets (gitleaks),
#     and no personal data if .git/info/gitleaks-pii.toml exists (local, never committed).
# Run by prek (PRE_COMMIT_REMOTE_URL / PRE_COMMIT_TO_REF, once per pushed ref) or as a plain git hook
# (remote name and URL as arguments, ref lines on stdin).
set -eu

here=$(cd "$(dirname "$0")" && pwd)
zero=0000000000000000000000000000000000000000
pii="$(git rev-parse --git-dir)/info/gitleaks-pii.toml"
allow=${FORK_PUSH_ALLOW:-'^(https://github\.com/|git@github\.com:|ssh://git@github\.com/)CubergDev/'}

url=${PRE_COMMIT_REMOTE_URL:-${2:-}}
if ! printf '%s' "$url" | grep -qE "$allow"; then
  echo "pre-push: refusing to push to '$url' (allowed: $allow)" >&2
  exit 1
fi

fail=0
scan() { # $1 = sha being pushed
  [ "$1" = "$zero" ] && return 0 # deleting a branch
  # Only what no remote has yet: upstream history was scanned once and is not ours to rewrite.
  revs="$1 --not --remotes"
  # shellcheck disable=SC2086 # $revs is a list of rev-list arguments
  first=$(git rev-list -n 1 $revs)
  [ -n "${first}" ] || return 0
  "$here/commit-msg.sh" --revs "$revs" || fail=1
  gitleaks git --no-banner --redact --log-opts="$revs" . || fail=1
  if [ -f "$pii" ]; then
    gitleaks git --no-banner --redact --config "$pii" --log-opts="$revs" . || fail=1
  fi
}

if [ -n "${PRE_COMMIT_TO_REF:-}" ]; then
  sha=$(git rev-parse "${PRE_COMMIT_TO_REF}")
  scan "${sha}"
else
  while read -r _local_ref local_sha _remote_ref _remote_sha; do scan "$local_sha"; done
fi
exit "$fail"
