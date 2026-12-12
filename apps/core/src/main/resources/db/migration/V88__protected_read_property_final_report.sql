-- Weekly review 12 Dec 2026: two more answers show a protected case's typed text, which may name the victim (BNS 72,
-- POCSO 23), to the case team without a line in the log: the property register (an item's description and the words of
-- its newest hand-over: who received it, where, why) and the Final report part with its court paper (the facts in brief,
-- the evidence, the steps' notes, the seized items). Both are logged like the other typed texts (court, search, lab, money).
ALTER TABLE protected_read DROP CONSTRAINT protected_read_what_check;
ALTER TABLE protected_read ADD CONSTRAINT protected_read_what_check CHECK (what IN ('people', 'fir_text', 'complaint', 'complaint_list', 'diary', 'statements', 'court', 'search', 'lab', 'money', 'property', 'final_report'));
