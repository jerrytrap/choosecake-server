package com.choosecake.poll.dto;

import com.choosecake.poll.Poll;
import java.time.LocalDateTime;
import java.util.List;

public record PollResponse(
        String code,
        String title,
        List<PollOptionResponse> options,
        LocalDateTime closeAt,
        boolean closed) {
    public static PollResponse from(Poll poll) {
        List<PollOptionResponse> options =
                poll.getOptions().stream().map(PollOptionResponse::from).toList();
        return new PollResponse(
                poll.getCode(), poll.getTitle(), options, poll.getCloseAt(), poll.isClosed());
    }
}
