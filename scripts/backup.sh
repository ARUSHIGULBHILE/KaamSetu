#!/usr/bin/env bash
set -euo pipefail

# Back up the KaamSetu MySQL database (UTF-8/Marathi safe) and prune backups older than 14 days.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="$SCRIPT_DIR/deploy/docker-compose.yml"
ENV_FILE="$SCRIPT_DIR/deploy/.env"

load_deploy_env() {
  if [[ ! -f "$ENV_FILE" ]]; then
    return
  fi
  while IFS='=' read -r raw_key raw_val; do
    [[ -z "${raw_key// }" || "$raw_key" =~ ^[[:space:]]*# ]] && continue
    local key="${raw_key//[[:space:]]/}"
    local val="${raw_val%$'\r'}"
    # Strip matching outer quotes if present.
    val="${val#\"}"
    val="${val%\"}"
    val="${val#\'}"
    val="${val%\'}"
    if [[ -z "${!key+x}" ]]; then
      export "$key=$val"
    fi
  done < "$ENV_FILE"
}

load_deploy_env

DB_NAME="${DB_NAME:-}"
DB_USER="${DB_USER:-}"
DB_PASSWORD="${DB_PASSWORD:-}"
DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
BACKUP_DIR="${BACKUP_DIR:-./backups}"

if [[ -z "$DB_NAME" || -z "$DB_USER" || -z "$DB_PASSWORD" ]]; then
  echo "[ERROR] DB_NAME, DB_USER, and DB_PASSWORD must be set (via env vars or $ENV_FILE)." >&2
  exit 1
fi

mkdir -p "$BACKUP_DIR"

TIMESTAMP="$(date +%Y-%m-%d_%H-%M-%S)"
OUTPUT_FILE="$BACKUP_DIR/kaamsetu_${TIMESTAMP}.sql.gz"
TMP_FILE="${OUTPUT_FILE}.tmp"
trap 'rm -f "$TMP_FILE"' EXIT

is_docker_mysql_running() {
  command -v docker >/dev/null 2>&1 \
    && [[ -f "$COMPOSE_FILE" ]] \
    && [[ -n "$(docker compose -f "$COMPOSE_FILE" ps --status running -q mysql 2>/dev/null || true)" ]]
}

if is_docker_mysql_running; then
  echo "Backing up '$DB_NAME' from Docker Compose service 'mysql'..."
  docker compose -f "$COMPOSE_FILE" exec -T -e MYSQL_PWD="$DB_PASSWORD" mysql \
    mysqldump -u "$DB_USER" \
    --single-transaction --routines --triggers --no-tablespaces \
    --default-character-set=utf8mb4 "$DB_NAME" \
    | gzip -c > "$TMP_FILE"
elif command -v mysqldump >/dev/null 2>&1; then
  echo "Backing up '$DB_NAME' from MySQL at $DB_HOST:$DB_PORT..."
  MYSQL_PWD="$DB_PASSWORD" mysqldump -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" \
    --single-transaction --routines --triggers --no-tablespaces \
    --default-character-set=utf8mb4 "$DB_NAME" \
    | gzip -c > "$TMP_FILE"
else
  echo "[ERROR] Neither a running Docker 'mysql' service nor local 'mysqldump' was found." >&2
  exit 1
fi

mv "$TMP_FILE" "$OUTPUT_FILE"
echo "Backup written: $OUTPUT_FILE"

# Keep disk usage bounded by removing backups older than 14 days.
find "$BACKUP_DIR" -maxdepth 1 -type f -name 'kaamsetu_*.sql.gz' -mtime +14 -delete
echo "Pruned backups older than 14 days in $BACKUP_DIR."
