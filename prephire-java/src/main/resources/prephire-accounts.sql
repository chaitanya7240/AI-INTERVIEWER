CREATE TABLE IF NOT EXISTS prephire_accounts (
    username TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    college TEXT NOT NULL,
    dept TEXT NOT NULL,
    reg_no TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    report_owner TEXT UNIQUE NOT NULL CHECK (report_owner ~ '^[0-9a-f]{32}$')
);
