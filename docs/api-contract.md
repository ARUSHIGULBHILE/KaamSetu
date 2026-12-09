# KaamSetu API Contract (V1)

> **Single source of truth** for routes, JSON shapes, error format, error codes, business rules, and status/enum values.
> Cross-checked against `backend/src/main/resources/db/migration/V1__init.sql` and `backend/src/main/java/com/kaamsetu/common/ErrorCode.java`.

---

## 1. Base Rules

- **Base URLs:**
  - Local development (laptop / physical device on same LAN): `http://<laptop-address>:8080`
  - Android emulator: `http://10.0.2.2:8080`
  - Staging / production: `https://<your-host-address>` (HTTPS only)
- **Route prefix:** All endpoints are under `/api`.
- **Content type:** JSON only (`Content-Type: application/json`, `Accept: application/json`).
- **Authentication:** `Authorization: Bearer <token>` header is required on **all routes except**:
  - `GET /api/health`
  - `POST /api/auth/register`
  - `POST /api/auth/login`
- **Identity & ownership:** Never trust `userId`, `employerId`, `workerId`, `reviewerId`, `reporterId`, or `role` from a request body. The backend reads user ID and role from the verified JWT (`CurrentUser`) and checks record ownership on every `/{id}` route.
- **Dates & datetimes:** ISO 8601 format:
  - Dates (`jobDate`): `YYYY-MM-DD` (e.g. `"2026-12-15"`)
  - Datetimes (`createdAt`, `appliedAt`): ISO 8601 timestamp (e.g. `"2026-12-09T10:30:00"`)
- **Currency / wages:** Whole-number Indian Rupees (`INT` in MySQL, JSON integer, e.g. `500`, strictly `> 0` for jobs).
- **Pagination:** List endpoints use `?page=0&size=20` (zero-based page index, default page size `20`) and return Spring Data's standard `Page` JSON shape: `{"content": [...], "number": 0, "size": 20, "totalElements": 0, "totalPages": 0}`.

---

## 2. Error Format and Error Codes

Every error returns an appropriate HTTP status code and the following JSON body:

```json
{
  "error": {
    "code": "JOB_FULL",
    "message": "No remaining worker slots for this job"
  }
}
```

Stack traces and internal Java class names are never returned to the client.

### Error Codes (`ErrorCode.java`)

| Code | HTTP Status | When Returned |
|---|---:|---|
| `VALIDATION_FAILED` | `400` | Invalid request fields, missing required fields, bad phone/password format, `ADMIN` or unknown role on registration, `ageConfirmed` false, invalid rating/coordinates/wage |
| `INVALID_INVITE` | `400` | `inviteCode` is missing/blank, does not exist, is expired, or has reached `max_uses` |
| `CONSENT_REQUIRED` | `400` | Missing or blank `consentVersion` during registration |
| `UNAUTHORIZED` | `401` | Missing, malformed, expired, or invalid JWT, or wrong phone/password on login |
| `FORBIDDEN` | `403` | Authenticated user lacks required role or does not own the target resource (or admin attempting to block self/another admin) |
| `USER_BLOCKED` | `403` | Account has `is_blocked = true` (returned on login and on any request using a previously issued token) |
| `NOT_FOUND` | `404` | Requested user, job, application, report, or deleted user profile does not exist |
| `PHONE_TAKEN` | `409` | Phone number is already registered (`users.phone` unique across all roles) |
| `ALREADY_APPLIED` | `409` | Worker has already applied to this job (including previously `WITHDRAWN` applications in V1) |
| `JOB_FULL` | `409` | Accepting an application would exceed `jobs.workers_required` |
| `INVALID_STATE` | `409` | Action not allowed in current state (e.g. applying to `ASSIGNED` job, editing non-`OPEN` job, completing job with `0` `ACCEPTED` applications, reviewing before `COMPLETED`, rejecting an already `ACCEPTED` application) |
| `INTERNAL_ERROR` | `500` | Fallback code emitted by `GlobalExceptionHandler` for unexpected server errors (generic message only) |

---

## 3. Endpoint Table

