-- KaamSetu V1 initial database schema (MySQL 8)
--
-- MySQL-specific syntax and behavior used in this file:
--   1. ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci on every table.
--   2. BIGINT AUTO_INCREMENT for surrogate primary keys (standard SQL uses IDENTITY/SERIAL).
--   3. BOOLEAN columns (MySQL stores these as TINYINT(1) with TRUE/FALSE literals).
--   4. ON DELETE RESTRICT ON UPDATE RESTRICT on foreign keys to protect audit history.
--   5. CHECK constraints (parsed and enforced in MySQL 8.0.16+).

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(255) NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    district VARCHAR(100) NOT NULL,
    taluka VARCHAR(100) NOT NULL,
    village VARCHAR(100) NOT NULL,
    latitude DECIMAL(9,6) NULL,
    longitude DECIMAL(9,6) NULL,
    skills TEXT NULL,
    expected_wage INT NULL,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    preferred_language VARCHAR(5) NOT NULL DEFAULT 'mr',
    is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    is_test BOOLEAN NOT NULL DEFAULT FALSE,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    age_confirmed BOOLEAN NOT NULL,
    consent_accepted_at DATETIME NULL,
    consent_version VARCHAR(20) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_phone UNIQUE (phone),
    CONSTRAINT chk_users_role CHECK (role IN ('WORKER', 'EMPLOYER', 'ADMIN')),
    CONSTRAINT chk_users_latitude CHECK (latitude IS NULL OR (latitude >= -90.000000 AND latitude <= 90.000000)),
    CONSTRAINT chk_users_longitude CHECK (longitude IS NULL OR (longitude >= -180.000000 AND longitude <= 180.000000)),
    CONSTRAINT chk_users_expected_wage CHECK (expected_wage IS NULL OR expected_wage >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employer_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(50) NOT NULL,
    wage INT NOT NULL,
    wage_type VARCHAR(20) NOT NULL,
    district VARCHAR(100) NOT NULL,
    taluka VARCHAR(100) NOT NULL,
    village VARCHAR(100) NOT NULL,
    latitude DECIMAL(9,6) NULL,
    longitude DECIMAL(9,6) NULL,
    job_date DATE NOT NULL,
    workers_required INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_jobs_employer FOREIGN KEY (employer_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_jobs_category CHECK (category IN (
        'FARMING', 'SOWING', 'HARVESTING', 'IRRIGATION', 'WEEDING', 'PLOWING',
        'PLANTING', 'SPRAYING', 'LIVESTOCK', 'PACKING', 'TRANSPORT', 'OTHER'
    )),
    CONSTRAINT chk_jobs_wage_type CHECK (wage_type IN ('PER_DAY', 'FIXED')),
    CONSTRAINT chk_jobs_status CHECK (status IN ('OPEN', 'ASSIGNED', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_jobs_wage CHECK (wage > 0),
    CONSTRAINT chk_jobs_workers_required CHECK (workers_required >= 1),
    CONSTRAINT chk_jobs_latitude CHECK (latitude IS NULL OR (latitude >= -90.000000 AND latitude <= 90.000000)),
    CONSTRAINT chk_jobs_longitude CHECK (longitude IS NULL OR (longitude >= -180.000000 AND longitude <= 180.000000))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_jobs_search ON jobs (status, district, category, job_date);
CREATE INDEX idx_jobs_employer_id ON jobs (employer_id);

CREATE TABLE applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    worker_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_job FOREIGN KEY (job_id) REFERENCES jobs (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_applications_worker FOREIGN KEY (worker_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT uq_applications_job_worker UNIQUE (job_id, worker_id),
    CONSTRAINT chk_applications_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_applications_worker_id ON applications (worker_id);
CREATE INDEX idx_applications_job_status ON applications (job_id, status);

CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    reviewed_user_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reviews_job FOREIGN KEY (job_id) REFERENCES jobs (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reviews_reviewed_user FOREIGN KEY (reviewed_user_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT uq_reviews_job_reviewer_reviewed UNIQUE (job_id, reviewer_id, reviewed_user_id),
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_reviews_distinct_users CHECK (reviewer_id <> reviewed_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_reviews_reviewer_id ON reviews (reviewer_id);
CREATE INDEX idx_reviews_reviewed_user_id ON reviews (reviewed_user_id);

-- target_id points to users(id) when target_type = 'USER' or jobs(id) when target_type = 'JOB'.
-- Backend validation must verify that target_id exists for the given target_type.
CREATE TABLE reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id BIGINT NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reports_target_type CHECK (target_type IN ('USER', 'JOB')),
    CONSTRAINT chk_reports_status CHECK (status IN ('OPEN', 'RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_reports_target ON reports (target_type, target_id);
CREATE INDEX idx_reports_status ON reports (status);
CREATE INDEX idx_reports_reporter_id ON reports (reporter_id);

CREATE TABLE invite_codes (
    code VARCHAR(64) PRIMARY KEY,
    max_uses INT NOT NULL,
    used_count INT NOT NULL DEFAULT 0,
    expires_at DATETIME NULL,
    CONSTRAINT chk_invite_codes_max_uses CHECK (max_uses >= 1),
    CONSTRAINT chk_invite_codes_used_count CHECK (used_count >= 0 AND used_count <= max_uses)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
