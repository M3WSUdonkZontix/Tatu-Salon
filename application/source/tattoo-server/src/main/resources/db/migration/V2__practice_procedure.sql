-- A small invoker-rights procedure for the database-access practice.
CREATE PROCEDURE update_service_name(p_id BIGINT,p_name TEXT)
LANGUAGE plpgsql SET search_path=public,pg_temp AS $$
BEGIN
 IF p_name IS NULL OR length(btrim(p_name))=0 OR length(p_name)>100 THEN
  RAISE EXCEPTION 'Invalid service name' USING ERRCODE='23514';
 END IF;
 UPDATE services SET name=btrim(p_name) WHERE id=p_id;
 IF NOT FOUND THEN RAISE EXCEPTION 'Service not found' USING ERRCODE='23503'; END IF;
END $$;
REVOKE ALL ON PROCEDURE update_service_name(BIGINT,TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION book_appointment(BIGINT,BIGINT,BIGINT,TIMESTAMP) FROM PUBLIC;