### Public & Auth

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `GET /api/health` | Anyone (no token) | — | `200 OK`: `{"status": "OK", "minAppVersion": "1.0.0"}` |
| `POST /api/auth/register` | Anyone (no token) | `{"name": "Ramesh Patil", "phone": "9876543210", "password": "secret123", "role": "WORKER", "district": "Pune", "taluka": "Baramati", "village": "Malegaon", "inviteCode": "PILOT-TEST", "consentVersion": "v1.0", "ageConfirmed": true}` *(required `inviteCode`)* | `201 Created`: `{"token": "<jwt>", "user": { ...User (self)... }}` |
| `POST /api/auth/login` | Anyone (no token) | `{"phone": "9876543210", "password": "secret123"}` | `200 OK`: `{"token": "<jwt>", "user": { ...User (self)... }}` |
| `POST /api/auth/change-password` | Logged in (`WORKER`, `EMPLOYER`, `ADMIN`) | `{"oldPassword": "tempPassword1", "newPassword": "newSecret123"}` | `200 OK`: `{"status": "OK"}` *(sets `must_change_password = false`)* |

### Users

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `GET /api/users/me` | Logged in | — | `200 OK`: `{ ...User (self)... }` |
| `PUT /api/users/me` | Logged in | `{"name": "Ramesh Patil", "email": "ramesh@example.com", "district": "Pune", "taluka": "Baramati", "village": "Malegaon", "skills": ["HARVESTING", "SOWING"], "expectedWage": 600, "isAvailable": true, "preferredLanguage": "mr", "latitude": 18.151200, "longitude": 74.576700}` | `200 OK`: `{ ...User (self)... }` |
| `DELETE /api/users/me` | Logged in | — | `200 OK`: `{"status": "OK"}` *(anonymises user and sets `is_blocked = true`)* |
| `GET /api/users/{id}` | Logged in | Path: `id` | `200 OK`: `{ ...User (public profile; omits phone, email, latitude, longitude)... }` |

### Jobs

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `POST /api/jobs` | `EMPLOYER` | `{"title": "Sugarcane Harvesting", "description": "Need workers for 3-acre plot", "category": "HARVESTING", "wage": 550, "wageType": "PER_DAY", "district": "Pune", "taluka": "Baramati", "village": "Malegaon", "latitude": 18.151200, "longitude": 74.576700, "jobDate": "2026-12-20", "workersRequired": 4}` *(`latitude`, `longitude` optional nullable)* | `201 Created`: `{ ...Job... }` |
| `GET /api/jobs` | `WORKER` | Query: `?category=HARVESTING&district=Pune&taluka=Baramati&dateFrom=2026-12-10&minWage=400&q=sugarcane&page=0&size=20` *(all filters optional)* | `200 OK`: `Page<Job>` (`OPEN` only, `job_date >= today`) |
| `GET /api/jobs/mine` | `EMPLOYER` | Query: `?page=0&size=20` | `200 OK`: `Page<Job>` (own jobs, all statuses) |
| `GET /api/jobs/{id}` | Logged in | Path: `id` | `200 OK`: `{ ...Job... }` |
| `PUT /api/jobs/{id}` | Job owner (`EMPLOYER`) | Same fields as `POST /api/jobs` *(`latitude`, `longitude` optional nullable; only allowed while `status == OPEN`)* | `200 OK`: `{ ...Job... }` |
| `POST /api/jobs/{id}/cancel` | Job owner (`EMPLOYER`) | — *(empty body; allowed when `OPEN` or `ASSIGNED`)* | `200 OK`: `{ ...Job with status: "CANCELLED"... }` |
| `POST /api/jobs/{id}/complete` | Job owner (`EMPLOYER`) | — *(empty body; requires `>= 1` `ACCEPTED` application)* | `200 OK`: `{ ...Job with status: "COMPLETED"... }` |

