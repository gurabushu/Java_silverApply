CREATE TABLE IF NOT EXISTS user_settings (
    id              INTEGER PRIMARY KEY CHECK (id = 1),
    exam_date       TEXT,
    default_version TEXT NOT NULL DEFAULT 'SE_21',
    updated_at      TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS exam_sessions (
    id              TEXT PRIMARY KEY,
    version         TEXT NOT NULL,
    mode            TEXT NOT NULL,
    chapters        TEXT,
    time_limit_sec  INTEGER,
    started_at      TEXT NOT NULL,
    finished_at     TEXT,
    total_questions INTEGER NOT NULL,
    correct_count   INTEGER
);

CREATE TABLE IF NOT EXISTS session_questions (
    session_id      TEXT NOT NULL,
    position        INTEGER NOT NULL,
    question_id     TEXT NOT NULL,
    PRIMARY KEY (session_id, position),
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attempts (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id      TEXT NOT NULL,
    question_id     TEXT NOT NULL,
    selected        TEXT NOT NULL,
    is_correct      INTEGER NOT NULL,
    answered_at     TEXT NOT NULL,
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_attempts_question ON attempts(question_id);
CREATE INDEX IF NOT EXISTS idx_attempts_session  ON attempts(session_id);

CREATE TABLE IF NOT EXISTS review_marks (
    question_id         TEXT PRIMARY KEY,
    wrong_count         INTEGER NOT NULL DEFAULT 1,
    last_wrong_at       TEXT NOT NULL,
    first_marked_at     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS question_meta (
    question_id     TEXT PRIMARY KEY,
    chapter         TEXT NOT NULL,
    versions        TEXT NOT NULL,
    loaded_at       TEXT NOT NULL
);
