-- BNSS 193(7) and a checked English translation (V52): where words of a statement are asked to be left out of the
-- accused's copies, the officer also marks the words of the translation that say the same. The server takes those out
-- of every text of a copy too, and a translation goes into a copy only once each standing request on its statement has
-- its words marked in it. The translation itself is never changed. A marking is kept as written: one that is wrong is
-- undone by taking the request back and asking again.

CREATE TABLE translation_exclusion (
  id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  exclusion_id uuid NOT NULL REFERENCES statement_exclusion(id),
  passage      text NOT NULL CHECK (char_length(btrim(passage)) >= 10 AND char_length(passage) <= 20000),
  recorded_by  uuid NOT NULL REFERENCES app_user(id),
  recorded_at  timestamptz NOT NULL DEFAULT clock_timestamp()
);
-- the same words are marked once for a request, also under two saves at once (a hash: a passage may be longer than an index entry)
CREATE UNIQUE INDEX translation_exclusion_once ON translation_exclusion (exclusion_id, md5(passage));

CREATE FUNCTION translation_exclusion_check() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM statement_exclusion e JOIN statement_translation t ON t.statement_id = e.statement_id
                 WHERE e.id = NEW.exclusion_id AND position(NEW.passage IN t.translated_text) > 0
                   AND NOT EXISTS (SELECT 1 FROM statement_exclusion_withdrawal w WHERE w.exclusion_id = e.id)) THEN
    RAISE EXCEPTION 'the words marked must stand exactly in the checked translation of the statement of a standing request'
      USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER translation_exclusion_checked BEFORE INSERT ON translation_exclusion FOR EACH ROW EXECUTE FUNCTION translation_exclusion_check();
CREATE TRIGGER translation_exclusion_kept BEFORE UPDATE OR DELETE ON translation_exclusion FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();

-- the check of a copy record searches by the accused (V79)
CREATE INDEX accused_copy_given_person ON accused_copy_given (person_id);
