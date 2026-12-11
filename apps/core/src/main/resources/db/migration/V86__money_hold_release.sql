-- Release of a bank hold (item 13f left-over, question 2 of session 68): the bank unfreezes, or a court orders release. It is a
-- new kept row naming the hold, the day and the reason; the hold itself stays as it was written. A hold is released once, not
-- before it was put and not after today. Held amounts that are released stop counting as held (MoneyTrailController,
-- MoneyHoldController, FreezeController).
ALTER TABLE money_hold ADD CONSTRAINT money_hold_id_fir UNIQUE (id, fir_id);

CREATE TABLE money_hold_release (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  fir_id      uuid NOT NULL REFERENCES fir(id) ON DELETE CASCADE,
  hold_id     uuid NOT NULL UNIQUE,
  released_on date NOT NULL,
  reason      text NOT NULL CHECK (length(btrim(reason)) BETWEEN 3 AND 1000),
  recorded_by uuid NOT NULL REFERENCES app_user(id),
  recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
  FOREIGN KEY (hold_id, fir_id) REFERENCES money_hold(id, fir_id)
);

CREATE FUNCTION money_hold_release_fits() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.released_on < (SELECT held_on FROM money_hold WHERE id = NEW.hold_id) THEN
    RAISE EXCEPTION 'A hold cannot be released before the day it was put';
  END IF;
  IF NEW.released_on > ist_date(clock_timestamp()) THEN
    RAISE EXCEPTION 'The release date cannot be in the future';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER money_hold_release_fits BEFORE INSERT ON money_hold_release FOR EACH ROW EXECUTE FUNCTION money_hold_release_fits();
CREATE TRIGGER money_hold_release_kept BEFORE UPDATE OR DELETE ON money_hold_release FOR EACH ROW EXECUTE FUNCTION forbid_change_kept();
