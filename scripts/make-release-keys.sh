#!/bin/sh
# Creates Keeppu's release keys once, the same scheme as the maintainer's other fork:
#   K1  release.p12, alias keeppu      RSA-4096   v2 + v3 signatures (Android 9-16)
#   K2  rsa.p12,     alias keeppu-rsa  RSA-4096   v3.2 hybrid, classical half (Android 17+), rotated from K1
#   K3  pqc.p12,     alias keeppu-pqc  ML-DSA-87  v3.2 hybrid, post-quantum half (Android 17+), rotated from K1
# plus the two rotation lineages and signing.properties for scripts/sign-release.sh.
# Everything goes into FORK_SIGNING_DIR (default ~/.config/fosswallet-signing), mode 0700/0600, with one random
# password in a file. Nothing secret is printed; the certificate fingerprints (public) are.
# Losing this folder means users must uninstall to install a newer build: back it up.
# Needs: keytool from JDK 24+ (ML-DSA), apksigner from build-tools 38+ (APKSIGNER or found in the SDK).
set -eu

dir=${FORK_SIGNING_DIR:-${HOME}/.config/fosswallet-signing}
dir=${dir%/}
sdk=${ANDROID_HOME:-${HOME}/.local/share/android-sdk}
if [ -z "${APKSIGNER:-}" ]; then
  # The newest build-tools 38+ apksigner (directories sort by version).
  for candidate in "${sdk}"/build-tools/38*/apksigner "${sdk}"/build-tools/39*/apksigner; do
    [ -x "${candidate}" ] && APKSIGNER=${candidate}
  done
fi
apksigner=${APKSIGNER:-}
[ -x "${apksigner}" ] || {
  echo "apksigner from build-tools 38+ not found (set APKSIGNER)" >&2
  exit 1
}
if [ -e "${dir}/release.p12" ]; then
  echo "${dir} already has keys; refusing to overwrite them" >&2
  exit 1
fi

umask 077
mkdir -p "${dir}"
chmod 700 "${dir}"
pw="${dir}/password"
# 32 random bytes as hex: no characters that need quoting anywhere.
od -An -N32 -tx1 /dev/urandom >"${pw}.raw"
tr -d ' \n' <"${pw}.raw" >"${pw}"
rm -f "${pw}.raw"

gen() { # $1 file, $2 alias, $3... keytool key options
  file=$1 alias=$2
  shift 2
  keytool -genkeypair -noprompt -storetype PKCS12 -keystore "${dir}/${file}" -alias "${alias}" \
    -storepass:file "${pw}" -keypass:file "${pw}" -validity 36500 -dname "CN=Keeppu" "$@" >/dev/null
}
gen release.p12 keeppu -keyalg RSA -keysize 4096 -sigalg SHA256withRSA
gen rsa.p12 keeppu-rsa -keyalg RSA -keysize 4096 -sigalg SHA256withRSA
gen pqc.p12 keeppu-pqc -keyalg ML-DSA-87

KEEPPU_PW=$(cat "${pw}")
export KEEPPU_PW
rotate() { # $1 lineage, $2 new keystore, $3 new alias
  "${apksigner}" rotate --out "${dir}/$1" \
    --old-signer --ks "${dir}/release.p12" --ks-key-alias keeppu --ks-pass env:KEEPPU_PW \
    --new-signer --ks "${dir}/$2" --ks-key-alias "$3" --ks-pass env:KEEPPU_PW \
    --set-rollback false
}
rotate lineage-rsa.bin rsa.p12 keeppu-rsa
rotate lineage-pqc.bin pqc.p12 keeppu-pqc

cat >"${dir}/signing.properties" <<EOF
APKSIGNER=${apksigner}
PASSWORD_FILE=${pw}
KEYSTORE_FILE=${dir}/release.p12
KEYSTORE_ALIAS=keeppu
ROTATED_KEYSTORE_FILE=${dir}/rsa.p12
ROTATED_ALIAS=keeppu-rsa
ROTATED_LINEAGE=${dir}/lineage-rsa.bin
PQC_KEYSTORE_FILE=${dir}/pqc.p12
PQC_ALIAS=keeppu-pqc
PQC_LINEAGE=${dir}/lineage-pqc.bin
EOF
chmod 600 "${dir}"/*

for ks in release.p12:keeppu rsa.p12:keeppu-rsa pqc.p12:keeppu-pqc; do
  listing=$(keytool -list -v -keystore "${dir}/${ks%%:*}" -alias "${ks#*:}" -storepass:file "${pw}")
  fingerprint=$(printf '%s\n' "${listing}" | sed -n 's/^[[:space:]]*SHA256: //p')
  printf '%s %s\n' "${ks}" "${fingerprint}"
done
echo "Keys created in ${dir}. Back the folder up (it is the only copy)."
