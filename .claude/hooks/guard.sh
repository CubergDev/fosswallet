#!/bin/sh
# PreToolUse hook for AI agents working in this repo (Claude Code; Codex reads AGENTS.md). A seat belt, not a
# sandbox: it keeps agents away from signing material and from steps that are the maintainer's alone (rules in
# AGENTS.md). Cases it must deny or allow: scripts/guards/guard-cases.tsv (`just test-guard`).
# Input: the hook JSON on stdin. Output: a deny decision with the reason, or nothing. Exit 2 (blocks) if it can't run.
set -eu

if ! command -v jq >/dev/null; then
  echo "guard.sh: jq is missing, refusing every tool call until it is installed" >&2
  exit 2
fi

input=$(cat)
tool=$(printf '%s' "${input}" | jq -r '.tool_name // empty')
signing_dir=${FORK_SIGNING_DIR:-${HOME}/.config/fosswallet-signing}
signing_dir=${signing_dir%/}

deny() {
  jq -n --arg r "$1" '{hookSpecificOutput: {hookEventName: "PreToolUse", permissionDecision: "deny", permissionDecisionReason: $r}}'
  exit 0
}

# File names that hold signing material or secrets, for shell commands. Paths of file tools also match .pem and
# .key, which in a command line are too often something else (jq '.key', it.key).
secret_names='(signing|keystore)\.properties|[A-Za-z0-9_.-]*\.(p12|jks|keystore|pk8)|lineage[A-Za-z0-9_.-]*\.bin|\.env(\.[A-Za-z0-9_-]+)?'
secret_paths="${secret_names}|[A-Za-z0-9_.-]*\\.(pem|key)"
# Templates are fine to read.
template='\.(example|sample|tpl)$'

case "${tool}" in
  Read | Edit | Write | MultiEdit | NotebookEdit | Grep | Glob)
    path=$(printf '%s' "${input}" | jq -r '.tool_input.file_path // .tool_input.notebook_path // .tool_input.path // empty')
    path=${path%/}
    case "${path}" in
      "") ;;
      # The signing folder itself, anything inside it, or a search over a folder that contains it.
      "${signing_dir}" | "${signing_dir}"/*) deny "Signing keys are off limits to agents (${signing_dir})." ;;
      *) case "${signing_dir}" in "${path}"/*) if [ "${tool}" = Grep ] || [ "${tool}" = Glob ]; then
        deny "Do not search a folder that contains the signing keys (${signing_dir}); narrow the path."
      fi ;; *) ;; esac ;;
    esac
    if printf '%s' "${path}" | grep -qE "(^|/)(${secret_paths})\$" && ! printf '%s' "${path}" | grep -qE "${template}"; then
      deny "Signing material and secret files are off limits to agents: ${path}. Key names only: cut -d= -f1 <file>"
    fi
    ;;
  Bash)
    cmd=$(printf '%s' "${input}" | jq -r '.tool_input.command // empty')
    # The command without quoted strings and comments: flags and remote names inside a commit message or a
    # comment are not what the command does.
    bare=$(printf '%s\n' "${cmd}" | sed -E "s/'[^']*'//g; s/\"[^\"]*\"//g; s/(^|[[:space:]])#.*\$//")

    # Signing folder, by name, so that ~/..., $HOME/... and relative spellings are caught too.
    if printf '%s' "${cmd}" | grep -qF "${signing_dir##*/}"; then
      deny "Signing keys are off limits to agents (${signing_dir})."
    fi
    # Any command naming a secret file, quoted or not, except listing key names with `cut -d= -f1 <file>`.
    names=$(printf '%s\n' "${cmd}" | sed -E 's/[^[:space:]"'\'']*\.(example|sample|tpl)([[:space:]"'\'']|$)/ /g')
    if printf '%s' "${names}" | grep -qE "(^|[^A-Za-z0-9_])(${secret_names})([[:space:]\"');&|>]|\$)" \
      && ! printf '%s' "${cmd}" | grep -qE '^cut -d= -f1 [^;&|<>$`]+$'; then
      deny "Do not read, print or copy signing material or secret files. Key names only: cut -d= -f1 <file>."
    fi
    if printf '%s' "${cmd}" | grep -qE 'storePassword|keyPassword'; then
      deny "Signing passwords are off limits to agents. Edit signing config with the Edit tool, without the values."
    fi

    # Git hooks must run: no hook-skip flag, no -n on commit, no other hooks path, no prek SKIP variables.
    if printf '%s' "${bare}" | grep -qE -- '--no-verify|core\.hooksPath|(^|[;&|[:space:]])(export[[:space:]]+)?(PREK_)?SKIP=' \
      || printf '%s' "${bare}" | grep -qE '(^|[;&|(])[[:space:]]*git([[:space:]]+[^;&|]*)?[[:space:]]commit([[:space:]]+[^;&|]*)?[[:space:]]-[a-zA-Z]*n[a-zA-Z]*([[:space:]]|$)'; then
      deny "Git hooks must run (they scan for secrets and AI attribution). Fix what they report instead of skipping them."
    fi
    if printf '%s' "${bare}" | grep -qE '(gradlew|gradle)([[:space:]]+[^;&|]*)?[[:space:]]--stop([[:space:]]|$)'; then
      deny "Do not run 'gradlew --stop': it kills every daemon of that Gradle version, other projects' builds included. Build with --no-daemon."
    fi
    # Pushes go to origin (CubergDev) only: not to the upstream remote, not to a URL outside CubergDev.
    if printf '%s' "${bare}" | grep -qE 'git([[:space:]]+[^;&|]*)?[[:space:]]push([[:space:]]+[^;&|]*)?[[:space:]]upstream([[:space:]]|$|[;&|)])' \
      || { printf '%s' "${bare}" | grep -qE 'git([[:space:]]+[^;&|]*)?[[:space:]]push[^;&|]*(://|git@)' \
        && ! printf '%s' "${bare}" | grep -qE 'push[^;&|]*(github\.com[/:]CubergDev/)'; }; then
      deny "Push only to origin (CubergDev). Upstream is fetch-only."
    fi
    if printf '%s' "${bare}" | grep -qE 'remote[[:space:]]+set-url[^;&|]*--push|remote\.[^[:space:].]+\.pushurl'; then
      deny "Push URLs are the maintainer's to change; upstream stays DISABLED."
    fi
    if printf '%s' "${cmd}" | grep -qE 'gh[[:space:]]+repo[[:space:]]+(edit|create)[^;&|]*--(visibility|public|private)|gh[[:space:]]+api[^;&|]*(private|visibility)[\"]?[=:]'; then
      deny "Repository visibility is the maintainer's decision; ask them."
    fi
    ;;
  *) ;;
esac
exit 0
