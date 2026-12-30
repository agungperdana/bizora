-- Bizora database setup.
--
-- Creates the application user and password, the database, and the
-- privileges Bizora needs. This is plain SQL, so it runs in any SQL tool:
-- IntelliJ / DataGrip, pgAdmin, DBeaver, or psql.
--
-- How to run:
--   Connect as a PostgreSQL administrator (for example, the postgres user) to
--   the postgres database, with auto-commit enabled, and run the whole file.
--   psql: psql -U postgres -d postgres -f database/setup.sql
--
-- Defaults: user bizora, password bizora, database bizora.
-- The default password is for local development only. To use your own
-- password, change it in step 1 before running, and set the same value in the
-- BIZORA_DB_PASSWORD environment variable for the application.
--
-- Running again: step 1 is safe to rerun and resets the password. Step 2
-- reports "database already exists" if the database was created before; that
-- error can be ignored, and the remaining steps still apply.
-- Investment and security (user and role) tables are created by Flyway when Bizora
-- starts; use a fresh database because migrations from older investment versions
-- are not included. No default user or password is created.


-- 1. Application user and password, without administrative privileges.
DO $$
DECLARE
    app_password CONSTANT text := 'bizora';
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'bizora') THEN
        EXECUTE format('CREATE ROLE bizora LOGIN PASSWORD %L', app_password);
    ELSE
        EXECUTE format('ALTER ROLE bizora LOGIN PASSWORD %L', app_password);
    END IF;
END
$$;

ALTER ROLE bizora NOSUPERUSER NOCREATEDB NOCREATEROLE;


-- 2. Database, owned by the application user. On PostgreSQL 15 and later,
--    this also gives the user its own public schema for the application's tables.
CREATE DATABASE bizora OWNER bizora;


-- 3. Only the application user (and administrators) may connect.
ALTER DATABASE bizora OWNER TO bizora;
REVOKE ALL ON DATABASE bizora FROM PUBLIC;
GRANT CONNECT, TEMPORARY ON DATABASE bizora TO bizora;
