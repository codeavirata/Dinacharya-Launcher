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
