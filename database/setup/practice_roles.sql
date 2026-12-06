-- Run only in your own training PostgreSQL instance, as its cluster owner.
DO $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_reader') THEN CREATE ROLE anna_practice_reader NOLOGIN; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_editor') THEN CREATE ROLE anna_practice_editor NOLOGIN INHERIT; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_manager') THEN CREATE ROLE anna_practice_manager NOLOGIN INHERIT; END IF;
END $$;
GRANT USAGE ON SCHEMA public TO anna_practice_reader,anna_practice_editor,anna_practice_manager;
GRANT SELECT ON services,service_categories,masters,salons TO anna_practice_reader;
GRANT anna_practice_reader TO anna_practice_editor;
GRANT anna_practice_editor TO anna_practice_manager;
GRANT UPDATE(name) ON services TO anna_practice_editor;
GRANT EXECUTE ON PROCEDURE update_service_name(BIGINT,TEXT) TO anna_practice_editor;
