#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ROOT_DIR}/.env"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Copy .env.example to .env and fill in your credentials first." >&2
  exit 1
fi

# Safely parse KEY=VALUE pairs without executing shell code from .env
declare -A ENV_MAP=()
while IFS= read -r raw_line || [[ -n "${raw_line}" ]]; do
  line="${raw_line%$'\r'}"
  # Skip blank lines and comments
  if [[ "${line}" =~ ^[[:space:]]*$ ]] || [[ "${line}" =~ ^[[:space:]]*# ]]; then
    continue
  fi
  # Strip optional leading "export "
  line="${line#export }"
  if [[ "${line}" != *"="* ]]; then
    continue
  fi
  key="${line%%=*}"
  val="${line#*=}"
  # Trim whitespace around key
  key="$(printf '%s' "${key}" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
  # Strip matching surrounding quotes from value
  if [[ "${val}" =~ ^\"(.*)\"$ ]]; then
    val="${BASH_REMATCH[1]}"
  elif [[ "${val}" =~ ^\'(.*)\'$ ]]; then
    val="${BASH_REMATCH[1]}"
  fi
  if [[ -n "${key}" ]]; then
    ENV_MAP["${key}"]="${val}"
  fi
done < "${ENV_FILE}"

get_env() {
  local key="$1"
  printf '%s' "${ENV_MAP[${key}]:-}"
}

is_placeholder() {
  local val="$1"
  [[ -z "${val}" || "${val}" == YOUR_* || "${val}" == MY_* ]]
}

json_escape() {
  local s="$1"
  s="${s//\\/\\\\}"
  s="${s//\"/\\\"}"
  s="${s//$'\n'/\\n}"
  s="${s//$'\r'/}"
  s="${s//$'\t'/\\t}"
  printf '%s' "${s}"
}

xml_escape() {
  local s="$1"
  s="${s//&/&amp;}"
  s="${s//</&lt;}"
  s="${s//>/&gt;}"
  s="${s//\"/&quot;}"
  s="${s//\'/&apos;}"
  printf '%s' "${s}"
}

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
  val="$(get_env "${var}")"
  if is_placeholder "${val}"; then
    echo "Missing or placeholder required variable ${var} in .env" >&2
    exit 1
  fi
done

warn_vars=(
  TMDB_API_KEY
  OMDB_API_KEY
  CLOUDINARY_CLOUD_NAME
  CLOUDINARY_UPLOAD_PRESET
)

for var in "${warn_vars[@]}"; do
  val="$(get_env "${var}")"
  if is_placeholder "${val}"; then
    echo "::warning::${var} is missing or still a placeholder in .env; the related feature will be unavailable in this build."
  fi
done

mkdir -p "${ROOT_DIR}/app" "${ROOT_DIR}/app/src/main/res/values"

FIREBASE_PROJECT_NUMBER_JSON="$(json_escape "$(get_env FIREBASE_PROJECT_NUMBER)")"
FIREBASE_PROJECT_ID_JSON="$(json_escape "$(get_env FIREBASE_PROJECT_ID)")"
FIREBASE_STORAGE_BUCKET_JSON="$(json_escape "$(get_env FIREBASE_STORAGE_BUCKET)")"
FIREBASE_APP_ID_JSON="$(json_escape "$(get_env FIREBASE_APP_ID)")"
FIREBASE_API_KEY_JSON="$(json_escape "$(get_env FIREBASE_API_KEY)")"
FIREBASE_ANDROID_OAUTH_CLIENT_ID_JSON="$(json_escape "$(get_env FIREBASE_ANDROID_OAUTH_CLIENT_ID)")"
FIREBASE_ANDROID_CERT_HASH_JSON="$(json_escape "$(get_env FIREBASE_ANDROID_CERT_HASH)")"
FIREBASE_WEB_OAUTH_CLIENT_ID_JSON="$(json_escape "$(get_env FIREBASE_WEB_OAUTH_CLIENT_ID)")"
FIRESTORE_DATABASE_ID_XML="$(xml_escape "$(get_env FIRESTORE_DATABASE_ID)")"
RECAPTCHA_SITE_KEY_XML="$(xml_escape "$(get_env RECAPTCHA_SITE_KEY)")"

cat > "${ROOT_DIR}/app/google-services.json" <<EOF
{
  "project_info": {
    "project_number": "${FIREBASE_PROJECT_NUMBER_JSON}",
    "project_id": "${FIREBASE_PROJECT_ID_JSON}",
    "storage_bucket": "${FIREBASE_STORAGE_BUCKET_JSON}"
  },
  "client": [
    {
      "client_info": {
        "mobilesdk_app_id": "${FIREBASE_APP_ID_JSON}",
        "android_client_info": {
          "package_name": "com.aistudio.monolog.kqvmtx"
        }
      },
      "oauth_client": [
        {
          "client_id": "${FIREBASE_ANDROID_OAUTH_CLIENT_ID_JSON}",
          "client_type": 1,
          "android_info": {
            "package_name": "com.aistudio.monolog.kqvmtx",
            "certificate_hash": "${FIREBASE_ANDROID_CERT_HASH_JSON}"
          }
        },
        {
          "client_id": "${FIREBASE_WEB_OAUTH_CLIENT_ID_JSON}",
          "client_type": 3
        }
      ],
      "api_key": [
        {
          "current_key": "${FIREBASE_API_KEY_JSON}"
        }
      ],
      "services": {
        "appinvite_service": {
          "other_platform_oauth_client": [
            {
              "client_id": "${FIREBASE_WEB_OAUTH_CLIENT_ID_JSON}",
              "client_type": 3
            }
          ]
        }
      }
    }
  ],
  "configuration_version": "1"
}
EOF

cat > "${ROOT_DIR}/app/src/main/res/values/firebase_applet_config.xml" <<EOF
<?xml version="1.0" encoding="utf-8" standalone="no"?>
<resources>
    <string name="firestore_database_id" translatable="false">${FIRESTORE_DATABASE_ID_XML}</string>
    <string name="recaptcha_site_key" translatable="false">${RECAPTCHA_SITE_KEY_XML}</string>
</resources>
EOF

echo "Generated app/google-services.json and app/src/main/res/values/firebase_applet_config.xml from .env"
