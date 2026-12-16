package com.myfirstapp.backend.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.myfirstapp.backend.repository.ProjectReviewRepository;
import com.myfirstapp.backend.service.AdminSessionService;
import com.myfirstapp.backend.service.ProjectReviewService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ProjectReviewControllerTest {
    private final ProjectReviewRepository repository = mock(ProjectReviewRepository.class);
    private final AdminSessionService sessions = mock(AdminSessionService.class);
    private final ProjectReviewController controller =
            new ProjectReviewController(repository, new ProjectReviewService(repository), sessions);

    @Test
    void expiredJudgeCannotReadRosterSaveOrPublish() {
        when(sessions.findSessionExpiry("expired")).thenReturn(Optional.empty());

        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> controller.judge("expired")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> controller.score("expired", 1,
                        new ProjectReviewController.Marks(List.of()))).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> controller.publish("expired")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> controller.export("expired")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> controller.startPresentation("expired", 1)).getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    void exportNeutralizesSpreadsheetFormulasAndDoesNotPublish() {
        when(sessions.findSessionExpiry("judge")).thenReturn(Optional.of(Instant.now().plusSeconds(60)));
        when(repository.findReportRows()).thenReturn(List.of(List.of("441", "=1+1", "Team \"One\"", "Project")));

        var response = controller.export("judge");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertTrue(response.getBody().contains("\"441\",\"'=1+1\",\"Team \"\"One\"\"\",\"Project\""));
        verify(repository, never()).publish();
    }

    @Test
    void marksAreValidatedAndOnlyPublicationUpdatesTheLeaderboard() {
        when(sessions.findSessionExpiry("judge")).thenReturn(Optional.of(Instant.now().plusSeconds(60)));
        List<Integer> marks = List.of(20, 16, 16, 12, 12, 12, 12);
        when(repository.saveScore(1, marks, 100)).thenReturn(true);
        when(repository.findPublishedResults()).thenReturn(List.of());

        controller.score("judge", 1, new ProjectReviewController.Marks(
                marks.stream().map(BigDecimal::valueOf).toList()));
        assertEquals(List.of(), controller.results().getBody());
        verify(repository, never()).publish();

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> controller.score("judge", 1,
                        new ProjectReviewController.Marks(List.of(new BigDecimal("19.5"), BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO)))).getStatusCode());
        verify(repository, times(1)).saveScore(anyLong(), anyList(), anyInt());

        when(repository.publish()).thenReturn(1);
        assertEquals(1, controller.publish("judge").getBody().count());
    }
}
