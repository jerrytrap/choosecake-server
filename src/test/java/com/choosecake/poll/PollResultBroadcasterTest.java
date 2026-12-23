package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.choosecake.poll.dto.CreatePollRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@SpringBootTest
@Transactional
class PollResultBroadcasterTest {
    @Autowired private PollService pollService;
    @Autowired private PollSseRegistry registry;
    @Autowired private PollResultBroadcaster broadcaster;

    @Test
    void 활성_투표는_브로드캐스트해도_구독이_유지된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        SseEmitter emitter = new SseEmitter();
        registry.add(poll.getCode(), emitter);

        broadcaster.broadcast();

        assertThat(registry.get(poll.getCode())).contains(emitter);
    }

    @Test
    void 마감된_투표는_브로드캐스트하면_구독자가_완료되고_정리된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        pollService.close(poll.getCode(), poll.getAdminToken());

        SseEmitter emitter = new SseEmitter();
        registry.add(poll.getCode(), emitter);

        broadcaster.broadcast();

        assertThat(registry.get(poll.getCode())).isEmpty();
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
        registry.add(code, emitter);

        broadcaster.broadcast();

        assertThat(registry.get(code)).isEmpty();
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

        registry.add(poll.getCode(), deadEmitter);
        registry.add(poll.getCode(), aliveEmitter);

        broadcaster.broadcast();

        assertThat(registry.get(poll.getCode())).containsExactly(aliveEmitter);
    }
}
