#!/usr/bin/env bash
set -euo pipefail

# Pull latest code, rebuild/restart containers, and wait for backend health.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"

if [[ ! -f "$SCRIPT_DIR/.env" ]]; then
  echo "[ERROR] Missing $SCRIPT_DIR/.env. Copy .env.example to .env and fill in secrets first."
  exit 1
fi

cd "$REPO_ROOT"
git pull --ff-only

cd "$SCRIPT_DIR"
docker compose up -d --build

echo "Waiting for backend /api/health..."
for _ in $(seq 1 30); do
  if docker compose exec -T backend wget -q -O /dev/null http://localhost:8080/api/health 2>/dev/null; then
    echo "KaamSetu backend is healthy."
    exit 0
  fi
  sleep 2
done

echo "[ERROR] Backend did not become healthy in time. Check: docker compose logs backend"
exit 1
