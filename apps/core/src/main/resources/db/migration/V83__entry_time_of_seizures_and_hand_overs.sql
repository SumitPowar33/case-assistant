-- An accused's copy lists the case as it stood on record at the signing of the report (V82 did this for replies and
-- certificates). A seized item and a custody hand-over carry only the time the officer writes (seized, handed over), so
-- one put on record after the signing, dated before it, changed the copy afterwards (breaker 5 Dec 2026, open risk 1).
-- The moment each row is put on record is kept from now on; older rows have none (null) and are read by their own time,
-- as before. An arrest already keeps it (V11 recorded_at, remand_recorded_at; V14 release_recorded_at; the corrections'
-- recorded_at), read by arrest_as_of below.
ALTER TABLE evidence_item ADD COLUMN recorded_at timestamptz;
ALTER TABLE evidence_item ALTER COLUMN recorded_at SET DEFAULT clock_timestamp();
ALTER TABLE custody_event ADD COLUMN recorded_at timestamptz;          -- the row itself is append-only (V1)
ALTER TABLE custody_event ALTER COLUMN recorded_at SET DEFAULT clock_timestamp();

-- An evidence item's description may be bettered later (V28), but the moment it was put on record never changes.
CREATE FUNCTION evidence_item_recorded_kept() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.recorded_at IS DISTINCT FROM OLD.recorded_at THEN
    RAISE EXCEPTION 'the moment an evidence item was put on record does not change';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER evidence_item_recorded_kept BEFORE UPDATE ON evidence_item FOR EACH ROW EXECUTE FUNCTION evidence_item_recorded_kept();

-- The arrests as they stood on record at a moment: arrest_current (V26) with only what was put on record by then.
-- An arrest memo put on record later is left out; the newest time correction and correction recorded by then count;
-- a first remand or release added to the memo counts once it was recorded by then (and its day had come). At
-- 'infinity' it is arrest_current.
CREATE FUNCTION arrest_as_of(at timestamptz)
RETURNS TABLE (id uuid, person_id uuid, arrested_at timestamptz, first_remand_on date, max_punishment text, released_on date, release_basis text)
LANGUAGE sql STABLE AS $$
  SELECT a.id, a.person_id, coalesce(t.arrested_at, a.arrested_at),
         CASE WHEN c.id IS NOT NULL THEN c.first_remand_on
              WHEN a.first_remand_on <= ist_date(at) AND (a.remand_recorded_at IS NULL OR a.remand_recorded_at <= at) THEN a.first_remand_on END,
         coalesce(c.max_punishment, a.max_punishment),
         CASE WHEN c.id IS NOT NULL THEN c.released_on
              WHEN a.released_on <= ist_date(at) AND (a.release_recorded_at IS NULL OR a.release_recorded_at <= at) THEN a.released_on END,
         CASE WHEN c.id IS NOT NULL THEN c.release_basis
              WHEN a.released_on <= ist_date(at) AND (a.release_recorded_at IS NULL OR a.release_recorded_at <= at) THEN a.release_basis END
  FROM arrest a
  LEFT JOIN arrest_correction c ON c.arrest_id = a.id AND c.recorded_at <= at
    AND NOT EXISTS (SELECT 1 FROM arrest_correction n WHERE n.supersedes = c.id AND n.recorded_at <= at)
  LEFT JOIN arrest_time_correction t ON t.arrest_id = a.id AND t.recorded_at <= at
    AND NOT EXISTS (SELECT 1 FROM arrest_time_correction n WHERE n.supersedes = t.id AND n.recorded_at <= at)
  WHERE a.recorded_at <= at AND coalesce(t.arrested_at, a.arrested_at) <= at
$$;
