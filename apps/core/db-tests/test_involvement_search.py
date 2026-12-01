"""V67: each check of earlier records is kept as written, with who checked which person of which case and how many
records were found. Fictional data."""
import psycopg
import pytest

from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)

SEARCH = "INSERT INTO involvement_search(searcher,fir_id,person_id,matches) VALUES (%s,%s,%s,%s)"


def accused(db, fir):
    return one(db, "INSERT INTO person(fir_id,role,label,full_name) VALUES (%s,'accused','A1','Fictional Accused') RETURNING id", fir)[0]


def test_a_check_is_kept_with_a_count_that_is_not_negative(db):
    st, io, fir = seed_case(db)
    person = accused(db, fir)
    db.execute(SEARCH, (io, fir, person, 0))
    with pytest.raises(psycopg.errors.CheckViolation):
        db.execute(SEARCH, (io, fir, person, -1))
    for missing in ((None, fir, person, 0), (io, None, person, 0), (io, fir, None, 0), (io, fir, person, None)):
        with pytest.raises(psycopg.errors.NotNullViolation):
            db.execute(SEARCH, missing)
    assert one(db, "SELECT searcher, matches, at IS NOT NULL FROM involvement_search") == (io, 0, True)


@pytest.mark.parametrize("sql", ["UPDATE involvement_search SET matches=0", "DELETE FROM involvement_search"])
def test_a_check_cannot_be_changed_or_removed(db, sql):
    st, io, fir = seed_case(db)
    db.execute(SEARCH, (io, fir, accused(db, fir), 3))
    with pytest.raises(psycopg.errors.RaiseException, match="kept as written"):
        db.execute(sql)
    assert one(db, "SELECT matches FROM involvement_search") == (3,)
