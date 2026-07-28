-- Drop existing tables to ensure a clean start if schema.sql runs during development
DROP TABLE IF EXISTS job_posts CASCADE;
DROP TABLE IF EXISTS status_events CASCADE;
DROP TABLE IF EXISTS email_logs CASCADE;
DROP TABLE IF EXISTS applications CASCADE;
DROP TABLE IF EXISTS companies CASCADE;
DROP TABLE IF EXISTS gmail_tokens CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- 1. users
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. gmail_tokens
CREATE TABLE gmail_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    access_token TEXT NOT NULL,
    refresh_token TEXT,
    expires_at TIMESTAMP NOT NULL
);

-- 3. companies
CREATE TABLE companies (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    domain VARCHAR(160) NOT NULL UNIQUE
);

-- 4. applications
CREATE TABLE applications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company_id BIGINT NOT NULL REFERENCES companies(id),
    role VARCHAR(160) NOT NULL,
    source VARCHAR(60) NOT NULL, -- manual / gmail-detected
    applied_date DATE NOT NULL,
    current_status VARCHAR(30) NOT NULL, -- APPLIED / ACK / INTERVIEW / REJECTED / OFFER / LIKELY_GHOSTED
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. email_logs
CREATE TABLE email_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    gmail_message_id VARCHAR(80) NOT NULL UNIQUE, -- dedup key
    subject TEXT,
    snippet TEXT,
    classified_label VARCHAR(30) NOT NULL,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. status_events (append-only)
CREATE TABLE status_events (
    id BIGSERIAL PRIMARY KEY,
    application_id BIGINT NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL, -- value at this point in time
    detected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source_email_id BIGINT REFERENCES email_logs(id) ON DELETE SET NULL, -- null if manually updated
    confidence_score DECIMAL(4,3) -- classifier confidence, null if manual
);

-- 7. job_posts
CREATE TABLE job_posts (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    company_name VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    description TEXT,
    source_url TEXT NOT NULL,
    source_platform VARCHAR(80) NOT NULL,
    api_unique_id VARCHAR(150) NOT NULL,
    salary_range VARCHAR(100),
    posted_date TIMESTAMP,
    job_type VARCHAR(50) DEFAULT 'Full-time',
    normalized_role VARCHAR(150),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_source_api_unique_id UNIQUE (source_platform, api_unique_id)
);

-- Indexes for performance
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_gmail_tokens_user_id ON gmail_tokens(user_id);
CREATE INDEX idx_companies_domain ON companies(domain);
CREATE INDEX idx_applications_user_status ON applications(user_id, current_status);
CREATE INDEX idx_email_logs_message_id ON email_logs(gmail_message_id);
CREATE INDEX idx_status_events_application ON status_events(application_id);
CREATE INDEX idx_job_posts_title ON job_posts(title);
CREATE INDEX idx_job_posts_company_name ON job_posts(company_name);
CREATE INDEX idx_job_posts_posted_date ON job_posts(posted_date);
CREATE INDEX idx_job_posts_normalized_role ON job_posts(normalized_role);
