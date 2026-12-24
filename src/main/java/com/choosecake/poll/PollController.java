package com.choosecake.poll;

import com.choosecake.common.BusinessException;
import com.choosecake.common.ErrorCode;
import com.choosecake.common.TurnstileVerifier;
import com.choosecake.poll.dto.CreatePollRequest;
import com.choosecake.poll.dto.PollResponse;
import com.choosecake.poll.dto.PollResultResponse;
import com.choosecake.poll.dto.VoteRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Validated
@RestController
@RequestMapping("/api/polls")
@RequiredArgsConstructor
public class PollController {
    private static final String CREATOR_TOKEN_COOKIE = "creator_token";
    private static final String VOTER_TOKEN_COOKIE = "voter_token";
    private static final Duration COOKIE_MAX_AGE = Duration.ofDays(365);

    private final PollService pollService;
    private final PollSseRegistry sseRegistry;
    private final TurnstileVerifier turnstileVerifier;

    @Value("${app.cookie.domain:}")
    private String cookieDomain;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSecure;

    @PostMapping
    public ResponseEntity<PollResponse> createPoll(
            @Valid @RequestBody CreatePollRequest request,
            @CookieValue(name = CREATOR_TOKEN_COOKIE, required = false) String creatorTokenCookie,
            HttpServletResponse response) {
        if (!turnstileVerifier.verify(request.turnstileToken())) {
            throw new BusinessException(ErrorCode.TURNSTILE_VERIFICATION_FAILED);
        }

        String creatorToken = resolveToken(creatorTokenCookie);
        Poll poll = pollService.createPoll(request, creatorToken);
        setCookie(response, CREATOR_TOKEN_COOKIE, creatorToken);
        return ResponseEntity.ok(PollResponse.from(poll));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<PollResponse>> getMyPolls(
            @CookieValue(name = CREATOR_TOKEN_COOKIE, required = false) String creatorToken) {
        if (creatorToken == null) {
            return ResponseEntity.ok(List.of());
        }

        List<PollResponse> polls =
                pollService.getPollsByCreatorToken(creatorToken).stream()
                        .map(PollResponse::from)
                        .toList();
        return ResponseEntity.ok(polls);
    }

    @GetMapping("/{code}")
    public ResponseEntity<PollResponse> getPoll(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code) {
        return ResponseEntity.ok(PollResponse.from(pollService.getPollByCode(code)));
    }

    @PostMapping("/{code}/votes")
    public ResponseEntity<Void> vote(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code,
            @Valid @RequestBody VoteRequest request,
            @CookieValue(name = VOTER_TOKEN_COOKIE, required = false) String voterTokenCookie,
            HttpServletResponse response) {
        String voterToken = resolveToken(voterTokenCookie);
        pollService.vote(code, request.optionId(), voterToken);
        setCookie(response, VOTER_TOKEN_COOKIE, voterToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{code}/close")
    public ResponseEntity<Void> close(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code,
            @CookieValue(name = CREATOR_TOKEN_COOKIE, required = false) String creatorToken) {
        pollService.close(code, creatorToken);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<Void> delete(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code,
            @CookieValue(name = CREATOR_TOKEN_COOKIE, required = false) String creatorToken) {
        pollService.delete(code, creatorToken);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{code}/results")
    public ResponseEntity<PollResultResponse> getResults(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code) {
        return ResponseEntity.ok(pollService.getResults(code));
    }

    @GetMapping("/{code}/results/stream")
    public SseEmitter streamResults(
            @PathVariable
                    @Pattern(
                            regexp = PollCodeGenerator.PATTERN,
                            message = PollCodeGenerator.PATTERN_MESSAGE)
                    String code,
            @CookieValue(name = CREATOR_TOKEN_COOKIE, required = false) String creatorToken) {
        pollService.getPollForCreator(code, creatorToken);

        SseEmitter emitter = new SseEmitter(0L);
        sseRegistry.add(code, emitter);
        emitter.onCompletion(() -> sseRegistry.remove(code, emitter));
        emitter.onTimeout(() -> sseRegistry.remove(code, emitter));
        emitter.onError(e -> sseRegistry.remove(code, emitter));

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("result")
                            .data(pollService.getResults(code), MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            emitter.completeWithError(e);
        }

        return emitter;
    }

    private String resolveToken(String cookieValue) {
        return cookieValue != null ? cookieValue : UUID.randomUUID().toString();
    }

    private void setCookie(HttpServletResponse response, String name, String value) {
        ResponseCookie.ResponseCookieBuilder builder =
                ResponseCookie.from(name, value)
                        .path("/")
                        .httpOnly(true)
                        .secure(cookieSecure)
                        .sameSite("Lax")
                        .maxAge(COOKIE_MAX_AGE);

        if (!cookieDomain.isBlank()) {
            builder.domain(cookieDomain);
        }

        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }
}
