-- Test-only: create the application and read-only roles before Flyway runs, so the grants
-- migration (ADR 0006) is exercised. Passwords are irrelevant: these roles never log in here.
CREATE ROLE homi_app NOLOGIN;
CREATE ROLE homi_readonly NOLOGIN;
