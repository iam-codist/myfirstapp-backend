package com.myfirstapp.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProjectReviewRepository {
    private final JdbcClient jdbc;

    public ProjectReviewRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Team(String team, String project, int members, long id, String status) {}
    public record Contributor(String name, String department) {}
    public record Deck(String team, String project, String domain, String description,
                       List<Contributor> contributors) {}
    private record DeckRow(String team, String project, String domain, String description,
                           Contributor contributor) {}
    public record Result(String name, String team, String project, int score) {}
    public record Student(long id, String name, String team, String project,
                          boolean saved, boolean pending, boolean published, boolean presentationStarted) {}

    public List<Team> findTeams() {
        return jdbc.sql("""
                SELECT team_name, project_title, count(*) AS members, min(id),
                    CASE WHEN bool_and(draft_score IS NOT NULL) THEN 'reviewed'
                         WHEN bool_or(presentation_started_at IS NOT NULL OR draft_score IS NOT NULL) THEN 'ongoing'
                         ELSE 'pending' END
                FROM project_review_students
                GROUP BY team_name, project_title
                ORDER BY team_name, project_title
                """).query((row, index) -> new Team(
                row.getString(1), row.getString(2), row.getInt(3), row.getLong(4), row.getString(5))).list();
    }

    public Optional<Deck> findDeck(long id) {
        List<DeckRow> rows = jdbc.sql("""
                SELECT anchor.team_name, anchor.project_title, deck.domain, deck.description,
                       member.student_name, member.department
                FROM project_review_students anchor
                JOIN project_review_students member
                  ON (member.team_name, member.project_title) = (anchor.team_name, anchor.project_title)
                LEFT JOIN project_review_decks deck
                  ON (deck.team_name, deck.project_title) = (anchor.team_name, anchor.project_title)
                WHERE anchor.id = :id
                ORDER BY member.id
                """).param("id", id).query((row, index) -> new DeckRow(
                row.getString(1), row.getString(2), row.getString(3), row.getString(4),
                new Contributor(row.getString(5), row.getString(6)))).list();

        return rows.stream().findFirst().map(first -> new Deck(first.team(), first.project(),
                first.domain(), first.description(), rows.stream().map(DeckRow::contributor).toList()));
    }

    public List<Result> findPublishedResults() {
        return jdbc.sql("""
                SELECT student_name, team_name, project_title, published_score
                FROM project_review_students WHERE published_score IS NOT NULL
                ORDER BY published_score DESC, student_name, id
                """).query((row, index) -> new Result(
                row.getString(1), row.getString(2), row.getString(3), row.getInt(4))).list();
    }

    public List<Student> findStudents() {
        return jdbc.sql("""
                SELECT id, student_name, team_name, project_title,
                    draft_score IS NOT NULL, draft_score IS DISTINCT FROM published_score,
                    published_score IS NOT NULL, presentation_started_at IS NOT NULL
                FROM project_review_students ORDER BY team_name, project_title, student_name, id
                """).query((row, index) -> new Student(row.getLong(1), row.getString(2), row.getString(3),
                row.getString(4), row.getBoolean(5), row.getBoolean(6), row.getBoolean(7), row.getBoolean(8))).list();
    }

    public void addStudent(String name, String team, String project) {
        jdbc.sql("""
                INSERT INTO project_review_students (student_name, team_name, project_title)
                VALUES (:name, :team, :project)
                ON CONFLICT (student_name, team_name, project_title) DO NOTHING
                """).param("name", name).param("team", team).param("project", project).update();
    }

    public boolean saveScore(long id, List<Integer> marks, int total) {
        return jdbc.sql("""
                UPDATE project_review_students
                SET draft_score = :score, draft_marks = CAST(:marks AS jsonb)
                WHERE id = :id
                """)
                .param("score", total).param("marks", marks.toString()).param("id", id).update() == 1;
    }

    public void startPresentation(long id) {
        jdbc.sql("""
                UPDATE project_review_students member
                SET presentation_started_at = CURRENT_TIMESTAMP
                FROM project_review_students anchor
                WHERE anchor.id = :id
                  AND (member.team_name, member.project_title) = (anchor.team_name, anchor.project_title)
                  AND member.presentation_started_at IS NULL
                  AND EXISTS (
                      SELECT 1 FROM project_review_students waiting
                      WHERE (waiting.team_name, waiting.project_title) = (anchor.team_name, anchor.project_title)
                        AND waiting.draft_score IS NULL
                  )
                """).param("id", id).update();
    }

    public List<List<String>> findReportRows() {
        return jdbc.sql("""
                SELECT sheet_register_number, student_name, team_name, project_title,
                    CASE WHEN bool_and(draft_score IS NOT NULL) OVER team THEN 'Reviewed'
                         WHEN bool_or(presentation_started_at IS NOT NULL OR draft_score IS NOT NULL) OVER team
                         THEN 'Ongoing Presentation' ELSE 'Pending' END,
                    draft_marks ->> 0, draft_marks ->> 1, draft_marks ->> 2,
                    draft_marks ->> 3, draft_marks ->> 4, draft_marks ->> 5, draft_marks ->> 6,
                    draft_score, CASE WHEN published_score IS NULL THEN 'Private' ELSE 'Published' END,
                    published_score
                FROM project_review_students
                WINDOW team AS (PARTITION BY team_name, project_title)
                ORDER BY team_name, project_title, student_name, id
                """).query((row, index) -> {
                    List<String> values = new ArrayList<>(15);
                    for (int column = 1; column <= 15; column++) values.add(row.getString(column));
                    return values;
                }).list();
    }

    public int publish() {
        return jdbc.sql("""
                UPDATE project_review_students SET published_score = draft_score
                WHERE draft_score IS NOT NULL AND draft_score IS DISTINCT FROM published_score
                """).update();
    }
}
