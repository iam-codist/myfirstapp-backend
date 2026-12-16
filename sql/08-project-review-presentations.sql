ALTER TABLE project_review_students
    ADD COLUMN IF NOT EXISTS presentation_started_at timestamptz;
