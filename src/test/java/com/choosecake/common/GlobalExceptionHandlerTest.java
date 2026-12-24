package com.choosecake.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void 처리되지_않은_예외는_500과_공통_포맷으로_응답한다() {
        ResponseEntity<Object> response =
                handler.handleExceptionInternal(
                        new RuntimeException("예상하지 못한 오류"),
                        null,
                        new HttpHeaders(),
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(((ErrorResponse) response.getBody()).code()).isEqualTo("INTERNAL_SERVER_ERROR");
    }

    @Test
    void 표준_MVC_예외는_원래_상태코드를_유지한다() {
        ResponseEntity<Object> response =
                handler.handleExceptionInternal(
                        new HttpRequestMethodNotSupportedException("PUT"),
                        null,
                        new HttpHeaders(),
                        HttpStatus.METHOD_NOT_ALLOWED,
                        null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(((ErrorResponse) response.getBody()).code()).isEqualTo("INVALID_REQUEST");
    }
}
