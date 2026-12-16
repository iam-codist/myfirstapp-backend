ALTER TABLE project_review_students ADD COLUMN IF NOT EXISTS department varchar(160);

CREATE TABLE IF NOT EXISTS project_review_decks (
    team_name varchar(160) NOT NULL,
    project_title varchar(200) NOT NULL,
    domain varchar(160),
    description text,
    PRIMARY KEY (team_name, project_title)
);
