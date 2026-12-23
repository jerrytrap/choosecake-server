package com.choosecake.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TurnstileVerifierTest {
    // Cloudflare가 공식 제공하는 테스트 전용 키. 토큰 내용과 무관하게 항상 같은 결과를 반환한다.
    private static final String ALWAYS_PASSES_SECRET = "1x0000000000000000000000000000000AA";
    private static final String ALWAYS_FAILS_SECRET = "2x0000000000000000000000000000000AA";

    @Test
    void 항상_통과하는_테스트_키면_검증에_성공한다() {
        TurnstileVerifier verifier = new TurnstileVerifier(ALWAYS_PASSES_SECRET);

        assertThat(verifier.verify("anything")).isTrue();
    }

    @Test
    void 항상_실패하는_테스트_키면_검증에_실패한다() {
        TurnstileVerifier verifier = new TurnstileVerifier(ALWAYS_FAILS_SECRET);

        assertThat(verifier.verify("anything")).isFalse();
    }

    @Test
    void 토큰이_비어있으면_검증에_실패한다() {
        TurnstileVerifier verifier = new TurnstileVerifier(ALWAYS_PASSES_SECRET);

        assertThat(verifier.verify("")).isFalse();
        assertThat(verifier.verify(null)).isFalse();
    }
}
