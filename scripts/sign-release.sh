#!/bin/sh
# Signs a release APK with Keeppu's keys (scripts/make-release-keys.sh):
#   Android 9-16   APK Signature Scheme v2 and v3, K1 (RSA-4096)
#   Android 17+    v3.2 hybrid: K2 (RSA-4096) + K3 (ML-DSA-87), both rotated from K1
# v2 is forced on: apksigner drops it for minSdk 28 (v3 covers Android 9+), but some third-party checkers read it.
# No v4 signature (.idsig): it only serves incremental installs and does not combine with the hybrid.
# The alignment Gradle gave the APK is kept (--alignment-preserved), so F-Droid's apksigcopier can copy it.
# Usage: scripts/sign-release.sh <unsigned.apk> [out.apk] (default: x-unsigned.apk -> x.apk, x.apk -> x-signed.apk).
# Settings: SIGNING_PROPERTIES, default FORK_SIGNING_DIR/signing.properties (FORK_SIGNING_DIR default
# ~/.config/fosswallet-signing). Nothing secret is printed.
set -eu

dir=${FORK_SIGNING_DIR:-${HOME}/.config/fosswallet-signing}
props="${SIGNING_PROPERTIES:-${dir%/}/signing.properties}"
[ -r "${props}" ] || {
  echo "${props} is missing: run scripts/make-release-keys.sh first" >&2
  exit 1
}
[ $# -ge 1 ] || {
  echo "usage: $0 <unsigned.apk> [out.apk]" >&2
  exit 2
}

get() {
  value=$(sed -n "s/^$1=//p" "${props}")
  [ -n "${value}" ] || {
    echo "$1 is missing in ${props}" >&2
    exit 1
  }
  printf '%s' "${value}"
}
# Read first: a failing $(get) inside the command line below would not stop the script.
apksigner=$(get APKSIGNER)
pw=$(get PASSWORD_FILE)
k1=$(get KEYSTORE_FILE)
k1_alias=$(get KEYSTORE_ALIAS)
k2=$(get ROTATED_KEYSTORE_FILE)
k2_alias=$(get ROTATED_ALIAS)
k2_lineage=$(get ROTATED_LINEAGE)
k3=$(get PQC_KEYSTORE_FILE)
k3_alias=$(get PQC_ALIAS)
k3_lineage=$(get PQC_LINEAGE)

KEEPPU_PW=$(cat "${pw}")
export KEEPPU_PW
in=$1
out=${2:-$(printf '%s' "${in}" | sed -e 's/-unsigned\.apk$/.apk/' -e 't' -e 's/\.apk$/-signed.apk/')}
tmp="${out}.signing"
"${apksigner}" sign --out "${tmp}" --v2-signing-enabled true --v4-signing-enabled false --alignment-preserved \
  --ks "${k1}" --ks-key-alias "${k1_alias}" --ks-pass env:KEEPPU_PW \
  --next-signer --ks "${k2}" --ks-key-alias "${k2_alias}" --ks-pass env:KEEPPU_PW \
  --signer-lineage "${k2_lineage}" --hybrid-signer-role classical \
  --next-signer --ks "${k3}" --ks-key-alias "${k3_alias}" --ks-pass env:KEEPPU_PW \
  --signer-lineage "${k3_lineage}" --hybrid-signer-role pqc \
  --hybrid-min-sdk-version 37 \
  "${in}"
# A plain verify also passes a v2-only APK: require every scheme this script is for. Verifying from API 24 (below
# the app's minSdk 28) makes apksigner check the v2 block too; from 28 it reports v2 as unchecked.
report=$("${apksigner}" verify --min-sdk-version 24 -v "${tmp}")
for scheme in "v2 scheme" "v3 scheme" "v3.2 scheme"; do
  if ! printf '%s\n' "${report}" | grep -q "Verified using ${scheme}.*: true"; then
    echo "${tmp}: not signed with the ${scheme}" >&2
    printf '%s\n' "${report}" | grep '^Verified using' >&2
    rm -f "${tmp}"
    exit 1
  fi
done
mv -f "${tmp}" "${out}"
echo "${out}"
