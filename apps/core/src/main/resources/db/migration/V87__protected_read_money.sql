-- The reason a bank hold was released is typed text; on a protected case it may name the victim (BNS 72, POCSO 23), so
-- showing it on the Money trail is logged like the other typed texts (search, lab).
ALTER TABLE protected_read DROP CONSTRAINT protected_read_what_check;
ALTER TABLE protected_read ADD CONSTRAINT protected_read_what_check CHECK (what IN ('people', 'fir_text', 'complaint', 'complaint_list', 'diary', 'statements', 'court', 'search', 'lab', 'money'));
