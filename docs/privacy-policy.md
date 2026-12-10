# KaamSetu Privacy Policy

**Effective Date:** `[Insert Pilot Launch Date]`  
**App Name:** KaamSetu  
**Operator:** KaamSetu Student Project Team (`[Insert College / Department & Team Contact Email]`)

KaamSetu is a final-year student engineering pilot that helps agricultural and local workers connect with employers in Maharashtra. This policy explains what data the app collects, how it is used, and how you can delete your account.

---

## 1. Age Requirement

KaamSetu is intended only for users aged **18 years or older**. During registration, users must explicitly confirm they are at least 18 (`ageConfirmed = true`) and accept the active consent version (`consentVersion`), which is stored with the timestamp of acceptance (`consentAcceptedAt`).

---

## 2. Information We Collect

Depending on how you use KaamSetu as a **Worker** or **Employer**, we collect only the information needed to run the service:

- **Account & Profile Details:** Name, mobile phone number, optional email address, account role (`WORKER` or `EMPLOYER`), preferred language (`mr` or `en`), and your password stored strictly as a one-way BCrypt hash (never in plain text).
- **Location & Work Preferences:** District, taluka, and village names; optional map coordinates (`latitude`, `longitude`) if entered in your profile or job posting; worker skill categories (e.g., harvesting, sowing), expected wage, and availability status (`isAvailable`).
- **Activity & Safety Records:** Job posts created by employers, job applications, post-completion star ratings and optional text comments, abuse reports, and the pilot invite code used to register.

---

## 3. Information We Do NOT Collect (V1)

KaamSetu V1 intentionally avoids sensitive financial, biometric, and background device data:

- **No government IDs:** No Aadhaar, PAN, passport, or voter ID numbers.
- **No payment or banking data:** No bank account numbers, debit/credit cards, or UPI IDs (wage payments happen directly offline between workers and employers).
- **No media or contacts access:** No profile photos, camera uploads, device contacts, SMS, or call logs.
- **No background GPS tracking:** The app does not track your continuous background location.
- **No ad trackers:** No third-party advertising SDKs or behavioral tracking tools.

---

## 4. How We Use and Share Your Data

- **Matching & coordination:** Job listings, applications, ratings, and profile locations are used to match workers and employers for local agricultural work.
- **Public profile privacy:** Viewing another user's public profile (`GET /api/users/{id}`) shows their name, role, district/taluka/village, skills, expected wage, availability, language, and rating summary. It **never** displays their phone number, email address, or coordinates.
- **Conditional phone sharing:** A worker's phone number is visible to an employer—and an employer's phone number is visible to a worker—**only after** an application is marked `ACCEPTED`, so both parties can coordinate the job.
- **Safety & administration:** Project administrators may view user accounts, job listings, and abuse reports to block abusive accounts, cancel policy-violating job posts, or issue temporary password resets when requested.

We do **not** sell or rent user data to any third party.

---

## 5. Account Deletion & Data Retention

- **In-app account deletion (`DELETE /api/users/me`):** You can delete your account anytime. Deleting your account immediately disables login and invalidates active sessions, sets a deletion timestamp (`deletedAt`), overwrites your name (`"Deleted User"`), replaces your phone number with an anonymous internal placeholder, clears your email, village, skills, expected wage, and coordinates, and replaces your password hash with a random value. Non-identifying job/review records remain in the database to preserve aggregate work history without identifying you.
- **Backups & pilot end:** Automated database backups are automatically deleted after **14 days**. At the end of this student pilot, all server databases and backups will be permanently wiped.
- **Manual deletion requests:** If you cannot access the app, contact `[Insert Team Email]` with your registered mobile number to request account anonymisation/deletion.

---

## 6. Security Safeguards

- All network traffic in staging/production uses **HTTPS/TLS** encryption via our reverse proxy.
- Passwords are stored using **BCrypt** salted hashing; session tokens use signed **JWTs** with per-request account status checks.
- Access to user, job, application, and admin routes is restricted by authenticated roles (`WORKER`, `EMPLOYER`, `ADMIN`), and the MySQL database runs on a private internal network closed to direct internet access.

---

## 7. Contact

For questions, bug reports, safety concerns, or data deletion requests during the student pilot, contact:  
**KaamSetu Project Team** — `[Insert Team Email]`
