package com.choosecake.poll.dto;

import com.choosecake.poll.Poll;
import java.time.LocalDateTime;
import java.util.List;

public record PollCreateResponse(
        String code,
        String title,
        List<PollOptionResponse> options,
        LocalDateTime closeAt,
        String adminToken) {
    public static PollCreateResponse from(Poll poll) {
        List<PollOptionResponse> options =
                poll.getOptions().stream().map(PollOptionResponse::from).toList();
        return new PollCreateResponse(
                poll.getCode(), poll.getTitle(), options, poll.getCloseAt(), poll.getAdminToken());
    }
}
