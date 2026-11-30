"""V68: call records are loaded once per electronic item of the same case, their lines are well formed, and the file, its
lines and the log of reads are kept as written. Fictional data."""
import psycopg
import pytest

from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)

FILE = ("INSERT INTO cdr_file(fir_id,evidence_item_id,target,filename,lines,skipped,loaded_by) "
        "VALUES (%s,%s,%s,%s,%s,%s,%s) RETURNING id")
CALL = ("INSERT INTO cdr_call(file_id,line,other,at,duration_s,direction,kind,cell,imei) "
        "VALUES (%s,%s,%s,now(),%s,%s,%s,%s,%s)")


def item(db, fir, label="E-01"):
    return one(db, "INSERT INTO evidence_item(fir_id,label,description,kind,seized_at,seizure_memo,sha256) "
                   "VALUES (%s,%s,'Fictional record file','electronic',now(),'SM-1',repeat('a',64)) RETURNING id", fir, label)[0]


def loaded(db):
    st, io, fir = seed_case(db)
    e = item(db, fir)
    f = one(db, FILE, fir, e, "9000000000", "fictional.csv", 1, 0, io)[0]
    db.execute(CALL, (f, 2, "9000000001", 60, "in", "call", "CELL-1", "000000000000000"))
    db.execute("INSERT INTO cdr_read(reader,fir_id,files) VALUES (%s,%s,1)", (io, fir))
    return st, io, fir, e, f


def test_one_load_per_item_and_only_for_an_item_of_the_same_case(db):
    st, io, fir, e, f = loaded(db)
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(FILE, (fir, e, "9000000000", "again.csv", 1, 0, io))
    other = one(db, """INSERT INTO fir(station_id,fir_year,fir_no,gd_entry_no,registered_at,information_received_at,
                       contents_original,contents_language,action_taken,io_id)
                       VALUES (%s,2026,215,'GD-18',now(),now(),'Fictional','en','investigate',%s) RETURNING id""", st, io)[0]
    with pytest.raises(psycopg.errors.ForeignKeyViolation):
        db.execute(FILE, (fir, item(db, other), "9000000000", "other.csv", 1, 0, io))


@pytest.mark.parametrize("target,filename,lines,skipped", [
    ("900000000", "f.csv", 1, 0), ("90000000000", "f.csv", 1, 0), ("+919000000000", "f.csv", 1, 0),
    ("9000000000", "  ", 1, 0), ("9000000000", "f" * 201, 1, 0), ("9000000000", "f.csv", 0, 0), ("9000000000", "f.csv", 1, -1)])
def test_a_file_names_a_ten_digit_target_a_file_name_and_its_counts(db, target, filename, lines, skipped):
    st, io, fir = seed_case(db)
    with pytest.raises(psycopg.errors.CheckViolation):
        db.execute(FILE, (fir, item(db, fir), target, filename, lines, skipped, io))


@pytest.mark.parametrize("line,other,duration,direction,kind,cell,imei", [
    (0, "9000000001", 1, "in", "call", None, None), (3, "", 1, "in", "call", None, None), (3, "9" * 41, 1, "in", "call", None, None),
    (3, "9000000001", -1, "in", "call", None, None), (3, "9000000001", 1, "both", "call", None, None),
    (3, "9000000001", 1, "in", "data", None, None), (3, "9000000001", 1, "in", "call", "c" * 61, None),
    (3, "9000000001", 1, "in", "call", None, "1" * 21)])
def test_a_line_of_the_records_is_well_formed(db, line, other, duration, direction, kind, cell, imei):
    *_, f = loaded(db)
    with pytest.raises(psycopg.errors.CheckViolation):
        db.execute(CALL, (f, line, other, duration, direction, kind, cell, imei))


def test_a_line_of_the_file_is_kept_once(db):
    *_, f = loaded(db)
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(CALL, (f, 2, "9000000002", 1, "out", "sms", None, None))
    db.execute(CALL, (f, 3, "9000000002", 0, "out", "sms", None, None))


@pytest.mark.parametrize("sql", [
    "UPDATE cdr_file SET filename='x'", "DELETE FROM cdr_file", "UPDATE cdr_call SET other='9000000009'", "DELETE FROM cdr_call",
    "UPDATE cdr_read SET files=0", "DELETE FROM cdr_read"])
def test_the_file_its_lines_and_the_reads_are_kept_as_written(db, sql):
    loaded(db)
    with pytest.raises(psycopg.errors.RaiseException, match="kept as written"):
        db.execute(sql)


def test_a_read_counts_no_less_than_nothing(db):
    st, io, fir = seed_case(db)
    db.execute("INSERT INTO cdr_read(reader,fir_id,files) VALUES (%s,%s,0)", (io, fir))
    with pytest.raises(psycopg.errors.CheckViolation):
        db.execute("INSERT INTO cdr_read(reader,fir_id,files) VALUES (%s,%s,-1)", (io, fir))
