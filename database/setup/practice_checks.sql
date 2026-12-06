\set ON_ERROR_STOP off
\set VERBOSITY verbose
\echo 'TRAINING DATABASE: isolated salon instance, actual query results'
SELECT current_database(),version();
\echo 'ROLE INHERITANCE'
SELECT pg_has_role('anna_practice_manager','anna_practice_reader','MEMBER') AS inherited_membership;
GRANT UPDATE(base_price) ON services TO anna_practice_editor;
SET ROLE anna_practice_editor;
UPDATE services SET base_price=base_price WHERE id=1;
RESET ROLE;
REVOKE UPDATE(base_price) ON services FROM anna_practice_editor;
SET ROLE anna_practice_editor;
\echo 'EXPECTED SQLSTATE 42501: price is no longer writable'
UPDATE services SET base_price=base_price WHERE id=1;
UPDATE services SET name=name WHERE id=1;
CALL update_service_name(1,'Миниатюра');
RESET ROLE;
SET ROLE anna_practice_reader;
\echo 'EXPECTED SQLSTATE 42501: reader cannot execute update procedure'
CALL update_service_name(1,'Миниатюра');
RESET ROLE;
SELECT has_column_privilege('anna_practice_manager','services','base_price','UPDATE') AS inherited_price_update,
 has_column_privilege('anna_practice_manager','services','name','UPDATE') AS inherited_name_update;
\echo 'ROLES AND RIGHTS'
SELECT rolname,rolsuper,rolcanlogin,rolinherit FROM pg_roles WHERE rolname NOT LIKE 'pg_%' ORDER BY rolname;
SELECT grantee,table_name,column_name,privilege_type FROM information_schema.column_privileges
 WHERE grantee LIKE 'anna_practice_%' ORDER BY grantee,table_name,column_name;
\echo 'SYNTAX ERROR: expected 42601'
SELECT FROM services WHERE;
\echo 'CONSTRAINT ERRORS'
BEGIN;
INSERT INTO service_categories(name) VALUES(NULL);
ROLLBACK;
BEGIN;
INSERT INTO service_categories(name) VALUES(repeat('x',81));
ROLLBACK;
BEGIN;
INSERT INTO services(category_id,name,base_price,complexity,duration_minutes) VALUES(999999,'FK test',1000,1,30);
ROLLBACK;
BEGIN;
INSERT INTO services(category_id,name,base_price,complexity,duration_minutes) VALUES(1,'CHECK test',-1,1,30);
ROLLBACK;
BEGIN;
INSERT INTO service_categories(name) SELECT name FROM service_categories LIMIT 1;
ROLLBACK;
\echo 'LOGICAL JOIN ERROR AND FIX IN TEMPORARY TRAINING TABLES'
CREATE TEMP TABLE join_master(id INT,name TEXT);
CREATE TEMP TABLE join_booking(client_id INT,master_id INT);
INSERT INTO join_master VALUES(1,'Master A'),(2,'Master B');
INSERT INTO join_booking VALUES(1,2);
SELECT 'incorrect JOIN' AS variant,m.name FROM join_booking a JOIN join_master m ON a.client_id=m.id;
SELECT 'correct JOIN' AS variant,m.name FROM join_booking a JOIN join_master m ON a.master_id=m.id;
\echo 'ROLLBACK CHECK'
BEGIN;
INSERT INTO service_categories(name) VALUES('__rollback_probe');
SELECT COUNT(*) AS inside_transaction FROM service_categories WHERE name='__rollback_probe';
ROLLBACK;
SELECT COUNT(*) AS after_rollback FROM service_categories WHERE name='__rollback_probe';
\echo 'AUDIT TRIGGER RESULTS'
SELECT appointment_id,old_status,new_status,actor_user_id FROM appointment_status_history ORDER BY id;
\echo 'PROCEDURE AND TRIGGER DEFINITIONS'
SELECT proname,prokind FROM pg_proc WHERE proname IN ('book_appointment','record_appointment_status','update_service_name');
