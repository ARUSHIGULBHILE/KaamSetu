# How Authentication & Security Work in KaamSetu

This note describes the authentication, authorization, error handling, and secret management implemented in `com.kaamsetu.{auth,security,admin,common}`.

---

## 1. JWT Creation and Step-by-Step Validation

Tokens are HS256-signed JWTs (`jjwt` `0.13.0`) managed by `JwtService`.

### Creation (`AuthService.register`, `AuthService.login` -> `JwtService.generateToken`)
1. Passwords are verified or hashed with `BCryptPasswordEncoder` (`SecurityConfig.passwordEncoder()`). `passwordHash` is never returned in any JSON response (`UserProfileResponse`) or log.
2. `JwtService.generateToken(Long userId, Role role)` creates a compact HS256 JWT with:
   - `sub` (`subject`): `String.valueOf(userId)`
   - `role` claim: `role.name()` (`"WORKER"`, `"EMPLOYER"`, or `"ADMIN"`)
   - `iat`: current timestamp
   - `exp`: `now + app.jwt.expiration-days` (default `7` days in `application.yml`)
3. At startup, `JwtService.init()` (`@PostConstruct`) checks that `app.jwt.secret` is non-blank and at least `32` UTF-8 bytes, and `app.jwt.expiration-days > 0`. If not, the application refuses to start with `IllegalStateException`.

### Validation on Every Request (`JwtAuthFilter` -> `JwtService.parseAndValidate`)
1. Read the `Authorization` request header. If it is missing or does not start with `"Bearer "`, `JwtAuthFilter` passes the request down the chain without setting `SecurityContextHolder` (public routes proceed; protected routes trigger `RestAuthenticationEntryPoint` -> `401`).
2. Trim the token after `"Bearer "`. If empty, immediately write `401 UNAUTHORIZED`.
3. Verify the HS256 signature and expiration using `Keys.hmacShaKeyFor(...)` (`Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token)`), and require non-null `subject` and `role` claims. Invalid, forged, or expired tokens return `401 UNAUTHORIZED`.
4. Load the live `User` row from MySQL via `userRepository.findById(userId)` and verify existence and block status (Section 4).
5. Create `AuthPrincipal(user.getId(), user.getRole())` with authority `"ROLE_" + user.getRole().name()` and store `UsernamePasswordAuthenticationToken` in `SecurityContextHolder`.

---

## 2. Spring Security Filter Order & Session Policy

Configured in `SecurityConfig.securityFilterChain(HttpSecurity)`:
- **Stateless sessions:** `SessionCreationPolicy.STATELESS` (no HTTP sessions or cookies).
- **CSRF disabled:** Disabled because requests authenticate with `Authorization: Bearer <token>`, not browser cookies.
- **Filter order:** `JwtAuthFilter` (instantiated inside `SecurityConfig` so it runs only inside the security chain) executes **before `UsernamePasswordAuthenticationFilter`**, followed by Spring's authorization checks and `exceptionHandling` (`RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`).

---

## 3. URL & Role Rules (`SecurityConfig.java`)

Matchers are evaluated top-to-bottom in `SecurityConfig`:

| Method & Path Matcher | Required Access | Notes |
|---|---|---|
| `GET /api/health` | `permitAll()` | Server health & `minAppVersion` |
| `POST /api/auth/register`, `POST /api/auth/login` | `permitAll()` | Public onboarding & login |
| `/api/admin/**` | `hasRole("ADMIN")` | All admin endpoints |
| `POST /api/jobs` | `hasRole("EMPLOYER")` | Create job |
| `GET /api/jobs/mine` | `hasRole("EMPLOYER")` | Placed before general `/api/jobs/{id}` matching |
| `PUT /api/jobs/*` | `hasRole("EMPLOYER")` | Edit job |
| `POST /api/jobs/*/cancel`, `POST /api/jobs/*/complete` | `hasRole("EMPLOYER")` | Cancel or complete job |
| `GET /api/jobs/*/applications` | `hasRole("EMPLOYER")` | View applicants for a job |
| `PUT /api/applications/*/status` | `hasRole("EMPLOYER")` | Accept or reject application |
| `GET /api/jobs` | `hasRole("WORKER")` | Search open jobs |
| `POST /api/jobs/*/applications` | `hasRole("WORKER")` | Apply to job |
| `GET /api/applications/mine` | `hasRole("WORKER")` | Worker's own applications |
| `POST /api/applications/*/withdraw` | `hasRole("WORKER")` | Withdraw application |
| `anyRequest()` | `authenticated()` | Covers `POST /api/auth/change-password`, `/api/users/me`, `GET /api/users/{id}`, `GET /api/jobs/{id}`, reviews, reports |

---

## 4. Live Database Lookup & Blocked-User Check

On **every** request carrying a Bearer token, `JwtAuthFilter` calls `userRepository.findById(tokenPrincipal.id())`:
- **Missing user (`null`):** Immediately returns `401 UNAUTHORIZED` (`"Invalid or expired token"`).
- **Blocked user (`user.isBlocked() == true`):** Immediately returns `403 USER_BLOCKED` (`"Account is blocked"`).

