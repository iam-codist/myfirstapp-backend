CREATE TABLE IF NOT EXISTS project_review_students (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_name varchar(160) NOT NULL,
    team_name varchar(160) NOT NULL,
    project_title varchar(200) NOT NULL,
    draft_marks jsonb,
    draft_score smallint CHECK (draft_score BETWEEN 0 AND 100),
    published_score smallint CHECK (published_score BETWEEN 0 AND 100),
    UNIQUE (student_name, team_name, project_title)
);
