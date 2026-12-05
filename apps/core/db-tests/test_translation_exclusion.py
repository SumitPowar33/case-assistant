"""V80: words of a statement's checked English translation marked for a standing request to leave words out of the
accused's copies, checked straight in the database. All data is fictional."""
import psycopg
import pytest

from test_accused_copy_given import REFUSED
from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)
from test_statement_exclusions import ASK, BACK, PART, WHY, _statement

ENGLISH = "I saw the van. A fictional neighbour saw nothing that evening. I went home."
WORDS = "A fictional neighbour saw nothing that evening."
MARK = "INSERT INTO translation_exclusion(exclusion_id,passage,recorded_by) VALUES (%s,%s,%s) RETURNING id"
TRANSLATE = """INSERT INTO statement_translation(statement_id,translated_text,ai_text,ai_request_id,checked_by)
               VALUES (%s,%s,%s,gen_random_uuid(),%s)"""


def _asked(db, translate=True):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    db.execute("ALTER TABLE witness_statement DISABLE TRIGGER USER")   # the fixture's statement as one made in Marathi
    db.execute("UPDATE witness_statement SET language='mr' WHERE id=%s", (s,))
    db.execute("ALTER TABLE witness_statement ENABLE TRIGGER USER")
    if translate:
        db.execute(TRANSLATE, (s, ENGLISH, ENGLISH, io))
    return io, one(db, ASK, fir, s, PART, "not_relevant", WHY, io)[0]


def test_words_of_the_checked_translation_are_marked_once_and_kept(db):
    io, x = _asked(db)
    m = one(db, MARK, x, WORDS, io)[0]
    one(db, MARK, x, "I saw the van.", io)   # another sentence may say the same
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(MARK, (x, WORDS, io))
    for change in ("UPDATE translation_exclusion SET passage='I went home.' WHERE id=%s", "DELETE FROM translation_exclusion WHERE id=%s"):
        with pytest.raises(REFUSED, match="kept as written"):
            db.execute(change, (m,))


@pytest.mark.parametrize("words", ["Words the translation does not hold.", WORDS.upper(), "I saw the  van.", "van.     ", "short one"])
def test_only_ten_or_more_characters_exactly_as_checked(db, words):
    io, x = _asked(db)
    with pytest.raises(REFUSED):
        db.execute(MARK, (x, words, io))


def test_no_translation_or_a_request_taken_back_refuses(db):
    io, x = _asked(db, translate=False)
    with pytest.raises(REFUSED):
        db.execute(MARK, (x, WORDS, io))


def test_a_request_taken_back_takes_no_more_words(db):
    io, x = _asked(db)
    db.execute(BACK, (x, WHY, io))
    with pytest.raises(REFUSED):
        db.execute(MARK, (x, WORDS, io))


def test_a_long_passage_is_still_marked_once(db):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    long = "".join(f"fictional word {i} " for i in range(900)).strip()   # longer than an index entry may be
    db.execute("ALTER TABLE witness_statement DISABLE TRIGGER USER")
    db.execute("UPDATE witness_statement SET language='mr' WHERE id=%s", (s,))
    db.execute("ALTER TABLE witness_statement ENABLE TRIGGER USER")
    db.execute(TRANSLATE, (s, long, long, io))
    x = one(db, ASK, fir, s, PART, "not_relevant", WHY, io)[0]
    one(db, MARK, x, long, io)
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(MARK, (x, long, io))


def test_the_record_of_copies_is_found_by_the_accused(db):
    assert one(db, "SELECT count(*) FROM pg_indexes WHERE indexname='accused_copy_given_person' AND schemaname=current_schema()")[0] == 1
