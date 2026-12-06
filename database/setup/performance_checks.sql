\set ON_ERROR_STOP on
\timing on
-- Separate synthetic benchmark data; these are not real salon bookings.
CREATE SCHEMA IF NOT EXISTS practice_perf;
CREATE TABLE IF NOT EXISTS practice_perf.masters(id INTEGER PRIMARY KEY,name TEXT NOT NULL);
INSERT INTO practice_perf.masters SELECT i,'Benchmark master '||i FROM generate_series(1,500) i ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS practice_perf.appointments(id INTEGER PRIMARY KEY,master_id INTEGER NOT NULL REFERENCES practice_perf.masters(id),status TEXT NOT NULL,price NUMERIC(10,2) NOT NULL);
INSERT INTO practice_perf.appointments SELECT i,(i%500)+1,CASE WHEN i%3=0 THEN 'COMPLETED' ELSE 'CONFIRMED' END,1000+(i%9000) FROM generate_series(1,100000) i ON CONFLICT DO NOTHING;
ANALYZE practice_perf.appointments;
\echo 'BEFORE INDEX: 100000 synthetic rows'
EXPLAIN (ANALYZE,BUFFERS) SELECT m.name,COUNT(*),SUM(a.price) FROM practice_perf.appointments a JOIN practice_perf.masters m ON m.id=a.master_id WHERE a.master_id=7 AND a.status='COMPLETED' GROUP BY m.name;
CREATE INDEX IF NOT EXISTS benchmark_master_status ON practice_perf.appointments(master_id,status);
ANALYZE practice_perf.appointments;
\echo 'AFTER INDEX: same query and data'
EXPLAIN (ANALYZE,BUFFERS) SELECT m.name,COUNT(*),SUM(a.price) FROM practice_perf.appointments a JOIN practice_perf.masters m ON m.id=a.master_id WHERE a.master_id=7 AND a.status='COMPLETED' GROUP BY m.name;
\echo 'ACTUAL APPLICATION QUERY'
EXPLAIN (ANALYZE,BUFFERS) SELECT m.full_name,s.name,COUNT(a.id),SUM(a.final_price) FROM appointments a JOIN masters m ON m.id=a.master_id JOIN services s ON s.id=a.service_id GROUP BY m.full_name,s.name;
