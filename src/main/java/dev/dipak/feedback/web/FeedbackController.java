package dev.dipak.feedback.web;

import dev.dipak.feedback.domain.Feedback;
import dev.dipak.feedback.domain.Sentiment;
import dev.dipak.feedback.security.CurrentUser;
import dev.dipak.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {
    public record CreateRequest(
            @NotBlank @Size(max = 80) String author,
            @Min(1) @Max(5) int rating,
            @NotBlank @Size(max = 2000) String body,
            @Size(max = 10) Set<@NotBlank @Size(max = 40) String> tags) {}

    public record FeedbackView(Long id, String author, int rating, String body, Sentiment sentiment,
                               Instant createdAt, Set<String> tags) {
        static FeedbackView of(Feedback f) {
            return new FeedbackView(f.getId(), f.getAuthor(), f.getRating(), f.getBody(), f.getSentiment(),
                    f.getCreatedAt(), f.getTags());
        }
    }

    public record PageView(List<FeedbackView> items, int page, int size, long total) {}

    private final FeedbackService service;

    public FeedbackController(FeedbackService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FeedbackView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRequest request) {
        Set<String> tags = request.tags() == null ? Set.of() : request.tags();
        return FeedbackView.of(service.create(CurrentUser.from(jwt), request.author(), request.rating(), request.body(), tags));
    }

    @GetMapping
    PageView search(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer maxRating,
                    @RequestParam(required = false) String text,
                    @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var result = service.search(CurrentUser.from(jwt), maxRating, text, page, size);
        return new PageView(result.getContent().stream().map(FeedbackView::of).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/recent")
    List<FeedbackView> recent(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "10") int limit) {
        return service.recentWithTags(CurrentUser.from(jwt), limit).stream().map(FeedbackView::of).toList();
    }

    @GetMapping("/sentiment")
    Map<Sentiment, Long> sentiment(@AuthenticationPrincipal Jwt jwt) {
        return service.sentimentBreakdown(CurrentUser.from(jwt));
    }
}
