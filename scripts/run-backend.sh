#!/usr/bin/env bash
set -euo pipefail

# Start the KaamSetu backend using the local Spring profile.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR/../backend"

if [[ ! -f "src/main/resources/application-local.yml" && -z "${DB_URL:-}" ]]; then
  echo "[WARN] backend/src/main/resources/application-local.yml not found and DB_URL is not set."
  echo "Copy application-local.example.yml to application-local.yml first."
fi

./mvnw spring-boot:run -Dspring-boot.run.profiles=local
