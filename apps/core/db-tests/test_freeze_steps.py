"""V69 (weekly review 28 Nov 2026: no database test had the freeze rules): a freeze step belongs to a BNSS 106 notice that
was sent, its date is between the day the notice was issued and today (India time), a release follows a report, each kind
once, and every step is kept as written. The report to the Magistrate is a deadline until it is recorded. Fictional data."""
import psycopg
import pytest

from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)

STEP = "INSERT INTO freeze_step(notice_id,kind,on_date,reference,reason,recorded_by) VALUES (%s,%s,ist_date(now()) + %s,%s,%s,%s) RETURNING id"
WHY = "Order of the Magistrate to release the account"


def notice(db, fir, io, kind="BNSS_106", status="sent", issued="now() - interval '2 days'"):
    return one(db, f"""INSERT INTO notice (fir_id, kind, addressee, items_requested, body, issued_at, status, signed_by)
                       VALUES (%s,%s,'Fictional Bank',ARRAY['Debit freeze of a/c XXXX1234'],'b',{issued},%s,%s) RETURNING id""",
               fir, kind, status, io)[0]


def refused(db, text, *args):
    with pytest.raises(psycopg.errors.RaiseException, match=text):
        db.execute(STEP, args)


def test_a_step_belongs_to_a_sent_bnss_106_notice(db):
    st, io, fir = seed_case(db)
    refused(db, "BNSS 106 notice that was sent", notice(db, fir, io, kind="BNSS_94"), "reported", 0, "Court of JMFC", None, io)
    refused(db, "BNSS 106 notice that was sent", notice(db, fir, io, status="draft"), "reported", 0, "Court of JMFC", None, io)
    refused(db, "BNSS 106 notice that was sent", notice(db, fir, io, status="cancelled"), "reported", 0, "Court of JMFC", None, io)
    one(db, STEP, notice(db, fir, io), "reported", 0, "Court of JMFC", None, io)


def test_the_date_is_between_the_issue_day_and_today(db):
    st, io, fir = seed_case(db)
    n = notice(db, fir, io)
    refused(db, "between the day the notice was issued and today", n, "reported", -3, "Court of JMFC", None, io)
    refused(db, "between the day the notice was issued and today", n, "reported", 1, "Court of JMFC", None, io)
    one(db, STEP, n, "reported", -2, "Court of JMFC", None, io)   # the day of issue itself


def test_a_release_follows_a_report_each_once_with_its_reason_and_both_are_kept(db):
    st, io, fir = seed_case(db)
    n = notice(db, fir, io)
    assert one(db, "SELECT count(*) FROM case_deadline WHERE fir_id = %s AND kind = 'freeze_report'", fir)[0] == 1
    refused(db, "report to the Magistrate before the release", n, "released", 0, "Order 12/2026", WHY, io)
    one(db, STEP, notice(db, fir, io), "reported", 0, "Court of JMFC", None, io)
    refused(db, "report to the Magistrate before the release", n, "released", 0, "Order 12/2026", WHY, io)   # another freeze's report is not this one's
    reported = one(db, STEP, n, "reported", 0, "Court of JMFC", None, io)[0]
    assert one(db, "SELECT count(*) FROM case_deadline WHERE fir_id = %s AND kind = 'freeze_report'", fir)[0] == 0
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(STEP, (n, "reported", 0, "Court of JMFC", None, io))
    with pytest.raises(psycopg.errors.CheckViolation):
        db.execute(STEP, (n, "released", 0, "Order 12/2026", None, io))   # a release says why
    released = one(db, STEP, n, "released", 0, "Order 12/2026", WHY, io)[0]
    for step in (reported, released):
        with pytest.raises(psycopg.errors.RaiseException, match="kept"):
            db.execute("UPDATE freeze_step SET reference = 'Changed later' WHERE id = %s", (step,))
        with pytest.raises(psycopg.errors.RaiseException, match="kept"):
            db.execute("DELETE FROM freeze_step WHERE id = %s", (step,))


def test_the_report_is_due_the_day_after_the_issue_or_the_same_day_by_unit_policy(db):
    """BNSS 106(3): the seizure is reported to the Magistrate forthwith; nationally by the next day (policy freeze_report_days
    = 1), and a unit may make it the same day (0). Session 177: `scripts/mutate_legal_sql.py` changed the national 1 to 2 and
    no test noticed."""
    st, io, fir = seed_case(db)
    notice(db, fir, io, issued="'2026-08-20 23:30+05:30'")   # late in the evening in India: 18:00 UTC, still the 20th there
    due = "SELECT due_on FROM case_deadline WHERE fir_id = %s AND kind = 'freeze_report'"
    assert str(one(db, due, fir)[0]) == "2026-08-21"
    db.execute("""INSERT INTO policy_setting(level,state_code,station_id,key,value,reason,set_by)
                  VALUES ('station','IN',%s,'freeze_report_days',0,'Fictional order 4 of 2026',%s)""", (st, io))
    assert str(one(db, due, fir)[0]) == "2026-08-20"