### Applications

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `POST /api/jobs/{id}/applications` | `WORKER` | — *(empty body)* | `201 Created`: `{ ...Application... }` |
| `GET /api/jobs/{id}/applications` | Job owner (`EMPLOYER`) | Query: `?page=0&size=20` | `200 OK`: `Page<Application>` *(worker `phone` included only when `status == ACCEPTED`)* |
| `GET /api/applications/mine` | `WORKER` | Query: `?page=0&size=20` | `200 OK`: `Page<Application>` with `JobSummary` *(employer `phone` included only when `status == ACCEPTED`)* |
| `PUT /api/applications/{id}/status` | Job owner (`EMPLOYER`) | `{"status": "ACCEPTED"}` *(or `"REJECTED"`)* | `200 OK`: `{ ...Application... }` |
| `POST /api/applications/{id}/withdraw` | Application owner (`WORKER`) | — *(empty body; allowed from `PENDING` or `ACCEPTED`)* | `200 OK`: `{ ...Application with status: "WITHDRAWN"... }` |

### Reviews & Reports

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `POST /api/reviews` | Logged in (`EMPLOYER` or accepted `WORKER` of that `COMPLETED` job) | `{"jobId": 12, "reviewedUserId": 7, "rating": 5, "comment": "Punctual and hardworking"}` | `201 Created`: `{ ...Review... }` |
| `GET /api/users/{id}/reviews` | Logged in | Path: `id`; Query: `?page=0&size=20` | `200 OK`: `Page<Review>` received by user `{id}` |
| `POST /api/reports` | Logged in | `{"targetType": "JOB", "targetId": 12, "reason": "Misleading wage information"}` | `201 Created`: `{ ...Report... }` |

### Admin

| Method & Path | Who May Call | Request Example / Query Params | Response Example |
|---|---|---|---|
| `GET /api/admin/users` | `ADMIN` | Query: `?page=0&size=20` *(optional filters e.g. `role`, `blocked`, `q`)* | `200 OK`: `Page<User>` |
| `GET /api/admin/jobs` | `ADMIN` | Query: `?page=0&size=20&status=OPEN` *(`status` optional)* | `200 OK`: `Page<Job>` |
| `GET /api/admin/reports` | `ADMIN` | Query: `?page=0&size=20&status=OPEN` *(`status` optional)* | `200 OK`: `Page<Report>` |
| `GET /api/admin/stats` | `ADMIN` | — | `200 OK`: `{"workers": 0, "employers": 0, "jobs": 0, "applications": 0, "acceptedApplications": 0, "completedJobs": 0}` *(excludes `is_test = true`)* |
| `PUT /api/admin/users/{id}/block` | `ADMIN` | — *(cannot block self or another `ADMIN`)* | `200 OK`: `{ ...User... }` |
| `PUT /api/admin/users/{id}/unblock` | `ADMIN` | — | `200 OK`: `{ ...User... }` |
| `POST /api/admin/users/{id}/reset-password` | `ADMIN` | — | `200 OK`: `{"temporaryPassword": "..."}` *(sets `must_change_password = true`; never logged)* |
| `POST /api/admin/jobs/{id}/remove` | `ADMIN` | — | `200 OK`: `{ ...Job with status: "CANCELLED"... }` *(sets `jobs.status = 'CANCELLED'` to hide from worker search while keeping history)* |
| `PUT /api/admin/reports/{id}/resolve` | `ADMIN` | — | `200 OK`: `{ ...Report with status: "RESOLVED"... }` |

---

## 4. Business and Security Rules

