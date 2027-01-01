CREATE TABLE IF NOT EXISTS codes (
  device  TEXT PRIMARY KEY,
  code    TEXT NOT NULL UNIQUE,
  created INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS redemptions (
  friend   TEXT PRIMARY KEY,   -- one invite code per phone, ever
  inviter  TEXT NOT NULL,
  rewarded INTEGER NOT NULL,   -- 0 when the inviter was already over the limit
  claimed  INTEGER NOT NULL,
  created  INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS redemptions_inviter ON redemptions (inviter);
-- How many times a shared link was opened, per code (a count and the last time; nothing about who opened it).
CREATE TABLE IF NOT EXISTS clicks (
  code TEXT PRIMARY KEY,
  n    INTEGER NOT NULL,
  last INTEGER NOT NULL
);

-- Every way a person is recognised, each pointing at the one id their code and rewards are kept under.
-- key is "hw:" (the phone's own id), "ac:" (the Google account's id) or "dv:" (this install's random id), each one a one-way hash
-- (made by the app, then again with a secret by the Worker when ID_PEPPER is set). A reinstall brings a new "dv:" key but the same
-- "hw:" key, so the person keeps their code and cannot start over as a new friend. Nothing here can be turned back into an id or an email.
CREATE TABLE IF NOT EXISTS idents (
  key    TEXT PRIMARY KEY,
  device TEXT NOT NULL
);

-- Circle (src/circle.js). acct is a one-way hash of the Google account's id; no email is kept. Daily numbers are deleted after three weeks.
CREATE TABLE IF NOT EXISTS people (
  id      TEXT PRIMARY KEY,
  acct    TEXT NOT NULL UNIQUE,
  name    TEXT NOT NULL,
  created INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS sessions (
  token  TEXT PRIMARY KEY,     -- a hash of the session, never the session itself
  person TEXT NOT NULL,
  seen   INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS sessions_person ON sessions (person);
CREATE TABLE IF NOT EXISTS circles (
  id      TEXT PRIMARY KEY,
  name    TEXT NOT NULL,
  code    TEXT NOT NULL UNIQUE,
  owner   TEXT NOT NULL,
  size    INTEGER NOT NULL,    -- how many may be in it
  created INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS members (
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  joined TEXT NOT NULL,        -- the day, as the phone had it
  score  INTEGER NOT NULL,     -- 1: shares the daily score in this circle
  hours  INTEGER NOT NULL,     -- 1: shares study hours in this circle
  paused TEXT NOT NULL,        -- the days sharing was paused, "2026-12-24,2026-12-26"
  PRIMARY KEY (circle, person)
);
CREATE INDEX IF NOT EXISTS members_person ON members (person);
CREATE TABLE IF NOT EXISTS days (
  person TEXT NOT NULL,
  day    TEXT NOT NULL,
  score  INTEGER NOT NULL,     -- -1: a day off, or not shared
  plan   INTEGER NOT NULL,
  focus  INTEGER NOT NULL,
  study  INTEGER NOT NULL,     -- minutes
  PRIMARY KEY (person, day)
);
CREATE INDEX IF NOT EXISTS days_day ON days (day);
CREATE TABLE IF NOT EXISTS removed (
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS blocks (
  person TEXT NOT NULL,
  other  TEXT NOT NULL,
  PRIMARY KEY (person, other)
);
CREATE TABLE IF NOT EXISTS reports (
  id          TEXT PRIMARY KEY,
  circle      TEXT NOT NULL,
  circle_name TEXT NOT NULL,
  person      TEXT NOT NULL,   -- '' when the circle itself was reported
  person_name TEXT NOT NULL,
  why         TEXT NOT NULL,
  by          TEXT NOT NULL,
  created     INTEGER NOT NULL
);

-- Live study. A row in live_share: this person lets this circle see that they are studying now. Without a row nobody sees it.
CREATE TABLE IF NOT EXISTS live_share (
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS live (
  person TEXT PRIMARY KEY,
  state  TEXT NOT NULL,        -- 'study', 'break', 'together' (follows the session of the circle below) or 'off'
  circle TEXT NOT NULL,        -- the circle of the session, or ''
  since  INTEGER NOT NULL,
  until  INTEGER NOT NULL,     -- shown until then, also when the phone is away
  day    TEXT NOT NULL,        -- the day the minutes in done belong to
  done   INTEGER NOT NULL      -- minutes of live study on that day before the present stretch
);
CREATE TABLE IF NOT EXISTS together (
  circle TEXT PRIMARY KEY,     -- one session at a time in a circle
  person TEXT NOT NULL,
  start  INTEGER NOT NULL,
  study  INTEGER NOT NULL,     -- minutes
  rest   INTEGER NOT NULL,
  rounds INTEGER NOT NULL
);

-- Circle, second part (src/circlemore.js). New columns are in tables of their own, because this file is run again at every deploy and a table that
-- exists is left as it is.
CREATE TABLE IF NOT EXISTS circle_more (
  circle    TEXT PRIMARY KEY,
  goal      INTEGER NOT NULL,  -- minutes of study a week for everyone together, 0 for none
  date_name TEXT NOT NULL,     -- a date everyone counts down to
  date_day  TEXT NOT NULL,
  ask       INTEGER NOT NULL,  -- 1: a mentor accepts each new person
  invite    INTEGER NOT NULL,  -- 1: members see the code
  until     TEXT NOT NULL      -- the last day the code works, '' for no end
);
CREATE TABLE IF NOT EXISTS member_more (
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  mentor INTEGER NOT NULL,     -- 1: guides the others, and is in no ranking
  team   TEXT NOT NULL,
  see    TEXT NOT NULL,        -- who sees them studying: 'all', 'team' (team and friends) or 'none' (counted, without a name)
  plan   INTEGER NOT NULL,     -- 1: shares when they study (hours only)
  slots  INTEGER NOT NULL,     -- 1: the mentors see which study slots were kept
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS teams (
  circle TEXT NOT NULL,
  id     TEXT NOT NULL,
  name   TEXT NOT NULL,
  mentor TEXT NOT NULL,        -- the mentor who looks after it, or ''
  PRIMARY KEY (circle, id)
);
CREATE TABLE IF NOT EXISTS stars (
  person TEXT NOT NULL,
  other  TEXT NOT NULL,
  PRIMARY KEY (person, other)
);
CREATE INDEX IF NOT EXISTS stars_other ON stars (other);
CREATE TABLE IF NOT EXISTS people_more (
  person TEXT PRIMARY KEY,
  run    INTEGER NOT NULL      -- days in a row with a score of 60 or more
);
CREATE TABLE IF NOT EXISTS days_more (
  person TEXT NOT NULL,
  day    TEXT NOT NULL,
  first  INTEGER NOT NULL,     -- the minute of the day the first slot began, -1 when not known or not shared
  slots  TEXT NOT NULL,        -- "420:1,570:0,1140:2": start of each study slot, kept, missed or still ahead; no names
  PRIMARY KEY (person, day)
);
CREATE TABLE IF NOT EXISTS plans (
  person TEXT NOT NULL,
  day    TEXT NOT NULL,
  spans  TEXT NOT NULL,        -- "420-570,660-780": minutes of the day with study in them
  PRIMARY KEY (person, day)
);
CREATE TABLE IF NOT EXISTS words (   -- cheers and nudges (ready-made), a mentor's note or suggestion. Kept for a week.
  id      TEXT PRIMARY KEY,
  circle  TEXT NOT NULL,
  person  TEXT NOT NULL,       -- who it is for
  by      TEXT NOT NULL,
  kind    TEXT NOT NULL,
  text    TEXT NOT NULL,
  day     TEXT NOT NULL,
  created INTEGER NOT NULL,
  seen    INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS words_person ON words (person);
CREATE TABLE IF NOT EXISTS tasks (
  id      TEXT PRIMARY KEY,
  circle  TEXT NOT NULL,
  by      TEXT NOT NULL,
  text    TEXT NOT NULL,
  due     TEXT NOT NULL,
  created INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS tasks_circle ON tasks (circle);
CREATE TABLE IF NOT EXISTS task_people (
  task   TEXT NOT NULL,
  person TEXT NOT NULL,
  done   INTEGER NOT NULL,
  PRIMARY KEY (task, person)
);
CREATE INDEX IF NOT EXISTS task_people_person ON task_people (person);
CREATE TABLE IF NOT EXISTS notices (
  id      TEXT PRIMARY KEY,
  circle  TEXT NOT NULL,
  by      TEXT NOT NULL,
  title   TEXT NOT NULL,
  body    TEXT NOT NULL,
  options TEXT NOT NULL,       -- a vote: '["7:00 PM","8:00 PM"]', else ''
  closes  TEXT NOT NULL,       -- the last day of the vote
  pinned  INTEGER NOT NULL,
  created INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS notices_circle ON notices (circle);
CREATE TABLE IF NOT EXISTS notice_seen (
  notice TEXT NOT NULL,
  person TEXT NOT NULL,
  pick   INTEGER NOT NULL,     -- -1: read, no vote
  PRIMARY KEY (notice, person)
);
CREATE TABLE IF NOT EXISTS rooms (    -- a study room: rounds of study, once or again every so many days. A row in together says it is open now.
  id      TEXT PRIMARY KEY,
  circle  TEXT NOT NULL,
  by      TEXT NOT NULL,
  name    TEXT NOT NULL,
  start   INTEGER NOT NULL,
  every   INTEGER NOT NULL,    -- 0 once, 1 daily, 7 weekly
  study   INTEGER NOT NULL,
  rest    INTEGER NOT NULL,
  rounds  INTEGER NOT NULL,
  created INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS rooms_circle ON rooms (circle);
CREATE TABLE IF NOT EXISTS room_people (
  room   TEXT NOT NULL,
  start  INTEGER NOT NULL,
  person TEXT NOT NULL,
  came   INTEGER NOT NULL,     -- 0: is coming, 1: was there
  PRIMARY KEY (room, start, person)
);
CREATE TABLE IF NOT EXISTS challenges (
  id       TEXT PRIMARY KEY,
  circle   TEXT NOT NULL,
  by       TEXT NOT NULL,
  kind     TEXT NOT NULL,      -- 'early', 'focus' (day by day), 'duel' (hours of two people) or 'circles' (average score of two circles)
  goal     INTEGER NOT NULL,   -- 'early': the minute of the day
  other    TEXT NOT NULL,      -- 'circles': the other circle
  agreed   INTEGER NOT NULL,
  from_day TEXT NOT NULL,
  to_day   TEXT NOT NULL,
  created  INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS challenges_circle ON challenges (circle);
CREATE INDEX IF NOT EXISTS challenges_other ON challenges (other);
CREATE TABLE IF NOT EXISTS challenge_people (
  challenge TEXT NOT NULL,
  person    TEXT NOT NULL,
  ok        INTEGER NOT NULL,  -- 0: asked, not yet answered
  PRIMARY KEY (challenge, person)
);
CREATE TABLE IF NOT EXISTS asks (
  circle  TEXT NOT NULL,
  person  TEXT NOT NULL,
  score   INTEGER NOT NULL,
  hours   INTEGER NOT NULL,
  created INTEGER NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS boards (   -- the numbers of a circle as last worked out, so that a big one is not counted again for everyone who looks
  circle TEXT PRIMARY KEY,
  day    TEXT NOT NULL,
  made   INTEGER NOT NULL,
  n      INTEGER NOT NULL,
  data   TEXT NOT NULL
);


-- Study halls (src/hall.js): what a study group is about, the time its people studied there, its daily missions, and the ranking of everyone who
-- prepares for the same exam. Time is kept for 62 days, so that this month and the last one can be looked at.
CREATE TABLE IF NOT EXISTS halls (
  circle TEXT PRIMARY KEY,
  exam   TEXT NOT NULL,        -- 'upsc', 'psc', ... or ''
  goal   INTEGER NOT NULL,     -- minutes a day for each person, 0 for none
  open   INTEGER NOT NULL,     -- 0: only with the code, 1: anyone, after the owner accepts, 2: anyone. 1 and 2 can be found.
  about  TEXT NOT NULL,
  lang   TEXT NOT NULL,        -- the language of the owner's app
  idle   INTEGER NOT NULL,     -- days without study after which a person is taken out, 0 for never
  swept  INTEGER NOT NULL      -- when that was last looked at
);
CREATE INDEX IF NOT EXISTS halls_open ON halls (open, exam);
CREATE TABLE IF NOT EXISTS study_days (   -- the time of the subjects that count in this group; which subjects these are only the phone knows
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  day    TEXT NOT NULL,        -- a study day goes from 4 in the morning to 4 in the morning
  secs   INTEGER NOT NULL,     -- without the stretch that is running now
  first  INTEGER NOT NULL,     -- the minute of the day the first study began, -1 when not shown
  away   INTEGER NOT NULL,     -- seconds of it with other apps open, -1 when the phone does not measure it
  PRIMARY KEY (circle, person, day)
);
CREATE INDEX IF NOT EXISTS study_days_day ON study_days (day);
CREATE TABLE IF NOT EXISTS hushed (       -- the subject being studied now does not count in this group
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS missions (
  id      TEXT PRIMARY KEY,
  circle  TEXT NOT NULL,
  kind    TEXT NOT NULL,       -- 'early' (begun before value, a minute of the day), 'hours' (value minutes) or 'check' (each person says it is done)
  value   INTEGER NOT NULL,
  text    TEXT NOT NULL,
  created INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS missions_circle ON missions (circle);
CREATE TABLE IF NOT EXISTS mission_done (
  mission TEXT NOT NULL,
  person  TEXT NOT NULL,
  day     TEXT NOT NULL,
  PRIMARY KEY (mission, day, person)
);
CREATE TABLE IF NOT EXISTS idle_told (    -- was warned on this day that the place goes to someone else
  circle TEXT NOT NULL,
  person TEXT NOT NULL,
  day    TEXT NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE TABLE IF NOT EXISTS quiet_people (person TEXT PRIMARY KEY);   -- does not want to be woken up
CREATE TABLE IF NOT EXISTS exam_people (  -- only who asked to be in it. tag stands for the person there, so that nobody finds them in a group by it
  person TEXT PRIMARY KEY,
  exam   TEXT NOT NULL,
  nick   TEXT NOT NULL,
  tag    TEXT NOT NULL UNIQUE
);
CREATE INDEX IF NOT EXISTS exam_people_exam ON exam_people (exam);
CREATE TABLE IF NOT EXISTS exam_days (
  person TEXT NOT NULL,
  day    TEXT NOT NULL,
  secs   INTEGER NOT NULL,
  PRIMARY KEY (person, day)
);
CREATE INDEX IF NOT EXISTS exam_days_day ON exam_days (day);
CREATE TABLE IF NOT EXISTS exam_boards (
  key  TEXT PRIMARY KEY,       -- 'upsc|2026-12-21|2026-12-27'
  made INTEGER NOT NULL,
  data TEXT NOT NULL
);

-- The profile of a person in the groups (src/profile.js). tag is the member ID others can type to invite them: made at random, never changed, and
-- nothing about the account can be read from it. made is 0 until the person has set the profile up themselves.
CREATE TABLE IF NOT EXISTS profiles (
  person TEXT PRIMARY KEY,
  tag    TEXT NOT NULL UNIQUE,
  face   TEXT NOT NULL,        -- the symbol: '' for the first letter of the name, 'm', 'f', 'o', 'book', ...
  tint   INTEGER NOT NULL,     -- the colour, 0 to 5, or -1
  exam   TEXT NOT NULL,
  made   INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS invites (      -- asked by member ID to come into a group; nobody is in it before they said yes
  circle  TEXT NOT NULL,
  person  TEXT NOT NULL,
  by      TEXT NOT NULL,
  created INTEGER NOT NULL,
  PRIMARY KEY (circle, person)
);
CREATE INDEX IF NOT EXISTS invites_person ON invites (person);
CREATE INDEX IF NOT EXISTS invites_by ON invites (by);
CREATE TABLE IF NOT EXISTS study_seen (   -- the most a person's phones have counted for each of the last days, and when that was told: time cannot grow faster than the clock
  person TEXT PRIMARY KEY,
  at     INTEGER NOT NULL,
  bank   INTEGER NOT NULL,     -- seconds that have passed and were not told as study: a long stretch is told only when it ends
  days   TEXT NOT NULL
);
