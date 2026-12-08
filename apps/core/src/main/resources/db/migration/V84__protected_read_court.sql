-- A case's court record names the witnesses summoned, and on a protected case one of them may be the victim
-- (BNS 72, POCSO 23): reading it is logged as the diary and the statements are.
ALTER TABLE protected_read DROP CONSTRAINT protected_read_what_check;
ALTER TABLE protected_read ADD CONSTRAINT protected_read_what_check CHECK (what IN ('people', 'fir_text', 'complaint', 'complaint_list', 'diary', 'statements', 'court'));
