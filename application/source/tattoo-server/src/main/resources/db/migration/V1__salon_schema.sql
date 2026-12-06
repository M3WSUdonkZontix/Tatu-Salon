-- Version 1: the salon domain, migrated from the entities in Anna's reports.
CREATE TABLE users (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 username VARCHAR(30) NOT NULL UNIQUE CHECK(username ~ '^[a-z0-9_]{3,30}$'),
 password_hash VARCHAR(120) NOT NULL,
 role VARCHAR(10) NOT NULL CHECK(role IN ('ADMIN','MASTER','CLIENT')),
 enabled BOOLEAN NOT NULL DEFAULT TRUE,
 failed_attempts INTEGER NOT NULL DEFAULT 0 CHECK(failed_attempts>=0),
 locked_until TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE clients (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 user_id BIGINT NOT NULL UNIQUE REFERENCES users(id),
 full_name VARCHAR(150) NOT NULL CHECK(length(btrim(full_name))>0),
 phone VARCHAR(20) NOT NULL UNIQUE,
 email VARCHAR(100),
 registration_date DATE NOT NULL DEFAULT CURRENT_DATE
);
CREATE TABLE salons (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 name VARCHAR(100) NOT NULL,
 city VARCHAR(60) NOT NULL,
 address VARCHAR(200) NOT NULL,
 latitude NUMERIC(10,7) NOT NULL CHECK(latitude BETWEEN -85 AND 85),
 longitude NUMERIC(10,7) NOT NULL CHECK(longitude BETWEEN -180 AND 180),
 demo BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO salons(name,city,address,latitude,longitude) VALUES
 ('Учебный филиал — Энгельс','Энгельс','Демонстрационная точка, не реальный адрес салона',51.4848,46.1266),
 ('Учебный филиал — Саратов','Саратов','Демонстрационная точка, не реальный адрес салона',51.5336,46.0342);
CREATE TABLE masters (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 user_id BIGINT UNIQUE REFERENCES users(id),
 salon_id BIGINT NOT NULL REFERENCES salons(id),
 full_name VARCHAR(150) NOT NULL,
 specialization VARCHAR(120) NOT NULL,
 experience INTEGER NOT NULL CHECK(experience BETWEEN 0 AND 60),
 phone VARCHAR(20) UNIQUE,
 active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE service_categories (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 name VARCHAR(80) NOT NULL UNIQUE CHECK(length(btrim(name))>0)
);
INSERT INTO service_categories(name) VALUES ('Татуировка'),('Эскиз и консультация'),('Коррекция');
CREATE TABLE services (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 category_id BIGINT NOT NULL REFERENCES service_categories(id),
 name VARCHAR(100) NOT NULL,
 base_price NUMERIC(12,2) NOT NULL CHECK(base_price>0 AND base_price<=1000000),
 complexity INTEGER NOT NULL CHECK(complexity BETWEEN 1 AND 5),
 duration_minutes INTEGER NOT NULL CHECK(duration_minutes BETWEEN 30 AND 480 AND duration_minutes%30=0),
 active BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO services(category_id,name,base_price,complexity,duration_minutes) VALUES
 (1,'Миниатюра',3500,1,60),(1,'Контурная татуировка',6500,2,120),
 (1,'Авторская работа',12000,4,180),(2,'Разработка эскиза',2000,2,60),
 (2,'Консультация',500,1,30),(3,'Коррекция татуировки',4500,3,90);
CREATE TABLE appointments (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 client_id BIGINT NOT NULL REFERENCES clients(id),
 master_id BIGINT NOT NULL REFERENCES masters(id),
 service_id BIGINT NOT NULL REFERENCES services(id),
 appointment_time TIMESTAMP NOT NULL,
 end_time TIMESTAMP NOT NULL,
 status VARCHAR(12) NOT NULL DEFAULT 'CONFIRMED' CHECK(status IN ('CONFIRMED','COMPLETED','CANCELED')),
 final_price NUMERIC(12,2) NOT NULL CHECK(final_price>0),
 archived BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(end_time>appointment_time)
);
CREATE UNIQUE INDEX uq_master_start ON appointments(master_id,appointment_time) WHERE status<>'CANCELED';
CREATE INDEX ix_appointments_master_time ON appointments(master_id,appointment_time,end_time);
CREATE INDEX ix_appointments_client_time ON appointments(client_id,appointment_time DESC);
CREATE TABLE appointment_status_history (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 appointment_id BIGINT NOT NULL REFERENCES appointments(id),
 old_status VARCHAR(12), new_status VARCHAR(12) NOT NULL,
 actor_user_id BIGINT REFERENCES users(id),
 changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE sketches (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 master_id BIGINT NOT NULL REFERENCES masters(id),
 title VARCHAR(100) NOT NULL,
 image_data BYTEA NOT NULL CHECK(octet_length(image_data) BETWEEN 1 AND 5242880),
 created_date DATE NOT NULL DEFAULT CURRENT_DATE
);
CREATE TABLE reviews (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 client_id BIGINT NOT NULL REFERENCES clients(id),
 master_id BIGINT NOT NULL REFERENCES masters(id),
 rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
 comment VARCHAR(1500) NOT NULL CHECK(length(btrim(comment))>0),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(client_id,master_id)
);
CREATE TABLE waitlist_entries (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 client_id BIGINT NOT NULL REFERENCES clients(id),
 master_id BIGINT NOT NULL REFERENCES masters(id),
 service_id BIGINT NOT NULL REFERENCES services(id),
 preferred_date DATE NOT NULL,
 status VARCHAR(12) NOT NULL DEFAULT 'WAITING' CHECK(status IN ('WAITING','OFFERED','BOOKED','CANCELED')),
 offered_time TIMESTAMP,
 appointment_id BIGINT REFERENCES appointments(id),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK((status IN ('OFFERED','BOOKED') AND offered_time IS NOT NULL) OR status IN ('WAITING','CANCELED'))
);
CREATE UNIQUE INDEX uq_waitlist_active ON waitlist_entries(client_id,master_id,preferred_date) WHERE status IN ('WAITING','OFFERED');
CREATE TABLE login_sessions (
 token_hash CHAR(64) PRIMARY KEY,
 user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 expires_at TIMESTAMPTZ NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_sessions_user ON login_sessions(user_id);
CREATE TABLE security_events (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 user_id BIGINT REFERENCES users(id), event_type VARCHAR(40) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Serializing on the master row prevents concurrent bookings of overlapping intervals.
CREATE FUNCTION book_appointment(p_user BIGINT,p_master BIGINT,p_service BIGINT,p_start TIMESTAMP)
RETURNS BIGINT LANGUAGE plpgsql SET search_path=public,pg_temp AS $$
DECLARE v_client BIGINT; v_duration INTEGER; v_price NUMERIC(12,2); v_end TIMESTAMP; v_id BIGINT;
BEGIN
 SELECT id INTO v_client FROM clients WHERE user_id=p_user;
 IF v_client IS NULL THEN RAISE EXCEPTION 'Only a client may book' USING ERRCODE='42501'; END IF;
 PERFORM id FROM masters WHERE id=p_master AND active FOR UPDATE;
 IF NOT FOUND THEN RAISE EXCEPTION 'Master not found' USING ERRCODE='23503'; END IF;
 SELECT duration_minutes,base_price INTO v_duration,v_price FROM services WHERE id=p_service AND active;
 IF NOT FOUND THEN RAISE EXCEPTION 'Service not found' USING ERRCODE='23503'; END IF;
 v_end=p_start+make_interval(mins=>v_duration);
 IF p_start::date <= (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Saratov')::date
 OR p_start::time<TIME '10:00' OR v_end::time>TIME '20:00' OR v_end::date<>p_start::date
 OR EXTRACT(MINUTE FROM p_start)::int%30<>0 OR EXTRACT(SECOND FROM p_start)<>0 THEN
  RAISE EXCEPTION 'Choose a future date and a 30-minute slot between 10:00 and 20:00' USING ERRCODE='23514';
 END IF;
 IF EXISTS(SELECT 1 FROM appointments WHERE master_id=p_master AND status<>'CANCELED'
 AND appointment_time<v_end AND end_time>p_start) THEN
  RAISE EXCEPTION 'Time interval is already booked' USING ERRCODE='23P01';
 END IF;
 PERFORM set_config('salon.actor_user_id',p_user::text,true);
 INSERT INTO appointments(client_id,master_id,service_id,appointment_time,end_time,final_price)
 VALUES(v_client,p_master,p_service,p_start,v_end,v_price) RETURNING id INTO v_id;
 RETURN v_id;
END $$;

CREATE FUNCTION record_appointment_status() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
 IF TG_OP='INSERT' THEN
  INSERT INTO appointment_status_history(appointment_id,old_status,new_status,actor_user_id)
  VALUES(NEW.id,NULL,NEW.status,NULLIF(current_setting('salon.actor_user_id',true),'')::bigint);
 ELSIF NEW.status<>OLD.status THEN
  INSERT INTO appointment_status_history(appointment_id,old_status,new_status,actor_user_id)
  VALUES(NEW.id,OLD.status,NEW.status,NULLIF(current_setting('salon.actor_user_id',true),'')::bigint);
 END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER appointment_status_audit AFTER INSERT OR UPDATE OF status ON appointments
FOR EACH ROW EXECUTE FUNCTION record_appointment_status();
CREATE FUNCTION prevent_category_delete() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
 IF EXISTS(SELECT 1 FROM services WHERE category_id=OLD.id) THEN
  RAISE EXCEPTION 'Category contains services' USING ERRCODE='23503';
 END IF;
 RETURN OLD;
END $$;
CREATE TRIGGER protect_service_category BEFORE DELETE ON service_categories
FOR EACH ROW EXECUTE FUNCTION prevent_category_delete();
CREATE VIEW v_master_schedule AS
SELECT a.id,m.full_name AS master_name,c.full_name AS client_name,s.name AS service_name,
 a.appointment_time,a.end_time,a.status,a.final_price
FROM appointments a JOIN masters m ON m.id=a.master_id JOIN clients c ON c.id=a.client_id JOIN services s ON s.id=a.service_id;
CREATE VIEW v_service_statistics AS
SELECT s.id,s.name,COUNT(a.id) FILTER(WHERE a.status='COMPLETED') AS completed_count,
 COALESCE(SUM(a.final_price) FILTER(WHERE a.status='COMPLETED'),0) AS revenue
FROM services s LEFT JOIN appointments a ON a.service_id=s.id GROUP BY s.id,s.name;
