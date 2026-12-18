CREATE TABLE IF NOT EXISTS prephire_accounts (
    username TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    college TEXT NOT NULL,
    dept TEXT NOT NULL,
    reg_no TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    report_owner TEXT UNIQUE NOT NULL CHECK (report_owner ~ '^[0-9a-f]{32}$')
);

CREATE TABLE IF NOT EXISTS prephire_reports (
    report_owner TEXT NOT NULL REFERENCES prephire_accounts(report_owner),
    attempt_id UUID NOT NULL,
    completed TIMESTAMPTZ NOT NULL,
    title TEXT NOT NULL,
    score INTEGER CHECK (score BETWEEN 0 AND 100),
    pdf BYTEA NOT NULL,
    PRIMARY KEY (report_owner, attempt_id)
);
