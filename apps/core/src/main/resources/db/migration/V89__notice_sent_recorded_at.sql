-- An accused's copy lists the papers as they stood on record at the signing of the report (V82, V83). A notice made in
-- the app carries only the time of issue the officer writes when it is sent, so a draft sent after the signing, dated
-- before it, changed the copy afterwards (weekly review 12 Dec 2026). The moment a notice is put on record as sent is
-- kept from now on: at its insert (a notice made already sent, a follow-up) and when a draft is sent; it never changes.
-- Older rows have none (null) and are read by their time of issue, as before.
ALTER TABLE notice ADD COLUMN sent_recorded_at timestamptz;
ALTER TABLE notice ALTER COLUMN sent_recorded_at SET DEFAULT clock_timestamp();

CREATE FUNCTION notice_sent_recorded() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF OLD.status = 'draft' AND NEW.status <> 'draft' THEN
    NEW.sent_recorded_at := clock_timestamp();
  ELSIF NEW.sent_recorded_at IS DISTINCT FROM OLD.sent_recorded_at THEN
    RAISE EXCEPTION 'the moment a notice was put on record as sent does not change';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER notice_sent_recorded BEFORE UPDATE ON notice FOR EACH ROW EXECUTE FUNCTION notice_sent_recorded();

-- The release of a bank hold is read by its case too (reviewer 11 Dec 2026): an index of its own.
CREATE INDEX money_hold_release_fir ON money_hold_release (fir_id);
