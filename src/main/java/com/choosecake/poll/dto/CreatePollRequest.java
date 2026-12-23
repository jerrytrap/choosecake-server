package com.choosecake.poll.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record CreatePollRequest(
        @NotBlank(message = "질문을 입력해주세요.") String title,
        @Size(min = 2, max = 10, message = "선택지는 2개 이상 10개 이하여야 합니다.")
                List<@NotBlank String> options,
        @Future(message = "마감 시간은 현재 시간 이후여야 합니다.") LocalDateTime closeAt,
        @NotBlank(message = "사람인지 확인하는 절차가 필요합니다.") String turnstileToken) {}