### Authentication, Registration, and Blocking
- **Role lock-down on registration:** `POST /api/auth/register` accepts only `WORKER` or `EMPLOYER`. Submitting `ADMIN` or any unknown value returns `VALIDATION_FAILED` (`400`). Admin accounts cannot be self-registered.
- **Phone uniqueness:** `users.phone` is unique across all roles (`PHONE_TAKEN`, `409`).
- **Consent & age:** `consentVersion` is required (`CONSENT_REQUIRED`, `400` if missing/blank). `ageConfirmed` must be `true` (`VALIDATION_FAILED`, `400`). `consent_accepted_at` is recorded server-side on registration.
- **Invite codes (`invite_codes`):** `inviteCode` is **required** on `POST /api/auth/register`. It must exist, not be expired (`expires_at IS NULL OR expires_at > NOW()`), and have `used_count < max_uses`; if missing/blank, non-existent, expired, or used up, return `INVALID_INVITE` (`400`). Increment `used_count` atomically in the same transaction as user creation.
- **Login & generic failure:** Wrong phone or wrong password returns the same generic `UNAUTHORIZED` (`401`) message so callers cannot enumerate existing accounts.
- **Blocked users:** A user with `is_blocked = true` receives `USER_BLOCKED` (`403`) on `POST /api/auth/login` **and** on any authenticated request using a previously valid JWT (checked against the database on every request).
- **Password handling:** Passwords are BCrypt-hashed (`password_hash`) and never returned in any response or log. `POST /api/auth/change-password` sets `must_change_password = false` and returns `{"status": "OK"}`. `POST /api/admin/users/{id}/reset-password` stores a BCrypt hash of a newly generated temporary password, sets `must_change_password = true`, and returns `{"temporaryPassword": "..."}` once.
- **Profile edits (`PUT /api/users/me`):** Only `name`, `email`, `district`, `taluka`, `village`, `skills`, `expectedWage`, `isAvailable`, `preferredLanguage`, `latitude`, and `longitude` are updatable. Clients cannot change `phone`, `role`, `isBlocked`, `isTest`, `password`, or `consent*` fields. `skills` must contain only values from the 12 job category codes (returning `[]` when empty/null in DB); `preferredLanguage` accepts only `"mr"` or `"en"` (default `"mr"`).
- **Account deletion (`DELETE /api/users/me`):** Anonymises the account rather than hard-deleting the row (preserving `jobs`/`applications`/`reviews` FK integrity with `ON DELETE RESTRICT`), sets `is_blocked = true` so old tokens immediately fail, and returns `{"status": "OK"}`.
- **Privacy on phone/email/coordinates:** `GET /api/users/{id}` (public profile) **never** returns `phone`, `email`, `latitude`, or `longitude`. Worker `phone` is visible to an employer in `GET /api/jobs/{id}/applications` only for `ACCEPTED` applications; employer `phone` is visible to a worker in `GET /api/applications/mine` only for `ACCEPTED` applications.

### Jobs & Applications Lifecycle
- **Job editing (`PUT /api/jobs/{id}`):** Owner-only, and allowed only while `status == OPEN` (otherwise `INVALID_STATE`, `409`).
- **Search visibility (`GET /api/jobs`):** Returns only `OPEN` jobs whose `job_date >= today` (past-dated jobs are hidden from search). Owners can still view, complete, or cancel past-dated jobs via `GET /api/jobs/mine`, `/complete`, or `/cancel`.
- **Applying (`POST /api/jobs/{id}/applications`):**
  - Only `WORKER` accounts may apply (`EMPLOYER` receives `FORBIDDEN`, `403`).
  - Job must be `OPEN`. Applying while `ASSIGNED` (full), `COMPLETED`, or `CANCELLED` returns `INVALID_STATE` (`409`).
  - Applying twice to the same job (including after a `WITHDRAWN` application in V1) returns `ALREADY_APPLIED` (`409`), backed by `UNIQUE (job_id, worker_id)`.
- **Accepting / rejecting (`PUT /api/applications/{id}/status`):**
  - Job owner only; accepts `ACCEPTED` or `REJECTED`.
  - Check `acceptedCount < workersRequired` and update application/job status **in one database transaction** (locking the `jobs` row).
  - Accepting beyond `workers_required` returns `JOB_FULL` (`409`).
  - When `acceptedCount == workers_required`, the job automatically transitions from `OPEN` to `ASSIGNED`.
  - In V1, an employer cannot reject an already `ACCEPTED` application (`INVALID_STATE`, `409`); the employer must cancel the job instead.
- **Withdrawing (`POST /api/applications/{id}/withdraw`):**
  - Application owner (`WORKER`) only; allowed from `PENDING` or `ACCEPTED`.
  - If an `ACCEPTED` worker withdraws and `acceptedCount` drops below `workers_required`, an `ASSIGNED` job automatically transitions back to `OPEN` (if `job_date` has not passed), allowing the employer to accept other workers.
  - A withdrawn worker cannot re-apply to the same job in V1 (`ALREADY_APPLIED`, `409`).
