package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class PollSseRegistryTest {

    @Test
    void 등록한_emitter를_코드로_조회할_수_있다() {
        PollSseRegistry registry = new PollSseRegistry();
        SseEmitter emitter = new SseEmitter();

        registry.add("123456", emitter);

        assertThat(registry.get("123456")).containsExactly(emitter);
        assertThat(registry.activeCodes()).containsExactly("123456");
    }

    @Test
    void emitter를_제거하면_목록에서_빠지고_빈_코드는_활성_목록에서도_사라진다() {
        PollSseRegistry registry = new PollSseRegistry();
        SseEmitter emitter = new SseEmitter();
        registry.add("123456", emitter);

        registry.remove("123456", emitter);

        assertThat(registry.get("123456")).isEmpty();
        assertThat(registry.activeCodes()).doesNotContain("123456");
    }

    @Test
    void 등록되지_않은_코드는_빈_목록을_반환한다() {
        PollSseRegistry registry = new PollSseRegistry();

        assertThat(registry.get("000000")).isEmpty();
    }
}
