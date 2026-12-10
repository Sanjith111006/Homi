-- DATABASE.md §9.3 and ADR 0006 (DB7). Roles are created outside migrations
-- (docker/postgres/init locally; the host console in demo/prod). Grants are applied only to
-- roles that exist, so this migration also succeeds on hosts that allow a single database user.
DO $$
DECLARE
    schema_name text := current_schema();
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'homi_app') THEN
        EXECUTE format('GRANT USAGE ON SCHEMA %I TO homi_app', schema_name);
        EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA %I TO homi_app', schema_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO homi_app', schema_name);
        -- The application may read migration history but never rewrite it
        IF to_regclass(format('%I.flyway_schema_history', schema_name)) IS NOT NULL THEN
            EXECUTE format('REVOKE INSERT, UPDATE, DELETE ON %I.flyway_schema_history FROM homi_app', schema_name);
        END IF;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'homi_readonly') THEN
        EXECUTE format('GRANT USAGE ON SCHEMA %I TO homi_readonly', schema_name);
        EXECUTE format('GRANT SELECT ON ALL TABLES IN SCHEMA %I TO homi_readonly', schema_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT ON TABLES TO homi_readonly', schema_name);
        -- Secret and credential-like data is never readable by the team (DATABASE.md §10.1)
        REVOKE SELECT ON refresh_tokens, password_reset_tokens, push_subscriptions FROM homi_readonly;
        REVOKE SELECT ON users FROM homi_readonly;
        GRANT SELECT (id, name, email, briefing_time, disabled_notification_types, last_briefing_sent_on,
                      failed_login_count, failed_login_window_start, locked_until, password_changed_at,
                      created_at, updated_at)
            ON users TO homi_readonly;
    END IF;
END
$$;