- **Completing (`POST /api/jobs/{id}/complete`):**
  - Job owner only; allowed only when the job is `OPEN` or `ASSIGNED` and has at least one `ACCEPTED` application (`WITHDRAWN` applications do not count). Otherwise returns `INVALID_STATE` (`409`).
  - Sets job `status = COMPLETED` and transitions any remaining `PENDING` applications on that job to `REJECTED`.
- **Cancelling (`POST /api/jobs/{id}/cancel`):**
  - Job owner only; transitions `OPEN` or `ASSIGNED` to `CANCELLED` (otherwise `INVALID_STATE`, `409`).
  - Transitions any remaining `PENDING` applications on that job to `REJECTED`.

### Reviews, Reports, and Admin
- **Reviews (`POST /api/reviews`):**
  - Allowed only when the referenced job has `status == COMPLETED` (`INVALID_STATE`, `409` otherwise).
  - Only between the job's employer and a worker with an `ACCEPTED` application on that job (`reviewer_id <> reviewed_user_id` enforced in DB and backend).
  - One review per `(job_id, reviewer_id, reviewed_user_id)` (`UNIQUE` constraint).
  - Rating must be an integer `1`–`5` (`VALIDATION_FAILED`, `400`).
- **Reports (`POST /api/reports`):**
  - `targetType` must be `USER` or `JOB`; backend verifies `targetId` exists in `users` or `jobs` (`NOT_FOUND`, `404` otherwise).
- **Admin actions:**
  - `GET /api/admin/stats` excludes test records (`is_test = true`).
  - `PUT /api/admin/users/{id}/block` must reject blocking yourself or another `ADMIN` (`FORBIDDEN`, `403`).
  - `POST /api/admin/jobs/{id}/remove` sets `jobs.status = 'CANCELLED'` (hiding it from worker search while keeping history; no V2 migration needed).

---

## 5. Exact JSON Data Shapes

### `User` (Logged-in Self vs. Public Profile)

Logged-in self (`GET /api/users/me`, `PUT /api/users/me`, `auth` responses):

```json
{
  "id": 1,
  "name": "Ramesh Patil",
  "phone": "9876543210",
  "email": null,
  "role": "WORKER",
  "district": "Pune",
  "taluka": "Baramati",
  "village": "Malegaon",
  "latitude": 18.151200,
  "longitude": 74.576700,
  "skills": ["HARVESTING", "SOWING"],
  "expectedWage": 600,
  "isAvailable": true,
  "preferredLanguage": "mr",
  "mustChangePassword": false,
  "ratingAvg": 4.5,
  "ratingCount": 4
}
```

Public profile (`GET /api/users/{id}` — **never** includes `phone`, `email`, `latitude`, or `longitude`):

```json
{
  "id": 1,
  "name": "Ramesh Patil",
  "role": "WORKER",
  "district": "Pune",
  "taluka": "Baramati",
  "village": "Malegaon",
  "skills": ["HARVESTING", "SOWING"],
  "expectedWage": 600,
  "isAvailable": true,
  "preferredLanguage": "mr",
  "ratingAvg": 4.5,
  "ratingCount": 4
}
```

*(Notes: `skills` is always an array of strings restricted to the 12 job category codes and returns `[]` when empty/null in DB. `phone` is included on `Application.worker` only when `Application.status == "ACCEPTED"`, and on `Application.job.employerPhone` only when `Application.status == "ACCEPTED"`.)*

### `Job`

```json
{
  "id": 12,
  "employerId": 5,
  "employerName": "Suresh Deshmukh",
  "title": "Sugarcane Harvesting",
  "description": "Need workers for 3-acre plot",
  "category": "HARVESTING",
  "wage": 550,
  "wageType": "PER_DAY",
  "district": "Pune",
  "taluka": "Baramati",
  "village": "Malegaon",
  "latitude": 18.151200,
  "longitude": 74.576700,
  "jobDate": "2026-12-20",
  "workersRequired": 4,
  "acceptedCount": 1,
  "status": "OPEN",
  "createdAt": "2026-12-09T10:30:00"
}
```

