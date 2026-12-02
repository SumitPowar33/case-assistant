-- BNSS 193(8) and 230 (CrPC 173(7) and 207): the police submit a copy of the final report and its papers for each
-- accused to the Magistrate, who furnishes it to the accused. The case team keeps which accused's copy went to the court,
-- or was handed to the accused, and on which day. No free text and no deadline: the 14 days of section 230 run from the
-- accused's production or appearance in court, which the app does not record. A record is kept as written; it is taken
-- back only by a second row with a reason from the list.

CREATE TABLE accused_copy_given (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  fir_id      uuid NOT NULL REFERENCES fir(id),
  person_id   uuid NOT NULL REFERENCES person(id),
  given_to    text NOT NULL CHECK (given_to IN ('court', 'accused')),
  given_on    date NOT NULL,
  recorded_by uuid NOT NULL REFERENCES app_user(id),
  recorded_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX accused_copy_given_case ON accused_copy_given (fir_id, recorded_at);

CREATE TABLE accused_copy_given_withdrawal (
  given_id     uuid PRIMARY KEY REFERENCES accused_copy_given(id),
  reason       text NOT NULL CHECK (reason IN ('wrong_accused', 'wrong_day', 'wrong_receiver', 'not_given')),
  withdrawn_by uuid NOT NULL REFERENCES app_user(id),
  withdrawn_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE FUNCTION accused_copy_given_check() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE signed_on date;
BEGIN
  -- one writer at a time for one accused, so the check for the same record below sees what another has just kept
  PERFORM 1 FROM person WHERE id = NEW.person_id AND fir_id = NEW.fir_id AND role = 'accused' FOR NO KEY UPDATE;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'a copy is recorded only for an accused of this case' USING ERRCODE = 'check_violation';
  END IF;
  -- a signed report is never changed again, so its last change is the signing
  SELECT ist_date(updated_at) INTO signed_on FROM final_report_draft WHERE fir_id = NEW.fir_id AND status = 'signed';
  IF signed_on IS NULL THEN
    RAISE EXCEPTION 'a copy is recorded only once the final report is signed' USING ERRCODE = 'check_violation';
  END IF;
  IF NEW.given_on < signed_on OR NEW.given_on > ist_date(clock_timestamp()) THEN
    RAISE EXCEPTION 'the day of a copy lies between the signing of the report and today' USING ERRCODE = 'check_violation';
  END IF;
  IF EXISTS (SELECT 1 FROM accused_copy_given g WHERE g.person_id = NEW.person_id AND g.given_to = NEW.given_to AND g.given_on = NEW.given_on
             AND NOT EXISTS (SELECT 1 FROM accused_copy_given_withdrawal w WHERE w.given_id = g.id)) THEN
    RAISE EXCEPTION 'this copy is already recorded' USING ERRCODE = 'unique_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER accused_copy_given_checked BEFORE INSERT ON accused_copy_given FOR EACH ROW EXECUTE FUNCTION accused_copy_given_check();
CREATE TRIGGER accused_copy_given_kept BEFORE UPDATE OR DELETE ON accused_copy_given FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();
CREATE TRIGGER accused_copy_given_withdrawal_kept BEFORE UPDATE OR DELETE ON accused_copy_given_withdrawal FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();

-- Two saves at the same instant could keep the same request to leave words out twice (V78); taking one back then left the
-- other standing. One writer at a time for one statement, and one standing request for the same words.
CREATE FUNCTION statement_exclusion_once() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  PERFORM 1 FROM witness_statement WHERE id = NEW.statement_id FOR NO KEY UPDATE;
  IF EXISTS (SELECT 1 FROM statement_exclusion e WHERE e.statement_id = NEW.statement_id AND e.passage = NEW.passage
             AND NOT EXISTS (SELECT 1 FROM statement_exclusion_withdrawal w WHERE w.exclusion_id = e.id)) THEN
    RAISE EXCEPTION 'these words of the statement are already asked to be left out' USING ERRCODE = 'unique_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER statement_exclusion_single BEFORE INSERT ON statement_exclusion FOR EACH ROW EXECUTE FUNCTION statement_exclusion_once();
