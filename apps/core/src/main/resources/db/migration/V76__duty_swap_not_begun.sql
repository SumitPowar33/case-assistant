-- Weekly review of 28 Nov 2026: a duty could be swapped until the end of its day, so a morning duty that had already been
-- served could be exchanged in the evening, and the roster would then show the colleague on duty that morning. A duty can
-- be swapped only until its shift begins (India time; the hours are those of the roster: morning 6, evening 14, night 22).
-- A waiting request lapses at the same moment, as before when its day passed.
CREATE OR REPLACE FUNCTION duty_swappable(entry uuid) RETURNS boolean LANGUAGE sql STABLE AS $$
  SELECT EXISTS (SELECT 1 FROM duty_assignment a WHERE a.id = entry AND a.kind = 'duty'
                 AND (a.on_date + CASE a.shift WHEN 'morning' THEN time '06:00' WHEN 'evening' THEN time '14:00' ELSE time '22:00' END)
                     AT TIME ZONE 'Asia/Kolkata' > now()
                 AND NOT EXISTS (SELECT 1 FROM duty_assignment_cancel c WHERE c.assignment_id = a.id))
$$;
