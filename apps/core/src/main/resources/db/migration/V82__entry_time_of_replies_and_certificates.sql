-- An accused's copy lists the papers as they stood on record at the signing of the report (weekly review 5 Dec 2026). A
-- notice's reply and a 63(4) certificate carry only the time the officer writes (received, signed), which may be earlier than
-- the moment they were put on record, so one put on record after the signing, dated before it, changed the copy afterwards
-- (breaker 5 Dec 2026). The moment each row is put on record is kept from now on; older rows have none (null) and are read by
-- their own time, as before.
ALTER TABLE notice_reply ADD COLUMN recorded_at timestamptz;
ALTER TABLE notice_reply ALTER COLUMN recorded_at SET DEFAULT clock_timestamp();
ALTER TABLE certificate_63_4 ADD COLUMN recorded_at timestamptz;
ALTER TABLE certificate_63_4 ALTER COLUMN recorded_at SET DEFAULT clock_timestamp();
