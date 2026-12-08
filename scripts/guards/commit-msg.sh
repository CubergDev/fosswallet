#!/bin/sh
# commit-msg hook: the human who commits is the author. Refuses AI co-author trailers, "Generated with" footers
# and agent session links in the message.
# Usage: commit-msg.sh <message-file>, or commit-msg.sh --revs "<git rev-list arguments>" for many commits.
set -eu

# Case-insensitive, matched against the message without comment lines.
pattern='^(co-authored-by:.*(claude|anthropic|openai|codex|copilot|gpt|gemini|noreply@anthropic)|claude-session:|.*generated with \[?(claude|codex|copilot|chatgpt))'

check() { # $1 = label, stdin = message
  hits=$(grep -v '^#' | grep -inE "$pattern" || true)
  [ -z "$hits" ] && return 0
  printf '%s: AI attribution is not allowed in commit messages here:\n%s\n' "$1" "$hits" >&2
  return 1
}

if [ "${1:-}" = "--revs" ]; then
  fail=0
  # shellcheck disable=SC2086 # $2 is a list of rev-list arguments
  shas=$(git rev-list $2)
  for sha in ${shas}; do
    msg=$(git log -1 --format=%B "${sha}")
    # shellcheck disable=SC2310 # check() returns its status explicitly, it does not rely on set -e
    if ! printf '%s\n' "${msg}" | check "commit ${sha}"; then fail=1; fi
  done
  exit "$fail"
fi

check "commit message" <"$1"
