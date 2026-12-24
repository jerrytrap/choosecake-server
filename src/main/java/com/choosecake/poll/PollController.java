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
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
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
    private final PollService pollService;
    private final PollSseRegistry sseRegistry;
    private final TurnstileVerifier turnstileVerifier;
    private final PollCookieManager pollCookieManager;

    @PostMapping
    public ResponseEntity<PollResponse> createPoll(
            @Valid @RequestBody CreatePollRequest request,
            @CookieValue(name = PollCookieManager.CREATOR_TOKEN_COOKIE, required = false)
                    String creatorTokenCookie,
            HttpServletResponse response) {
        if (!turnstileVerifier.verify(request.turnstileToken())) {
            throw new BusinessException(ErrorCode.TURNSTILE_VERIFICATION_FAILED);
        }

        String creatorToken = pollCookieManager.resolveToken(creatorTokenCookie);
        Poll poll = pollService.createPoll(request, creatorToken);
        pollCookieManager.setCookie(response, PollCookieManager.CREATOR_TOKEN_COOKIE, creatorToken);
        return ResponseEntity.ok(PollResponse.from(poll));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<PollResponse>> getMyPolls(
            @CookieValue(name = PollCookieManager.CREATOR_TOKEN_COOKIE, required = false)
                    String creatorToken) {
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
    public ResponseEntity<PollResponse> getPoll(@PathVariable @ValidPollCode String code) {
        return ResponseEntity.ok(PollResponse.from(pollService.getPollByCode(code)));
    }

    @PostMapping("/{code}/votes")
    public ResponseEntity<Void> vote(
            @PathVariable @ValidPollCode String code,
            @Valid @RequestBody VoteRequest request,
            @CookieValue(name = PollCookieManager.VOTER_TOKEN_COOKIE, required = false)
                    String voterTokenCookie,
            HttpServletResponse response) {
        String voterToken = pollCookieManager.resolveToken(voterTokenCookie);
        pollService.vote(code, request.optionId(), voterToken);
        pollCookieManager.setCookie(response, PollCookieManager.VOTER_TOKEN_COOKIE, voterToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{code}/close")
    public ResponseEntity<Void> close(
            @PathVariable @ValidPollCode String code,
            @CookieValue(name = PollCookieManager.CREATOR_TOKEN_COOKIE, required = false)
                    String creatorToken) {
        pollService.close(code, creatorToken);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<Void> delete(
            @PathVariable @ValidPollCode String code,
            @CookieValue(name = PollCookieManager.CREATOR_TOKEN_COOKIE, required = false)
                    String creatorToken) {
        pollService.delete(code, creatorToken);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{code}/results")
    public ResponseEntity<PollResultResponse> getResults(@PathVariable @ValidPollCode String code) {
        return ResponseEntity.ok(pollService.getResults(code));
    }

    @GetMapping("/{code}/results/stream")
    public SseEmitter streamResults(
            @PathVariable @ValidPollCode String code,
            @CookieValue(name = PollCookieManager.CREATOR_TOKEN_COOKIE, required = false)
                    String creatorToken) {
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
}
