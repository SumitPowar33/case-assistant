"""V78: the parts of a statement a police officer asks the Magistrate to keep from the accused's copies (BNSS 193(7)),
checked straight in the database. All data is fictional."""
import psycopg
import pytest

from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)

REFUSED = (psycopg.errors.RaiseException, psycopg.errors.CheckViolation)
SAID = "Fictional words as said. A fictional neighbour was at the shop. End of the statement."
PART = "A fictional neighbour was at the shop."
ASK = ("INSERT INTO statement_exclusion(fir_id,statement_id,passage,ground,reason,recorded_by) "
       "VALUES (%s,%s,%s,%s,%s,%s) RETURNING id")
BACK = "INSERT INTO statement_exclusion_withdrawal(exclusion_id,reason,withdrawn_by) VALUES (%s,%s,%s)"
WHY = "Fictional reason for the request"


def _statement(db, fir, io, label="W1", words=SAID):
    person = one(db, "INSERT INTO person(fir_id,role,label,full_name) VALUES (%s,'witness',%s,'Fictional Person') RETURNING id", fir, label)[0]
    return one(db, """INSERT INTO witness_statement(fir_id,person_id,recorded_by,language,medium,original_text)
                      VALUES (%s,%s,%s,'en','written',%s) RETURNING id""", fir, person, io, words)[0]


def _other_fir(db, st, io):
    return one(db, """INSERT INTO fir(station_id,fir_year,fir_no,gd_entry_no,registered_at,information_received_at,contents_original,contents_language,action_taken,io_id)
                      VALUES (%s,2026,215,'GD-18','2026-08-19 11:00+05:30','2026-08-19 10:30+05:30','Demo text','en','investigate',%s) RETURNING id""", st, io)[0]


def test_only_words_of_a_statement_of_the_same_case_are_asked_to_be_left_out(db):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    one(db, ASK, fir, s, PART, "not_relevant", WHY, io)
    one(db, ASK, fir, s, SAID, "not_essential", WHY, io)   # a whole statement may be asked for
    with pytest.raises(REFUSED):   # not what the person said
        db.execute(ASK, (fir, s, "A fictional neighbour was at the bank.", "not_relevant", WHY, io))
    with pytest.raises(REFUSED):   # the words in another letter case are not the words as kept
        db.execute(ASK, (fir, s, PART.upper(), "not_relevant", WHY, io))
    with pytest.raises(REFUSED):   # a statement of another case
        db.execute(ASK, (_other_fir(db, st, io), s, PART, "not_relevant", WHY, io))


@pytest.mark.parametrize("passage,ground,reason", [
    ("Fictional", "not_relevant", WHY),            # nine characters
    ("   End     ", "not_relevant", WHY),          # spaces do not make it longer
    (PART, "embarrassing", WHY),                   # not a ground of 193(7)
    (PART, "not_relevant", "too short"),
    (PART, "not_relevant", " " * 20),
    (PART, "not_relevant", "x" * 2001),
])
def test_a_request_gives_a_part_a_ground_of_the_law_and_its_reasons(db, passage, ground, reason):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io, words=SAID + "   End     ")
    with pytest.raises(REFUSED):
        db.execute(ASK, (fir, s, passage, ground, reason, io))


def test_a_part_of_ten_characters_and_a_reason_of_ten_or_two_thousand_are_enough(db):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    one(db, ASK, fir, s, "ional word", "not_relevant", "ten chars!", io)
    one(db, ASK, fir, s, PART, "not_essential", "x" * 2000, io)


def test_a_request_is_kept_as_written_and_taken_back_once_with_a_reason(db):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    x = one(db, ASK, fir, s, PART, "not_relevant", WHY, io)[0]
    for change in ("UPDATE statement_exclusion SET reason = 'Another fictional reason' WHERE id = %s",
                   "DELETE FROM statement_exclusion WHERE id = %s"):
        with pytest.raises(REFUSED):
            db.execute(change, (x,))
    with pytest.raises(REFUSED):
        db.execute(BACK, (x, "too short", io))
    db.execute(BACK, (x, "Fictional reason to take it back", io))
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(BACK, (x, "Fictional reason to take it back again", io))
    for change in ("UPDATE statement_exclusion_withdrawal SET reason = 'Another fictional reason' WHERE exclusion_id = %s",
                   "DELETE FROM statement_exclusion_withdrawal WHERE exclusion_id = %s"):
        with pytest.raises(REFUSED):
            db.execute(change, (x,))
    # the statement itself is untouched
    assert one(db, "SELECT original_text FROM witness_statement WHERE id = %s", s)[0] == SAID
