-- BNSS 193(7) (CrPC 173(6)): where a part of a witness's statement is not relevant, or disclosing it to the accused is
-- not essential in the interests of justice and is inexpedient in the public interest, the police officer marks that part
-- and asks the Magistrate to leave it out of the accused's copies, giving reasons. The part is kept here word for word:
-- the statement itself is never changed. A request is kept as written; it is taken back only by a second row with a
-- reason. The accused's copies (BNSS 193(8), 230) leave out every part whose request still stands.

CREATE TABLE statement_exclusion (
  id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  fir_id       uuid NOT NULL REFERENCES fir(id),
  statement_id uuid NOT NULL REFERENCES witness_statement(id),
  passage      text NOT NULL CHECK (char_length(btrim(passage)) >= 10),
  ground       text NOT NULL CHECK (ground IN ('not_relevant', 'not_essential')),
  reason       text NOT NULL CHECK (char_length(btrim(reason)) >= 10 AND char_length(reason) <= 2000),
  recorded_by  uuid NOT NULL REFERENCES app_user(id),
  recorded_at  timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX statement_exclusion_case ON statement_exclusion (fir_id, recorded_at);

CREATE TABLE statement_exclusion_withdrawal (
  exclusion_id uuid PRIMARY KEY REFERENCES statement_exclusion(id),
  reason       text NOT NULL CHECK (char_length(btrim(reason)) >= 10 AND char_length(reason) <= 2000),
  withdrawn_by uuid NOT NULL REFERENCES app_user(id),
  withdrawn_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE FUNCTION statement_exclusion_check() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM witness_statement s
                 WHERE s.id = NEW.statement_id AND s.fir_id = NEW.fir_id AND position(NEW.passage IN s.original_text) > 0) THEN
    RAISE EXCEPTION 'the part to leave out must be words of a statement of this case, exactly as kept' USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER statement_exclusion_checked BEFORE INSERT ON statement_exclusion FOR EACH ROW EXECUTE FUNCTION statement_exclusion_check();
CREATE TRIGGER statement_exclusion_kept BEFORE UPDATE OR DELETE ON statement_exclusion FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();
CREATE TRIGGER statement_exclusion_withdrawal_kept BEFORE UPDATE OR DELETE ON statement_exclusion_withdrawal FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();
