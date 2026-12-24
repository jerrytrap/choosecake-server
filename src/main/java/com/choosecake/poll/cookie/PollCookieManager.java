package com.choosecake.poll.cookie;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class PollCookieManager {
    public static final String CREATOR_TOKEN_COOKIE = "creator_token";
    public static final String VOTER_TOKEN_COOKIE = "voter_token";

    private static final Duration COOKIE_MAX_AGE = Duration.ofDays(365);

    @Value("${app.cookie.domain:}")
    private String cookieDomain;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSecure;

    public String resolveToken(String cookieValue) {
        return cookieValue != null ? cookieValue : UUID.randomUUID().toString();
    }

    public void setCookie(HttpServletResponse response, String name, String value) {
        ResponseCookie.ResponseCookieBuilder builder =
                ResponseCookie.from(name, value)
                        .path("/")
                        .httpOnly(true)
                        .secure(cookieSecure)
                        .sameSite("Lax")
                        .maxAge(COOKIE_MAX_AGE);

        if (!cookieDomain.isBlank()) {
            builder.domain(cookieDomain);
        }

        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }
}
