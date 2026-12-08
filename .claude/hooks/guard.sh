#!/bin/sh
# PreToolUse hook for AI agents working in this repo (Claude Code; Codex reads AGENTS.md).
# Keeps agents away from signing material and from steps that are the maintainer's alone. Denies:
#   - reading or editing keystores, lineages, signing.properties, .env files and the signing key folder
#     (FORK_SIGNING_DIR, default ~/.config/fosswallet-signing);
#   - shell commands that print those files, skip git hooks (--no-verify), push to an upstream remote,
#     re-enable an upstream push URL, or change the GitHub repo's visibility;
#   - `gradlew --stop` / `gradle --stop`: it stops every daemon of that Gradle version on the machine, including
#     other projects' builds. Use --no-daemon instead.
# Input: the hook JSON on stdin. Output: a deny decision with the reason, or nothing.
set -eu

input=$(cat)
tool=$(printf '%s' "${input}" | jq -r '.tool_name // empty')
signing_dir=${FORK_SIGNING_DIR:-${HOME}/.config/fosswallet-signing}

deny() {
  jq -n --arg r "$1" '{hookSpecificOutput: {hookEventName: "PreToolUse", permissionDecision: "deny", permissionDecisionReason: $r}}'
  exit 0
}

secret_path='(signing\.properties|\.(p12|jks|keystore|pk8)|lineage[^/ ]*\.bin|(^|/)\.env(\.[^/ ]*)?)$'

case "${tool}" in
  Read | Edit | Write | MultiEdit | NotebookEdit | Grep | Glob)
    path=$(printf '%s' "${input}" | jq -r '.tool_input.file_path // .tool_input.notebook_path // .tool_input.path // empty')
    case "${path}" in
      "${signing_dir}" | "${signing_dir}"/*) deny "Signing keys are off limits to agents (${signing_dir})." ;;
      *) ;;
    esac
    if printf '%s' "${path}" | grep -qE "${secret_path}"; then
      deny "Signing material and .env files are off limits to agents: ${path}. List key names with: cut -d= -f1 <file>"
    fi
    ;;
  Bash)
    cmd=$(printf '%s' "${input}" | jq -r '.tool_input.command // empty')
    # By folder name, so that ~/..., $HOME/... and relative spellings are caught too.
    if printf '%s' "${cmd}" | grep -qF "${signing_dir##*/}"; then
      deny "Signing keys are off limits to agents (${signing_dir})."
    fi
    # A reader or copier aimed at a secret file. `cut -d= -f1` (key names only) stays allowed.
    if printf '%s' "${cmd}" | grep -qE '(^|[;&|(` ])(cat|less|more|head|tail|bat|xxd|od|hexdump|base64|strings|cp|scp|rsync|grep|rg|sed|awk|nl|tac|keytool)( [^;&|]*)? [^ ;&|]*(signing\.properties|\.p12|\.jks|\.keystore|\.pk8|lineage[^ ]*\.bin|\.env)( |$|[;&|)])'; then
      deny "Do not print or copy signing material or .env files. Key names only: cut -d= -f1 <file>."
    fi
    if printf '%s' "${cmd}" | grep -qE -- '--no-verify|(^|[ ;&|])git( -[cC] [^ ]+)* (commit|push|merge|am|rebase)( [^;&|]*)? -n( |$)'; then
      deny "Git hooks must run (they scan for secrets and AI attribution). Fix what they report instead of skipping them."
    fi
    if printf '%s' "${cmd}" | grep -qE '(^|[ ;&|(/])(gradlew|gradle)( [^;&|]*)? --stop( |$|[;&|)])'; then
      deny "Do not run 'gradlew --stop': it kills every daemon of that Gradle version, other projects' builds included. Build with --no-daemon."
    fi
    if printf '%s' "${cmd}" | grep -qE 'git( -[cC] [^ ]+)* push( [^;&|]*)? upstream'; then
      deny "Upstream remotes are fetch-only. Push to origin (CubergDev)."
    fi
    if printf '%s' "${cmd}" | grep -qE 'git( -[cC] [^ ]+)* remote set-url( [^;&|]*)? --push( [^;&|]*)? upstream'; then
      deny "Upstream push URLs stay DISABLED."
    fi
    if printf '%s' "${cmd}" | grep -qE 'gh (repo (edit|create)|api)[^;&|]*(--visibility|visibility|private=false|"private": *false)'; then
      deny "Repository visibility is the maintainer's decision; ask them."
    fi
    ;;
  *) ;;
esac
exit 0
