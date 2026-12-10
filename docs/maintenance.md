# KaamSetu Operations & Maintenance Runbook

This runbook covers day-to-day maintenance for the KaamSetu backend and MySQL database (`scripts/deploy/`, `scripts/backup.sh`, `scripts/restore.sh`, and `/api/admin/**`).

---

## 1. Deploying Updates

Production runs via Docker Compose ([docker-compose.yml](file:///c:/Users/gulbh/KaamSetu/scripts/deploy/docker-compose.yml)): `mysql:8.0` (internal network only), `backend` (`SPRING_PROFILES_ACTIVE=prod`), and `caddy:2-alpine` (ports `80`/`443` automatic HTTPS).

1. SSH onto the server into the repository directory.
2. Confirm `scripts/deploy/.env` exists (copied from [scripts/deploy/.env.example](file:///c:/Users/gulbh/KaamSetu/scripts/deploy/.env.example)).
3. Pull and rebuild:
   ```bash
   ./scripts/deploy/deploy.sh
   ```
   `deploy.sh` runs `git pull --ff-only`, executes `docker compose up -d --build`, and waits up to 60 seconds for `http://localhost:8080/api/health` inside the backend container.
4. **Database migrations (Flyway):** Flyway runs automatically on startup with `spring.jpa.hibernate.ddl-auto: validate` ([application-prod.yml](file:///c:/Users/gulbh/KaamSetu/backend/src/main/resources/application-prod.yml)). Never edit an already-applied migration (`V1__init.sql`, `V2__add_deleted_at.sql`); always add a new `V3__...sql` file for schema changes.

---

## 2. Database Backups & Restores

### Take a backup
Run [scripts/backup.sh](file:///c:/Users/gulbh/KaamSetu/scripts/backup.sh) from the repo root:
```bash
./scripts/backup.sh
```
- Reads `DB_NAME`, `DB_USER`, `DB_PASSWORD` (and optional `DB_HOST`, `DB_PORT`, `BACKUP_DIR`) from environment variables or automatically from `scripts/deploy/.env`.
- Auto-detects a running Docker `mysql` container (or falls back to local `mysqldump`).
- Preserves Marathi/UTF-8 text (`--default-character-set=utf8mb4 --single-transaction --routines --triggers`), passes the password via `MYSQL_PWD` (not CLI flags), writes `backups/kaamsetu_YYYY-MM-DD_HH-MM-SS.sql.gz`, and deletes dumps older than 14 days.

### Nightly `cron` schedule
Run daily at 2:00 AM on the server:
```cron
0 2 * * * cd /opt/kaamsetu && ./scripts/backup.sh >> /var/log/kaamsetu-backup.log 2>&1
```

### Verify or restore a backup
Always test into a separate empty database first:
```bash
docker compose -f scripts/deploy/docker-compose.yml exec -T mysql \
  mysql -u root -p"$MYSQL_ROOT_PASSWORD" -e \
  "CREATE DATABASE IF NOT EXISTS kaamsetu_restore_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

DB_NAME=kaamsetu_restore_test ./scripts/restore.sh backups/kaamsetu_<timestamp>.sql.gz
```
To restore the live database, run [scripts/restore.sh](file:///c:/Users/gulbh/KaamSetu/scripts/restore.sh) without overriding `DB_NAME` and type `YES` when prompted (or pass `--yes` in automated recovery).

---

## 3. Rotating Secrets

All production secrets live only in `scripts/deploy/.env` on the server (git-ignored).

- **`JWT_SECRET`:** Must be at least 32 UTF-8 bytes (`JwtService.init()` refuses startup otherwise).
  1. Generate a new secret (`openssl rand -hex 32`).
  2. Update `JWT_SECRET` in `scripts/deploy/.env` and recreate the backend container:
     ```bash
     cd scripts/deploy && docker compose up -d --force-recreate backend
     ```
  3. All existing JWT tokens become invalid immediately; mobile users simply log in again.
- **`DB_PASSWORD`:**
  1. Update the MySQL user password inside the `mysql` container (`ALTER USER ... IDENTIFIED BY '...'`).
  2. Update `DB_PASSWORD` in `scripts/deploy/.env` and run `docker compose up -d --force-recreate backend`.
- **`ADMIN_PASSWORD` (initial bootstrap only):** Update via `POST /api/auth/change-password` while logged in as the admin. Changing `ADMIN_PASSWORD` in `.env` has no effect once an `ADMIN` account already exists in `users`.

---

## 4. Resetting a Forgotten User Password

1. Sign in as `ADMIN` (`POST /api/auth/login`) to obtain a Bearer token.
2. Find the user's `id` by phone or name:
   ```bash
   curl -H "Authorization: Bearer <admin-token>" \
     "https://<DOMAIN>/api/admin/users?q=9876543210"
   ```
3. Issue a one-time temporary password:
   ```bash
   curl -X POST -H "Authorization: Bearer <admin-token>" \
     "https://<DOMAIN>/api/admin/users/<id>/reset-password"
   ```
   Response: `{"temporaryPassword":"..."}` (12 random characters, BCrypt-hashed, never logged, `mustChangePassword = true`).
4. Share the temporary password directly with the user and instruct them to change it after logging in (`POST /api/auth/change-password`). Note: `ADMIN` passwords cannot be reset via this endpoint (`403 FORBIDDEN`).

---

## 5. Bootstrapping an Admin Account

Public registration (`POST /api/auth/register`) rejects `ADMIN` (`400 VALIDATION_FAILED`). On startup, `AdminBootstrap` creates **one** initial `ADMIN` account only if:
1. No user with `role = ADMIN` exists yet in `users`, and
2. `ADMIN_PHONE` and `ADMIN_PASSWORD` are non-blank in environment configuration.

The bootstrapped account starts with `mustChangePassword = true`. Log in immediately and call `POST /api/auth/change-password` to set a permanent password.

---

## 6. Monitoring `/api/health` & Container Logs

- **External health check:**
  ```bash
  curl -fsS https://<DOMAIN>/api/health
  ```
  Expected response (`200 OK`): `{"status":"OK","minAppVersion":"1.0.0"}`.
- **Inspect container status and logs:**
  ```bash
  cd scripts/deploy
  docker compose ps
  docker compose logs -n 100 -f backend caddy mysql
  ```
- **Automatic Docker healthchecks:** Both `mysql` (`mysqladmin ping`) and `backend` (`wget http://localhost:8080/api/health`) report health state to Docker Compose.

---

## 7. Shutting Down & Deleting Data After the Pilot Ends

1. **Individual user self-deletion:** Signed-in users can call `DELETE /api/users/me` anytime to anonymise PII (`name`, `phone`, `email`, `village`, `skills`, `expectedWage`, coordinates, password hash) and block future token/login use.
2. **Full pilot shutdown & data wipe:**
   ```bash
   cd scripts/deploy
   docker compose down -v
   ```
   `-v` removes `mysql_data`, `caddy_data`, and `caddy_config` Docker volumes permanently.
3. Delete any remaining backup archives and server env secrets:
   ```bash
   rm -rf /opt/kaamsetu/backups /opt/kaamsetu/scripts/deploy/.env
   ```
