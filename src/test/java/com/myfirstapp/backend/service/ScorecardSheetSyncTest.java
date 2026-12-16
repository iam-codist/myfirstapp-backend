package com.myfirstapp.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

class ScorecardSheetSyncTest {
    private final JsonMapper json = new JsonMapper();

    @Test
    void mapsRegisterNumbersToCurrentRowsWithoutUsingStudentNames() {
        ArrayNode cells = scorecard();
        cells.add(row("44100002", 6));
        cells.addArray();
        cells.add(row("44100001", 8));

        assertEquals(Map.of("44100002", 6, "44100001", 8), ScorecardSheetSync.indexRows(cells));
    }

    @Test
    void rejectsDuplicateRegisterNumbersBeforeWritingAnyMarks() {
        ArrayNode cells = scorecard();
        cells.add(row("44100002", 6));
        cells.add(row("44100002", 7));

        assertThrows(IllegalStateException.class, () -> ScorecardSheetSync.indexRows(cells));
    }

    private ArrayNode scorecard() {
        ArrayNode cells = json.createArrayNode();
        cells.addArray().add("Register number").add("Student name").add("Team / project")
                .add("Repository URL").add("Live app URL").add("Workflow / 20").add("Frontend / 16")
                .add("Backend / 16").add("Database / 12").add("Testing / 12").add("Deployment / 12")
                .add("Viva / 12").add("Total / 100");
        return cells;
    }

    private ArrayNode row(String register, int row) {
        ArrayNode data = json.createArrayNode().add(register);
        while (data.size() < 12) data.add("");
        return data.add("=IF(COUNT(F%d:L%d)=7,SUM(F%d:L%d),\"\")".formatted(row, row, row, row));
    }
}
