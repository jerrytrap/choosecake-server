package com.choosecake.poll.dto;

import jakarta.validation.constraints.NotNull;

public record VoteRequest(@NotNull(message = "선택지를 선택해주세요.") Long optionId) {}
