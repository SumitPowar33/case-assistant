-- The record of a copy (V79) did not say whether the checked English translations of statements (V80) were in it. The
-- officer says yes or no; the app keeps no copy of the paper and infers nothing. Older records say nothing (null).
ALTER TABLE accused_copy_given ADD COLUMN with_translations boolean;

ALTER TABLE accused_copy_given_withdrawal DROP CONSTRAINT accused_copy_given_withdrawal_reason_check,
  ADD CONSTRAINT accused_copy_given_withdrawal_reason_check
  CHECK (reason IN ('wrong_accused', 'wrong_day', 'wrong_receiver', 'not_given', 'wrong_translation'));

-- A copy of the app can hold a translation only where the report is signed, a statement of that report has a translation
-- checked by the signing, and the case neither protects an identity nor masks a person (such a copy is the index only).
CREATE FUNCTION copy_may_hold_translations(f uuid) RETURNS boolean LANGUAGE sql STABLE AS $$
  SELECT EXISTS (SELECT 1 FROM final_report_draft r
                 JOIN witness_statement s ON s.fir_id = r.fir_id AND s.recorded_at <= r.updated_at
                 JOIN statement_translation t ON t.statement_id = s.id AND t.checked_at <= r.updated_at
                 WHERE r.fir_id = f AND r.status = 'signed')
     AND NOT identity_protected_case(f)
     AND NOT EXISTS (SELECT 1 FROM person p WHERE p.fir_id = f AND p.identity_masked)
$$;

CREATE FUNCTION accused_copy_given_translations() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.with_translations AND NOT copy_may_hold_translations(NEW.fir_id) THEN
    RAISE EXCEPTION 'no checked translation can be in a copy of this case' USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;
-- after accused_copy_given_checked: triggers run in the order of their names
CREATE TRIGGER accused_copy_given_translated BEFORE INSERT ON accused_copy_given FOR EACH ROW EXECUTE FUNCTION accused_copy_given_translations();
