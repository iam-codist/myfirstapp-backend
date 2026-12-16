package com.myfirstapp.backend.controller;

import com.myfirstapp.backend.repository.ProjectReviewRepository;
import com.myfirstapp.backend.service.AdminSessionService;
import com.myfirstapp.backend.service.ProjectReviewService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/project-review")
public class ProjectReviewController {
    private final ProjectReviewRepository reviews;
    private final ProjectReviewService service;
    private final AdminSessionService sessions;

    public ProjectReviewController(ProjectReviewRepository reviews, ProjectReviewService service,
                                   AdminSessionService sessions) {
        this.reviews = reviews;
        this.service = service;
        this.sessions = sessions;
    }

    @GetMapping("/teams")
    public ResponseEntity<List<ProjectReviewRepository.Team>> teams() {
        return noStore(reviews.findTeams());
    }

    @GetMapping("/teams/{id}")
    public ResponseEntity<ProjectReviewRepository.Deck> deck(@PathVariable long id) {
        return reviews.findDeck(id).map(this::noStore)
                .orElseGet(() -> ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build());
    }

    @GetMapping("/results")
    public ResponseEntity<List<ProjectReviewRepository.Result>> results() {
        return noStore(reviews.findPublishedResults());
    }

    @GetMapping("/judge")
    public ResponseEntity<List<ProjectReviewRepository.Student>> judge(
            @CookieValue(name = "myfirstapp_admin", required = false) String token) {
        requireJudge(token);
        return noStore(reviews.findStudents());
    }

    @PostMapping("/judge/roster")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void roster(@CookieValue(name = "myfirstapp_admin", required = false) String token,
                       @RequestBody List<ProjectReviewService.RosterEntry> entries) {
        requireJudge(token);
        service.importRoster(entries);
    }

    public record Marks(List<BigDecimal> marks) {}
    public record Published(int count) {}

    @PostMapping("/judge/presentations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void startPresentation(@CookieValue(name = "myfirstapp_admin", required = false) String token,
                                  @PathVariable long id) {
        requireJudge(token);
        reviews.startPresentation(id);
    }

    @GetMapping("/judge/export")
    public ResponseEntity<String> export(@CookieValue(name = "myfirstapp_admin", required = false) String token) {
        requireJudge(token);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("ST04-project-review.csv").build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(service.exportCsv());
    }

    @PostMapping("/judge/students/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void score(@CookieValue(name = "myfirstapp_admin", required = false) String token,
                      @PathVariable long id, @RequestBody Marks request) {
        requireJudge(token);
        service.saveScore(id, request.marks());
    }

    @PostMapping("/judge/publish")
    public ResponseEntity<Published> publish(
            @CookieValue(name = "myfirstapp_admin", required = false) String token) {
        requireJudge(token);
        return noStore(new Published(reviews.publish()));
    }

    private void requireJudge(String token) {
        if (sessions.findSessionExpiry(token).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> reviewError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).cacheControl(CacheControl.noStore()).build();
    }

    private <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
