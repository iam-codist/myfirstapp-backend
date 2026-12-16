ALTER TABLE project_review_students
    ADD COLUMN IF NOT EXISTS sheet_register_number varchar(40) UNIQUE,
    ADD COLUMN IF NOT EXISTS review_revision bigint NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS sheet_revision bigint NOT NULL DEFAULT 0;

UPDATE project_review_students
SET review_revision = 1
WHERE draft_marks IS NOT NULL AND review_revision = 0;
