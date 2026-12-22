package com.choosecake.poll.dto;

import java.util.List;

public record PollResultResponse(
        String code,
        String title,
        long totalVotes,
        List<PollOptionResultResponse> options,
        boolean closed) {}
