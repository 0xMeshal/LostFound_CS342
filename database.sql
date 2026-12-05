-- SQLite schema for Campus Lost-and-Found.
-- The program creates all of this on first run, including the demo admin account
-- (the admin row is added by the program because the password must be hashed).
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS students(
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    student_number TEXT NOT NULL UNIQUE,
    name           TEXT NOT NULL,
    phone          TEXT NOT NULL,
    password_hash  TEXT NOT NULL,
    role           TEXT NOT NULL DEFAULT 'Student' CHECK (role IN ('Student','Admin'))
);

CREATE TABLE IF NOT EXISTS item_categories(
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS items(
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    type            TEXT NOT NULL CHECK (type IN ('Lost','Found')),
    title           TEXT NOT NULL,
    category_id     INTEGER NOT NULL REFERENCES item_categories(id),
    location        TEXT NOT NULL,
    item_date       TEXT NOT NULL,
    description     TEXT NOT NULL DEFAULT '',
    private_details TEXT NOT NULL DEFAULT '',
    status          TEXT NOT NULL DEFAULT 'Open' CHECK (status IN ('Open','Returned')),
    reported_by     INTEGER NOT NULL REFERENCES students(id)
);

CREATE TABLE IF NOT EXISTS claims(
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id    INTEGER NOT NULL REFERENCES items(id),
    student_id INTEGER NOT NULL REFERENCES students(id),
    proof      TEXT NOT NULL,
    claim_date TEXT NOT NULL DEFAULT (date('now','localtime')),
    status     TEXT NOT NULL DEFAULT 'Pending'
               CHECK (status IN ('Pending','Approved','Rejected'))
);

CREATE UNIQUE INDEX IF NOT EXISTS one_pending_claim
    ON claims(item_id, student_id) WHERE status = 'Pending';

INSERT OR IGNORE INTO item_categories(name) VALUES
    ('Electronics'), ('Cards'), ('Keys'), ('Books'), ('Clothing'), ('Other');
