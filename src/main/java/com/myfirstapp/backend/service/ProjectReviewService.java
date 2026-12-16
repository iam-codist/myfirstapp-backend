package com.myfirstapp.backend.service;

import com.myfirstapp.backend.repository.ProjectReviewRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectReviewService {
    private static final List<Integer> MAX_MARKS = List.of(20, 16, 16, 12, 12, 12, 12);
    private final ProjectReviewRepository reviews;

    public ProjectReviewService(ProjectReviewRepository reviews) {
        this.reviews = reviews;
    }

    public record RosterEntry(String name, String team, String project) {}

    public String exportCsv() {
        var report = new StringBuilder("\uFEFFRegister number,Student name,Team,Project,Team status,"
                + "Workflow / 20,Frontend / 16,Backend / 16,Database / 12,Testing / 12,"
                + "Deployment / 12,Viva / 12,Total / 100,Leaderboard status,Published total / 100\r\n");
        for (List<String> row : reviews.findReportRows()) {
            report.append(row.stream().map(ProjectReviewService::csvCell).collect(Collectors.joining(",")))
                    .append("\r\n");
        }
        return report.toString();
    }

    private static String csvCell(String value) {
        if (value == null) return "";
        String leading = value.stripLeading();
        if (!leading.isEmpty() && "=+-@".indexOf(leading.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Transactional
    public void importRoster(List<RosterEntry> entries) {
        if (entries == null || entries.isEmpty() || entries.size() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter 1 to 300 students");
        }

        for (RosterEntry entry : entries) {
            if (entry == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid roster entry");
            }
            reviews.addStudent(clean(entry.name(), 160), clean(entry.team(), 160), clean(entry.project(), 200));
        }
    }

    private String clean(String value, int limit) {
        if (value == null || value.isBlank() || value.strip().length() > limit) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid roster field");
        }
        return value.strip();
    }

    public void saveScore(long id, List<BigDecimal> marks) {
        if (marks == null || marks.size() != MAX_MARKS.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter all seven marks");
        }

        int total = 0;
        List<Integer> validatedMarks = new ArrayList<>(MAX_MARKS.size());
        for (int index = 0; index < MAX_MARKS.size(); index++) {
            BigDecimal mark = marks.get(index);
            if (mark == null || mark.signum() < 0 || mark.stripTrailingZeros().scale() > 0
                    || mark.compareTo(BigDecimal.valueOf(MAX_MARKS.get(index))) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mark exceeds its criterion limit");
            }
            validatedMarks.add(mark.intValueExact());
            total += mark.intValueExact();
        }

        if (!reviews.saveScore(id, validatedMarks, total)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found");
        }
    }
}
