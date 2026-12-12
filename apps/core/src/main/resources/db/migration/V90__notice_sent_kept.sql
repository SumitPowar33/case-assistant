-- Breaker 12 Dec 2026, on V89: the moment a notice is put on record as sent decides whether it is in an accused's copy, so
-- it must be the database's own. A sent notice put back to draft and sent again got a later moment; an insert could write
-- any moment, or none (read as an older row, by the day of issue the officer typed); and the day of issue of a sent notice
-- could still be changed. The app does none of these (a draft is sent once, RecordsController), so nothing it does changes.
CREATE OR REPLACE FUNCTION notice_sent_recorded() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF TG_OP = 'INSERT' THEN
    NEW.sent_recorded_at := clock_timestamp();
  ELSIF OLD.status = 'draft' AND NEW.status <> 'draft' THEN
    NEW.sent_recorded_at := clock_timestamp();
  ELSIF OLD.status <> 'draft' AND NEW.status = 'draft' THEN
    RAISE EXCEPTION 'a sent notice does not go back to draft';
  ELSIF OLD.status <> 'draft' AND NEW.issued_at IS DISTINCT FROM OLD.issued_at THEN
    RAISE EXCEPTION 'the day of issue of a sent notice does not change';
  ELSIF NEW.sent_recorded_at IS DISTINCT FROM OLD.sent_recorded_at THEN
    RAISE EXCEPTION 'the moment a notice was put on record as sent does not change';
  END IF;
  RETURN NEW;
END $$;
DROP TRIGGER notice_sent_recorded ON notice;
CREATE TRIGGER notice_sent_recorded BEFORE INSERT OR UPDATE ON notice FOR EACH ROW EXECUTE FUNCTION notice_sent_recorded();
