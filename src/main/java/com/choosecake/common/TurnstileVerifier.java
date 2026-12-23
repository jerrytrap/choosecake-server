package com.choosecake.common;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TurnstileVerifier {
    private static final String VERIFY_URL =
            "https://challenges.cloudflare.com/turnstile/v0/siteverify";
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final RestClient restClient = buildRestClient();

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

    private static RestClient buildRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) TIMEOUT.toMillis());
        factory.setReadTimeout((int) TIMEOUT.toMillis());
        return RestClient.builder().requestFactory(factory).build();
    }

    private record TurnstileResponse(boolean success) {}
}
