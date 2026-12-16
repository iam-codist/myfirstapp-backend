package com.myfirstapp.backend.service;

import com.myfirstapp.backend.repository.ProjectReviewRepository;
import com.myfirstapp.backend.repository.ProjectReviewRepository.PendingScore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
@ConditionalOnProperty(name = "app.review.sheet-sync-enabled", havingValue = "true")
public class ScorecardSheetSync {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScorecardSheetSync.class);
    private static final List<String> MARK_HEADERS = List.of(
            "Workflow / 20", "Frontend / 16", "Backend / 16", "Database / 12",
            "Testing / 12", "Deployment / 12", "Viva / 12", "Total / 100");
    private static final Pattern SCORE_FORMULA = Pattern.compile("=IF\\(COUNT\\(F([0-9]+):L\\1\\)=7,SUM\\(F\\1:L\\1\\),\"\"\\)");
    private final ProjectReviewRepository reviews;
    private final ScorecardGoogleClient google;
    private final JsonMapper json;

    public ScorecardSheetSync(ProjectReviewRepository reviews, JsonMapper json,
                              @Value("${app.review.sheet-id}") String sheetId,
                              @Value("${app.review.sheet-credentials}") String credentials) {
        this.reviews = reviews;
        this.json = json;
        this.google = new ScorecardGoogleClient(sheetId, credentials, json);
    }

    record ScoreWrite(String range, List<List<Integer>> values) {}

    @Scheduled(fixedDelay = 10_000)
    @Transactional
    public void sync() {
        if (!reviews.tryAcquireSheetSyncLock()) return;
        List<PendingScore> pending = reviews.findPendingSheetScores();
        if (pending.isEmpty()) return;

        try {
            Map<String, Integer> roster = indexRows(google.roster());
            List<ScoreWrite> writes = new ArrayList<>();
            List<PendingScore> ready = new ArrayList<>();
            for (PendingScore score : pending) {
                Integer row = roster.get(score.registerNumber());
                if (row != null) {
                    List<Integer> marks = json.readerForListOf(Integer.class).readValue(score.marks());
                    writes.add(new ScoreWrite("Scorecard!F" + row + ":L" + row, List.of(marks)));
                    ready.add(score);
                }
            }
            if (!writes.isEmpty()) {
                google.writeMarks(writes);
                ready.forEach(score -> reviews.markSheetSynced(score.studentId(), score.revision()));
            }
            if (ready.size() < pending.size()) {
                LOGGER.warn("ST04 scorecard sync has {} reviews without a mapped scorecard row", pending.size() - ready.size());
            }
        } catch (RestClientResponseException failure) {
            LOGGER.warn("ST04 scorecard sync will retry after Google HTTP {}", failure.getStatusCode().value());
        } catch (Exception failure) {
            LOGGER.warn("ST04 scorecard sync will retry after {}", failure.getClass().getSimpleName());
        }
    }

    static Map<String, Integer> indexRows(JsonNode cells) {
        JsonNode header = cells.path(0);
        if (!"Register number".equals(header.path(0).asText())) {
            throw new IllegalStateException("Missing register number header");
        }
        for (int index = 0; index < MARK_HEADERS.size(); index++) {
            if (!MARK_HEADERS.get(index).equals(header.path(index + 5).asText())) {
                throw new IllegalStateException("Scorecard rubric columns changed");
            }
        }
        Map<String, Integer> rows = new HashMap<>();
        for (int index = 1; index < cells.size(); index++) {
            JsonNode entry = cells.path(index);
            String register = entry.path(0).asText().trim();
            if (!register.isEmpty()) {
                int row = index + 5;
                if (!SCORE_FORMULA.matcher(entry.path(12).asText()).matches()) {
                    throw new IllegalStateException("Missing scorecard total formula");
                }
                if (rows.putIfAbsent(register, row) != null) {
                    throw new IllegalStateException("Repeated scorecard register number");
                }
            }
        }
        return rows;
    }
}