`AuthService.login(...)` also checks `user.isBlocked()` after verifying the password. Because `JwtAuthFilter` re-checks the database per request, blocking or anonymising an account revokes access immediately—even for tokens issued before the block.

---

## 5. Unified JSON Error Handling

All security and application errors return `ApiError`:

```json
{"error":{"code":"...","message":"..."}}
```

Stack traces and internal class names are never sent to clients.

- **Filter-level errors** (before MVC controllers run) use `SecurityErrorWriter`:
  - `JwtAuthFilter`: malformed/forged/expired token or missing user -> `401 UNAUTHORIZED`; blocked user -> `403 USER_BLOCKED`.
  - `RestAuthenticationEntryPoint`: unauthenticated request to a protected route -> `401 UNAUTHORIZED` (`"Authentication required"`).
  - `RestAccessDeniedHandler`: authenticated caller lacks the required role -> `403 FORBIDDEN` (`"Access denied"`).
- **Controller/service-level errors** are handled by `GlobalExceptionHandler` (`@RestControllerAdvice`):
  - `ApiException` -> HTTP status from `ErrorCode` + `ApiError(code, message)`.
  - `MethodArgumentNotValidException` / `ConstraintViolationException` -> `400 VALIDATION_FAILED` listing failing fields.
  - `AccessDeniedException` -> `403 FORBIDDEN`; `AuthenticationException` -> `401 UNAUTHORIZED`.
  - Any other `Exception` -> logged server-side; returns `500 INTERNAL_ERROR` with `"An unexpected error occurred"`.

---

## 6. Single Admin Bootstrap & Public Registration Lockdown

- **Admin creation (`AdminBootstrap`):** Runs once at startup (`ApplicationRunner`). It reads `app.admin.phone` (`${ADMIN_PHONE:}`) and `app.admin.password` (`${ADMIN_PASSWORD:}`). If either is missing or blank, it logs one line and exits without writing to the database. Otherwise, if `userRepository.existsByRole(Role.ADMIN)` is `false` (and the phone is unused), it creates one `ADMIN` user with a BCrypt-hashed password, `isTest = false`, `ageConfirmed = true`, `mustChangePassword = true`, and default Pune location values. After first login, the admin clears `mustChangePassword` via `POST /api/auth/change-password`.
- **Public signup lock-down (`AuthService.parsePublicRole`):** `POST /api/auth/register` only accepts `"WORKER"` or `"EMPLOYER"`. Sending `"ADMIN"` or any unknown role throws `ApiException(ErrorCode.VALIDATION_FAILED, "Role must be WORKER or EMPLOYER")` (`400`). There is no API endpoint to register or promote an admin.

---

## 7. Secrets & Configuration Storage

| Secret / Credential | Property (`application.yml`) | Requirement & Where Stored |
|---|---|---|
| `JWT_SECRET` | `app.jwt.secret` | Required; `>= 32` UTF-8 bytes for HS256 |
| `DB_PASSWORD` | `spring.datasource.password` | Required; MySQL password for `DB_USER` |
| `ADMIN_PASSWORD` | `app.admin.password` | Optional; used by `AdminBootstrap` only if no `ADMIN` exists |

- **Staging / production:** Supplied via environment variables (no secrets in committed config files).
- **Local dev & tests:** Stored in git-ignored `backend/src/main/resources/application-local.yml` and `backend/src/test/resources/application-test.yml` (created from `*.example.yml`). `.gitignore` excludes `**/application-local.yml`, `**/application-test.yml`, `.env`, `.env.*`, `*.jks`, `*.keystore`, `**/key.properties`, and `*.pem`.

---

## 8. Calling Auth Helpers & Ownership Warning for Teammates

Inject `com.kaamsetu.security.CurrentUser` into any service or controller and call:
- `currentUser.id()` -> returns `Long` (authenticated user's ID)
- `currentUser.role()` -> returns `Role` (`WORKER`, `EMPLOYER`, or `ADMIN`)

Both methods read `AuthPrincipal` from `SecurityContextHolder` and throw `ApiException(ErrorCode.UNAUTHORIZED, "Authentication required")` if unauthenticated.

> **Important warning for Simran (`job`, `application`, `review`, `report`):**  
> `SecurityConfig` only enforces **role-level** URL access (for example, `PUT /api/jobs/*` allows any `EMPLOYER`, and `POST /api/applications/*/withdraw` allows any `WORKER`). It does **not** check whether the caller owns that specific row.  
> Every service handling an `{id}` route (`PUT /api/jobs/{id}`, `POST /api/jobs/{id}/cancel`, `POST /api/jobs/{id}/complete`, `GET /api/jobs/{id}/applications`, `PUT /api/applications/{id}/status`, `POST /api/applications/{id}/withdraw`, `POST /api/reviews`) **must** verify in the service layer that the record belongs to `currentUser.id()` (throwing `ApiException(ErrorCode.FORBIDDEN, ...)` otherwise) and must never trust `userId`, `employerId`, `workerId`, or `role` from a request body.
