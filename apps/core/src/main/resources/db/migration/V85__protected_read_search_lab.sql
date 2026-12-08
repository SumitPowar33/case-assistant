-- A search and seizure memo names witnesses with their addresses and the place searched, and a lab or medical request
-- has a typed subject and notes; on a protected case these may name the victim (BNS 72, POCSO 23): reading them is
-- logged as the court record is.
ALTER TABLE protected_read DROP CONSTRAINT protected_read_what_check;
ALTER TABLE protected_read ADD CONSTRAINT protected_read_what_check CHECK (what IN ('people', 'fir_text', 'complaint', 'complaint_list', 'diary', 'statements', 'court', 'search', 'lab'));
