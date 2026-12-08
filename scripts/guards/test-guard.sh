#!/bin/sh
# Runs .claude/hooks/guard.sh against scripts/guards/guard-cases.tsv and reports every case whose decision differs.
# The signing folder is pointed at a fixed fake path, so the cases do not depend on the machine.
set -eu

root=$(git rev-parse --show-toplevel)
guard="${root}/.claude/hooks/guard.sh"
cases="${root}/scripts/guards/guard-cases.tsv"
export FORK_SIGNING_DIR="${HOME}/.config/fosswallet-signing"
tab=$(printf '\t')

fail=0
total=0
while IFS="${tab}" read -r want tool arg; do
  case "${want}" in deny | allow) ;; *) continue ;; esac
  case "${arg}" in \~/*) arg="${HOME}/${arg#\~/}" ;; *) ;; esac
  if [ "${tool}" = Bash ]; then
    json=$(jq -n --arg c "${arg}" '{tool_name: "Bash", tool_input: {command: $c}}')
  else
    case "${arg}" in /*) ;; *) arg="${root}/${arg}" ;; esac
    json=$(jq -n --arg t "${tool}" --arg p "${arg}" '{tool_name: $t, tool_input: {file_path: $p, path: $p}}')
  fi
  out=$(printf '%s' "${json}" | "${guard}")
  got=allow
  case "${out}" in *'"deny"'*) got=deny ;; *) ;; esac
  total=$((total + 1))
  if [ "${got}" != "${want}" ]; then
    printf 'want %s, got %s: %s %s\n' "${want}" "${got}" "${tool}" "${arg}"
    fail=1
  fi
done <"${cases}"
[ "${fail}" = 0 ] && echo "guard: ${total} cases pass"
exit "${fail}"
