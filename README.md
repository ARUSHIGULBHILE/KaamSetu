# KaamSetu

Android app (Flutter) connecting farmers, employers and workers.
Backend: Spring Boot + MySQL.

## Team and responsibilities

- Arushi: Backend auth, security, user, admin, common, migrations and scripts.
- Simran: Backend jobs, applications, reviews, reports and Postman.
- Purva: Mobile core, shared, localization, auth, profile and worker features.
- Gayatri: Mobile employer features and design.

## Project structure

- backend/ : Java Spring Boot backend
- mobile/ : Flutter Android application
- design/ : Wireframes and user testing
- postman/ : API testing collection
- scripts/ : Setup and maintenance scripts
- docs/ : Project documentation

## Setup

### 1. Prerequisites

- **JDK 17+** (Java 17 or Java 21; set `JAVA_HOME` if multiple JDKs are installed)
- **MySQL 8** (running locally with `mysql` CLI or MySQL Workbench)
- **Postman** (optional, for testing endpoints with the `postman/` collection)

### 2. Create the database

Run [scripts/create-database.sql](scripts/create-database.sql) once against your local MySQL server to create the `kaamsetu` database (`utf8mb4` / `utf8mb4_unicode_ci`):

```bash
mysql -u root -p < scripts/create-database.sql
```

### 3. Configure local secrets (`application-local.yml`)

Copy [backend/src/main/resources/application-local.example.yml](backend/src/main/resources/application-local.example.yml) to `backend/src/main/resources/application-local.yml` (this file is git-ignored; never commit real passwords or secrets):

- **Windows (PowerShell):**
  ```powershell
  Copy-Item backend\src\main\resources\application-local.example.yml backend\src\main\resources\application-local.yml
  ```
- **Linux / macOS / Git Bash:**
  ```bash
  cp backend/src/main/resources/application-local.example.yml backend/src/main/resources/application-local.yml
  ```

Edit `backend/src/main/resources/application-local.yml` and fill in:
- `spring.datasource.url`: keep `jdbc:mysql://localhost:3306/kaamsetu?...` (or update port/host if needed)
- `spring.datasource.username` and `spring.datasource.password`: your local MySQL username and password
- `app.jwt.secret`: a dummy local secret of **at least 32 characters** (corresponding to `JWT_SECRET` in production)

### 4. Start the backend

- **Windows:**
  ```powershell
  .\scripts\run-backend.bat
  ```
- **Linux / macOS / Git Bash:**
  ```bash
  ./scripts/run-backend.sh
  ```

Both scripts change into `backend/` and run the Maven wrapper (`mvnw.cmd` / `./mvnw`) with the `local` profile (`-Dspring-boot.run.profiles=local`). Flyway applies database migrations automatically on startup.

### 5. Verify it works

```bash
curl http://localhost:8080/api/health
```

Expected response:

```json
{"status":"OK","minAppVersion":"1.0.0"}
```

### 6. For mobile developers (Flutter / Android)

- **Android emulator:** Reach your laptop's backend at `http://10.0.2.2:8080`.
- **Real Android phone:** Use your laptop's Wi-Fi IP address (`http://<laptop-ip>:8080`) on the **same Wi-Fi network**. If college/campus Wi-Fi blocks device-to-device traffic, connect both laptop and phone to a phone mobile hotspot.
- **Windows Firewall:** Windows may ask to allow Java (`OpenJDK`) through the firewall on first launch—allow it on Private networks so the phone can reach port `8080`.
- **Cleartext HTTP:** Android debug builds require a cleartext HTTP exception (for example `android:usesCleartextTraffic="true"` or a debug `network_security_config.xml`) to call `http://` locally.

### 7. Troubleshooting

- **Port `8080` already in use:** Find and stop the conflicting process (`netstat -ano | findstr :8080` on Windows, `lsof -i :8080` on Linux/macOS), or run on another port via `PORT`:
  - PowerShell: `$env:PORT='8081'; .\scripts\run-backend.bat`
  - Linux/macOS/Git Bash: `PORT=8081 ./scripts/run-backend.sh`
- **Wrong DB password (`Access denied for user`):** Verify `spring.datasource.username` and `spring.datasource.password` in `backend/src/main/resources/application-local.yml` and confirm the `kaamsetu` database exists.
- **Flyway migration error:** Never edit an already-applied `V1__init.sql`. Check the error message and `flyway_schema_history`; if local setup failed on an empty/broken schema, fix the underlying MySQL/config issue (or recreate your local `kaamsetu` database via `scripts/create-database.sql` if only local dev data exists).
- **`401 Unauthorized` on everything:** Protected routes require `Authorization: Bearer <token>` from `POST /api/auth/login` or `POST /api/auth/register`. Only `/api/health`, `/api/auth/register`, and `/api/auth/login` are public without a token. If `/api/health` returns `401`, check that `SecurityConfig` is active in the running build.

## Docker & Server Deployment

Use [scripts/deploy/](scripts/deploy/) to run MySQL 8, the Spring Boot backend (`prod` profile), and Caddy 2 (automatic HTTPS reverse proxy) in Docker Compose:

1. Ensure DNS for your domain (`DOMAIN`) points to your server with ports `80` and `443` open. MySQL (`3306`) stays on the internal Docker network only and is not exposed publicly.
2. Copy [scripts/deploy/.env.example](scripts/deploy/.env.example) to `scripts/deploy/.env` (git-ignored) and fill in real values for `DOMAIN`, `MYSQL_ROOT_PASSWORD`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, a 32+ byte `JWT_SECRET`, `ADMIN_PHONE`, and `ADMIN_PASSWORD`.
3. On the server, deploy or update with:
   ```bash
   chmod +x scripts/deploy/deploy.sh
   ./scripts/deploy/deploy.sh
   ```
   (Or run `cd scripts/deploy && docker compose up -d --build`.)
4. Verify the HTTPS endpoint:
   ```bash
   curl https://<your-domain>/api/health
   ```
   After the initial `ADMIN` account is created, sign in and call `POST /api/auth/change-password` to clear `mustChangePassword`.

## Database Backup & Restore

Use [scripts/backup.sh](scripts/backup.sh) and [scripts/restore.sh](scripts/restore.sh) to back up and restore MySQL data safely (`utf8mb4` preserved, no passwords passed on the command line). Both scripts load credentials from environment variables (`DB_NAME`, `DB_USER`, `DB_PASSWORD`, optional `DB_HOST`, `DB_PORT`, `BACKUP_DIR`) or automatically from `scripts/deploy/.env` when present, and auto-detect Docker Compose vs. local MySQL.

- **Create a backup** (writes `backups/kaamsetu_YYYY-MM-DD_HH-MM-SS.sql.gz` and prunes dumps older than 14 days):
  ```bash
  chmod +x scripts/backup.sh scripts/restore.sh
  ./scripts/backup.sh
  ```
- **Test restoring into a separate empty database** (recommended before trusting any backup):
  ```bash
  mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS kaamsetu_restore_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
  DB_NAME=kaamsetu_restore_test ./scripts/restore.sh backups/kaamsetu_<timestamp>.sql.gz
  ```
  Type `YES` when prompted (or pass `--yes` for non-interactive automation).
- **Nightly cron example (2:00 AM daily on the server):**
  ```cron
  0 2 * * * cd /opt/kaamsetu && ./scripts/backup.sh >> /var/log/kaamsetu-backup.log 2>&1
  ```


