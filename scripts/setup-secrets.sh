#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ROOT_DIR}/.env"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Copy .env.example to .env and fill in your credentials first." >&2
  exit 1
fi

set -a
# shellcheck source=/dev/null
source "${ENV_FILE}"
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

cat > "${ROOT_DIR}/app/google-services.json" <<EOF
{
  "project_info": {
    "project_number": "${FIREBASE_PROJECT_NUMBER}",
    "project_id": "${FIREBASE_PROJECT_ID}",
    "storage_bucket": "${FIREBASE_STORAGE_BUCKET}"
  },
  "client": [
    {
      "client_info": {
        "mobilesdk_app_id": "${FIREBASE_APP_ID}",
        "android_client_info": {
          "package_name": "com.aistudio.monolog.kqvmtx"
        }
      },
      "oauth_client": [
        {
          "client_id": "${FIREBASE_ANDROID_OAUTH_CLIENT_ID}",
          "client_type": 1,
          "android_info": {
            "package_name": "com.aistudio.monolog.kqvmtx",
            "certificate_hash": "${FIREBASE_ANDROID_CERT_HASH}"
          }
        },
        {
          "client_id": "${FIREBASE_WEB_OAUTH_CLIENT_ID}",
          "client_type": 3
        }
      ],
      "api_key": [
        {
          "current_key": "${FIREBASE_API_KEY}"
        }
      ],
      "services": {
        "appinvite_service": {
          "other_platform_oauth_client": [
            {
              "client_id": "${FIREBASE_WEB_OAUTH_CLIENT_ID}",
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
    <string name="firestore_database_id" translatable="false">${FIRESTORE_DATABASE_ID}</string>
    <string name="recaptcha_site_key" translatable="false">${RECAPTCHA_SITE_KEY}</string>
</resources>
EOF

echo "Generated app/google-services.json and app/src/main/res/values/firebase_applet_config.xml from .env"
