-- The custody log is always read by item (the property register, the case property movement screen, the final report's
-- custody sequence), newest hand-over first. Without an index each item looked up read the whole log. No row changes.
CREATE INDEX custody_event_item ON custody_event (item_id, at DESC, id DESC);
