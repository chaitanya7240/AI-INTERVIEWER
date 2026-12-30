-- Spring Session JDBC storage, shared across production instances.
CREATE TABLE IF NOT EXISTS prephire_session (
    primary_id CHAR(36) PRIMARY KEY,
    session_id CHAR(36) NOT NULL UNIQUE,
    creation_time BIGINT NOT NULL,
    last_access_time BIGINT NOT NULL,
    max_inactive_interval INTEGER NOT NULL,
    expiry_time BIGINT NOT NULL,
    principal_name VARCHAR(100)
);
CREATE INDEX IF NOT EXISTS prephire_session_expiry ON prephire_session (expiry_time);
CREATE INDEX IF NOT EXISTS prephire_session_principal ON prephire_session (principal_name);

CREATE TABLE IF NOT EXISTS prephire_session_attributes (
    session_primary_id CHAR(36) NOT NULL REFERENCES prephire_session(primary_id) ON DELETE CASCADE,
    attribute_name VARCHAR(200) NOT NULL,
    attribute_bytes BYTEA NOT NULL,
    PRIMARY KEY (session_primary_id, attribute_name)
);
