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
