package com.choosecake.poll.sse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.choosecake.poll.Poll;
import com.choosecake.poll.PollService;
import com.choosecake.poll.dto.CreatePollRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@SpringBootTest
@Transactional
class PollSseServiceTest {
    @Autowired private PollService pollService;
    @Autowired private PollSseService sseService;

    @Test
    void 등록한_emitter를_코드로_조회할_수_있다() {
        SseEmitter emitter = new SseEmitter();

        sseService.add("123456", emitter);

        assertThat(sseService.get("123456")).containsExactly(emitter);
        assertThat(sseService.activeCodes()).contains("123456");
    }

    @Test
    void emitter를_제거하면_목록에서_빠지고_빈_코드는_활성_목록에서도_사라진다() {
        SseEmitter emitter = new SseEmitter();
        sseService.add("123456", emitter);

        sseService.remove("123456", emitter);

        assertThat(sseService.get("123456")).isEmpty();
        assertThat(sseService.activeCodes()).doesNotContain("123456");
    }

    @Test
    void 등록되지_않은_코드는_빈_목록을_반환한다() {
        assertThat(sseService.get("000000")).isEmpty();
    }

    @Test
    void 활성_투표는_브로드캐스트해도_구독이_유지된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        SseEmitter emitter = new SseEmitter();
        sseService.add(poll.getCode(), emitter);

        sseService.broadcast();

        assertThat(sseService.get(poll.getCode())).contains(emitter);
    }

    @Test
    void 마감된_투표는_브로드캐스트하면_구독자가_완료되고_정리된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        pollService.close(poll.getCode(), poll.getAdminToken());

        SseEmitter emitter = new SseEmitter();
        sseService.add(poll.getCode(), emitter);

        sseService.broadcast();

        assertThat(sseService.get(poll.getCode())).isEmpty();
        assertThatThrownBy(() -> emitter.send("after-broadcast"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 삭제된_투표는_브로드캐스트하면_구독자가_정리된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        String code = poll.getCode();
        pollService.delete(code, poll.getAdminToken());

        SseEmitter emitter = new SseEmitter();
        sseService.add(code, emitter);

        sseService.broadcast();

        assertThat(sseService.get(code)).isEmpty();
        assertThatThrownBy(() -> emitter.send("after-broadcast"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 전송에_실패한_구독자만_정리되고_나머지는_유지된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        SseEmitter deadEmitter = new SseEmitter();
        deadEmitter.complete();
        SseEmitter aliveEmitter = new SseEmitter();

        sseService.add(poll.getCode(), deadEmitter);
        sseService.add(poll.getCode(), aliveEmitter);

        sseService.broadcast();

        assertThat(sseService.get(poll.getCode())).containsExactly(aliveEmitter);
    }
}
