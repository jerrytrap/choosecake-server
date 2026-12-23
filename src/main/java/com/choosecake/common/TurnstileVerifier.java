package com.choosecake.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TurnstileVerifier {
    private static final String VERIFY_URL =
            "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private final RestClient restClient = RestClient.create();

    @Value("${app.turnstile.secret-key:}")
    private String secretKey;

    public boolean verify(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secretKey);
        form.add("response", token);

        try {
            TurnstileResponse response =
                    restClient
                            .post()
                            .uri(VERIFY_URL)
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .body(form)
                            .retrieve()
                            .body(TurnstileResponse.class);
            return response != null && response.success();
        } catch (RestClientException e) {
            return false;
        }
    }

    private record TurnstileResponse(boolean success) {}
}
