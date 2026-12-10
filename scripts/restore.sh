#!/usr/bin/env bash
set -euo pipefail

# Restore a .sql or .sql.gz backup into the configured KaamSetu MySQL database.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="$SCRIPT_DIR/deploy/docker-compose.yml"
ENV_FILE="$SCRIPT_DIR/deploy/.env"

AUTO_YES=false
BACKUP_FILE=""

for arg in "$@"; do
  case "$arg" in
    --yes)
      AUTO_YES=true
      ;;
    -h|--help)
      echo "Usage: $0 <backup-file.sql|backup-file.sql.gz> [--yes]"
      exit 0
      ;;
    *)
      if [[ -z "$BACKUP_FILE" ]]; then
        BACKUP_FILE="$arg"
      else
        echo "[ERROR] Unexpected argument: $arg" >&2
        exit 1
      fi
      ;;
  esac
done

if [[ -z "$BACKUP_FILE" ]]; then
  echo "Usage: $0 <backup-file.sql|backup-file.sql.gz> [--yes]" >&2
  exit 1
fi

if [[ ! -f "$BACKUP_FILE" || ! -s "$BACKUP_FILE" ]]; then
  echo "[ERROR] Backup file does not exist or is empty: $BACKUP_FILE" >&2
  exit 1
fi

load_deploy_env() {
  if [[ ! -f "$ENV_FILE" ]]; then
    return
  fi
  while IFS='=' read -r raw_key raw_val; do
    [[ -z "${raw_key// }" || "$raw_key" =~ ^[[:space:]]*# ]] && continue
    local key="${raw_key//[[:space:]]/}"
    local val="${raw_val%$'\r'}"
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

if [[ -z "$DB_NAME" || -z "$DB_USER" || -z "$DB_PASSWORD" ]]; then
  echo "[ERROR] DB_NAME, DB_USER, and DB_PASSWORD must be set (via env vars or $ENV_FILE)." >&2
  exit 1
fi

if [[ "$AUTO_YES" != true ]]; then
  echo "WARNING: This will overwrite database '$DB_NAME' using '$BACKUP_FILE'."
  read -r -p "Type YES to overwrite database $DB_NAME: " CONFIRM
  if [[ "$CONFIRM" != "YES" ]]; then
    echo "Restore cancelled."
    exit 1
  fi
fi

stream_backup() {
  if [[ "$BACKUP_FILE" == *.gz ]]; then
    gzip -dc "$BACKUP_FILE"
  else
    cat "$BACKUP_FILE"
  fi
}

is_docker_mysql_running() {
  command -v docker >/dev/null 2>&1 \
    && [[ -f "$COMPOSE_FILE" ]] \
    && [[ -n "$(docker compose -f "$COMPOSE_FILE" ps --status running -q mysql 2>/dev/null || true)" ]]
}

if is_docker_mysql_running; then
  echo "Restoring '$BACKUP_FILE' into '$DB_NAME' via Docker Compose service 'mysql'..."
  stream_backup | docker compose -f "$COMPOSE_FILE" exec -T -e MYSQL_PWD="$DB_PASSWORD" mysql \
    mysql -u "$DB_USER" --default-character-set=utf8mb4 "$DB_NAME"
elif command -v mysql >/dev/null 2>&1; then
  echo "Restoring '$BACKUP_FILE' into '$DB_NAME' at $DB_HOST:$DB_PORT..."
  stream_backup | MYSQL_PWD="$DB_PASSWORD" mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" \
    --default-character-set=utf8mb4 "$DB_NAME"
else
  echo "[ERROR] Neither a running Docker 'mysql' service nor local 'mysql' client was found." >&2
  exit 1
fi

echo "Restore completed into database '$DB_NAME'."