### `Application` (and `JobSummary`)

```json
{
  "id": 42,
  "jobId": 12,
  "job": {
    "id": 12,
    "employerId": 5,
    "employerName": "Suresh Deshmukh",
    "employerPhone": "9876500001",
    "title": "Sugarcane Harvesting",
    "category": "HARVESTING",
    "wage": 550,
    "wageType": "PER_DAY",
    "district": "Pune",
    "taluka": "Baramati",
    "village": "Malegaon",
    "jobDate": "2026-12-20",
    "status": "OPEN"
  },
  "worker": {
    "id": 1,
    "name": "Ramesh Patil",
    "phone": "9876543210",
    "role": "WORKER",
    "district": "Pune",
    "taluka": "Baramati",
    "village": "Malegaon",
    "skills": ["HARVESTING", "SOWING"],
    "expectedWage": 600,
    "isAvailable": true,
    "preferredLanguage": "mr",
    "ratingAvg": 4.5,
    "ratingCount": 4
  },
  "status": "ACCEPTED",
  "appliedAt": "2026-12-09T11:00:00"
}
```

*(Note: `employerPhone` in `job` and `phone` in `worker` are `null`/omitted unless `status == "ACCEPTED"`.)*

### `Review`

```json
{
  "id": 7,
  "jobId": 12,
  "reviewerId": 5,
  "reviewerName": "Suresh Deshmukh",
  "reviewedUserId": 1,
  "rating": 5,
  "comment": "Punctual and hardworking",
  "createdAt": "2026-12-21T18:00:00"
}
```

### `Report`

```json
{
  "id": 3,
  "reporterId": 1,
  "targetType": "JOB",
  "targetId": 12,
  "reason": "Misleading wage information",
  "status": "OPEN",
  "createdAt": "2026-12-09T12:15:00"
}
```

### `AdminStats`

```json
{
  "workers": 0,
  "employers": 0,
  "jobs": 0,
  "applications": 0,
  "acceptedApplications": 0,
  "completedJobs": 0
}
```

### `Page<T>` (All Paginated List Endpoints)

```json
{
  "content": [],
  "number": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

---

## 6. Status & Enum Values (Matching `V1__init.sql`)

| Field | Allowed Values | Default in `V1__init.sql` |
|---|---|---|
| `users.role` | `WORKER`, `EMPLOYER`, `ADMIN` *(public register allows only `WORKER`, `EMPLOYER`)* | — (required) |
| `users.preferred_language` | `mr`, `en` (stored as `VARCHAR(5)`) | `'mr'` |
| `jobs.category` | `FARMING`, `SOWING`, `HARVESTING`, `IRRIGATION`, `WEEDING`, `PLOWING`, `PLANTING`, `SPRAYING`, `LIVESTOCK`, `PACKING`, `TRANSPORT`, `OTHER` | — (required) |
| `jobs.wage_type` | `PER_DAY`, `FIXED` | — (required) |
| `jobs.status` | `OPEN`, `ASSIGNED`, `COMPLETED`, `CANCELLED` | `'OPEN'` |
| `applications.status` | `PENDING`, `ACCEPTED`, `REJECTED`, `WITHDRAWN` | `'PENDING'` |
| `reports.target_type` | `USER`, `JOB` | — (required) |
| `reports.status` | `OPEN`, `RESOLVED` | `'OPEN'` |

### Coordinate & Numeric Bounds (`V1__init.sql`)
- `latitude` (`users` & `jobs`, nullable `DECIMAL(9,6)`): `-90.000000` to `90.000000`
- `longitude` (`users` & `jobs`, nullable `DECIMAL(9,6)`): `-180.000000` to `180.000000`
- `users.expected_wage` (nullable `INT`): `>= 0`
- `jobs.wage` (required `INT`): `> 0`
- `jobs.workers_required` (required `INT`): `>= 1` (default `1`)
- `reviews.rating` (required `INT`): `1` to `5`
- `invite_codes.max_uses` (required `INT`): `>= 1`; `used_count` (`INT`, default `0`): `0 <= used_count <= max_uses`
