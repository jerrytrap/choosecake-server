package com.choosecake.poll.dto;

import com.choosecake.poll.PollOption;

public record PollOptionResponse(Long id, String content) {

    public static PollOptionResponse from(PollOption option) {
        return new PollOptionResponse(option.getId(), option.getContent());
    }
}
