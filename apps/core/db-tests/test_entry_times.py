"""V82: the moment a notice's reply and a 63(4) certificate are put on record, kept beside the time the officer writes, so an
accused's copy can leave out what was put on record after the signing. All data is fictional."""
import psycopg
import pytest

from test_schema import MIGRATIONS, URL, db, one, seed_case  # noqa: F401  (db is the fixture)

V82 = next(m for m in MIGRATIONS if m.name.startswith("V82__"))
H = "a" * 64


def _item(db, fir):
    return one(db, """INSERT INTO evidence_item(fir_id,label,description,kind,seized_at,seizure_memo,sha256)
                      VALUES (%s,'214/E-01','Fictional phone','electronic','2026-08-19 10:00+05:30','N-01',%s) RETURNING id""", fir, H)[0]


def _notice(db, fir, io):
    return one(db, """INSERT INTO notice(fir_id,kind,addressee,items_requested,body,status,signed_by,issued_at)
                      VALUES (%s,'BNSS_94','Fictional Bank','{statement}','Fictional demand.','sent',%s,'2026-08-19 10:00+05:30') RETURNING id""", fir, io)[0]


CERT = """INSERT INTO certificate_63_4(item_id,part,signer_name,device_type,hash_algo,hash_value,signed_at,place)
          VALUES (%s,'A','Fictional signer','mobile phone','SHA256',%s,'2026-08-20 10:00+05:30','Fictional Station') RETURNING id"""
REPLY = "INSERT INTO notice_reply(notice_id,received_at,channel) VALUES (%s,'2026-08-21 10:00+05:30','email') RETURNING id"


def test_a_new_reply_and_certificate_carry_the_moment_they_were_put_on_record_which_cannot_be_changed(db):
    st, io, fir = seed_case(db)
    reply = one(db, REPLY, _notice(db, fir, io))[0]
    cert = one(db, CERT, _item(db, fir), H)[0]
    for table, row in (("notice_reply", reply), ("certificate_63_4", cert)):
        at = one(db, f"SELECT recorded_at FROM {table} WHERE id=%s", row)[0]
        assert at is not None and one(db, "SELECT %s > now() - interval '1 minute'", at)[0]   # now, not the day written on it
        with pytest.raises(psycopg.errors.RaiseException):
            db.execute(f"UPDATE {table} SET recorded_at = '2026-08-01' WHERE id=%s", (row,))


def test_rows_made_before_the_migration_say_nothing_of_when_they_were_put_on_record():
    conn = psycopg.connect(URL, autocommit=True)
    schema = "t_v82"
    conn.execute(f"DROP SCHEMA IF EXISTS {schema} CASCADE")
    conn.execute(f"CREATE SCHEMA {schema}")
    conn.execute(f"SET search_path TO {schema}, public")
    try:
        for m in MIGRATIONS[:MIGRATIONS.index(V82)]:
            conn.execute(m.read_text())
        st, io, fir = seed_case(conn)
        reply = one(conn, REPLY, _notice(conn, fir, io))[0]
        cert = one(conn, CERT, _item(conn, fir), H)[0]
        conn.execute(V82.read_text())
        # null, never the moment of the migration (that would put every older reply after every older signing)
        assert one(conn, "SELECT recorded_at FROM notice_reply WHERE id=%s", reply)[0] is None
        assert one(conn, "SELECT recorded_at FROM certificate_63_4 WHERE id=%s", cert)[0] is None
    finally:
        conn.execute(f"DROP SCHEMA {schema} CASCADE")
        conn.close()
