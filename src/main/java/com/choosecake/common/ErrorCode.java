package com.choosecake.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    POLL_NOT_FOUND(HttpStatus.NOT_FOUND, "투표를 찾을 수 없습니다."),
    OPTION_NOT_FOUND(HttpStatus.NOT_FOUND, "선택지를 찾을 수 없습니다."),
    OPTION_NOT_IN_POLL(HttpStatus.BAD_REQUEST, "해당 투표에 속하지 않은 선택지입니다."),
    ALREADY_VOTED(HttpStatus.CONFLICT, "이미 투표에 참여했습니다."),
    POLL_ALREADY_CLOSED(HttpStatus.CONFLICT, "이미 마감된 투표입니다."),
    INVALID_ADMIN_TOKEN(HttpStatus.FORBIDDEN, "관리자 토큰이 올바르지 않습니다."),
    ALREADY_HAS_ACTIVE_POLL(HttpStatus.CONFLICT, "이미 생성한 투표가 있습니다."),
    TURNSTILE_VERIFICATION_FAILED(HttpStatus.BAD_REQUEST, "사람인지 확인하는 데 실패했습니다."),
    CLOSE_AT_TOO_FAR(HttpStatus.BAD_REQUEST, "마감 시간은 최대 6시간 이내로 설정해야 합니다.");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }
}
