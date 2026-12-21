package com.choosecake.poll;

import com.choosecake.poll.dto.CreatePollRequest;
import com.choosecake.poll.dto.PollResponse;
import com.choosecake.poll.dto.PollResultResponse;
import com.choosecake.poll.dto.VoteRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/polls")
public class PollController {

    private final PollService pollService;

    public PollController(PollService pollService) {
        this.pollService = pollService;
    }

    @PostMapping
    public ResponseEntity<PollResponse> createPoll(@Valid @RequestBody CreatePollRequest request) {
        Poll poll = pollService.createPoll(request);
        return ResponseEntity.ok(PollResponse.from(poll));
    }

    @GetMapping("/{code}")
    public ResponseEntity<PollResponse> getPoll(@PathVariable String code) {
        return ResponseEntity.ok(PollResponse.from(pollService.getPollByCode(code)));
    }

    @PostMapping("/{code}/votes")
    public ResponseEntity<Void> vote(
            @PathVariable String code,
            @Valid @RequestBody VoteRequest request,
            @RequestHeader("X-Voter-Token") String voterToken) {
        pollService.vote(code, request.optionId(), voterToken);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{code}/results")
    public ResponseEntity<PollResultResponse> getResults(@PathVariable String code) {
        return ResponseEntity.ok(pollService.getResults(code));
    }
}
