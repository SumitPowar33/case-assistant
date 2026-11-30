"""V77: the custody log has an index by item, newest hand-over first; the log itself is as before. All data is fictional."""
from test_schema import db, one  # noqa: F401  (db is the fixture)


def test_the_custody_log_is_indexed_by_item_newest_first(db):
    definition = one(db, "SELECT indexdef FROM pg_indexes WHERE tablename = 'custody_event' AND indexname = 'custody_event_item'")[0]
    assert "(item_id, at DESC, id DESC)" in definition
    assert "UNIQUE" not in definition   # two hand-overs of one item at one moment stay two rows
