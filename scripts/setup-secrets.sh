#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ROOT_DIR}/.env"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Create .env with your credentials first." >&2
  exit 1
fi

tmp_env="$(mktemp)"
trap 'rm -f "${tmp_env}"' EXIT
tr -d '\r' < "${ENV_FILE}" > "${tmp_env}"

set -a
# shellcheck source=/dev/null
source "${tmp_env}"
set +a

required_vars=(
  FIREBASE_PROJECT_NUMBER
  FIREBASE_PROJECT_ID
  FIREBASE_STORAGE_BUCKET
  FIREBASE_APP_ID
  FIREBASE_API_KEY
  FIREBASE_ANDROID_OAUTH_CLIENT_ID
  FIREBASE_ANDROID_CERT_HASH
  FIREBASE_WEB_OAUTH_CLIENT_ID
  FIRESTORE_DATABASE_ID
  RECAPTCHA_SITE_KEY
)

for var in "${required_vars[@]}"; do
  if [[ -z "${!var:-}" ]]; then
    echo "Missing required variable ${var} in .env" >&2
    exit 1
  fi
done

xml_escape() {
  local s="$1"
  s="${s//&/&amp;}"
  s="${s//</&lt;}"
  s="${s//>/&gt;}"
  s="${s//\"/&quot;}"
  s="${s//\'/&apos;}"
  printf '%s' "$s"
}

mkdir -p "${ROOT_DIR}/app" "${ROOT_DIR}/app/src/main/res/values"
