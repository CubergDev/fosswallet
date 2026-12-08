#!/bin/sh
# pre-push hook: push only to the fork's own remotes, and scan what is about to leave the machine.
#   - the push URL must match FORK_PUSH_ALLOW (default: the CubergDev GitHub org); upstream remotes have their
#     push URL set to DISABLED, this is the second lock;
#   - every local commit that no remote has yet (all branches and tags, not only the pushed ones: prek reports just
#     the first pushed ref, so scanning more is the safe side): no AI attribution in messages, no secrets, no
#     personal data (scan.sh).
# Run by prek (PRE_COMMIT_REMOTE_URL) or as a plain git hook (remote name and URL as arguments).
set -eu

here=$(cd "$(dirname "$0")" && pwd)
allow=${FORK_PUSH_ALLOW:-'^(https://github\.com/|git@github\.com:|ssh://git@github\.com/)CubergDev/'}

url=${PRE_COMMIT_REMOTE_URL:-${2:-}}
if ! printf '%s' "${url}" | grep -qE "${allow}"; then
  echo "pre-push: refusing to push to '${url}' (allowed: ${allow})" >&2
  exit 1
fi

revs="--branches --tags --not --remotes"
# shellcheck disable=SC2086 # $revs is a list of rev-list arguments
first=$(git rev-list -n 1 ${revs})
[ -n "${first}" ] || exit 0
fail=0
"${here}/commit-msg.sh" --revs "${revs}" || fail=1
"${here}/scan.sh" --log-opts="${revs}" || fail=1
exit "${fail}"
