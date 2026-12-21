package com.choosecake.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    POLL_NOT_FOUND(HttpStatus.NOT_FOUND, "투표를 찾을 수 없습니다."),
    OPTION_NOT_FOUND(HttpStatus.NOT_FOUND, "선택지를 찾을 수 없습니다."),
    OPTION_NOT_IN_POLL(HttpStatus.BAD_REQUEST, "해당 투표에 속하지 않은 선택지입니다."),
    ALREADY_VOTED(HttpStatus.CONFLICT, "이미 투표에 참여했습니다."),
    VOTER_TOKEN_REQUIRED(HttpStatus.BAD_REQUEST, "투표자 식별 토큰이 필요합니다.");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
