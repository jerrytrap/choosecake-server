package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class PollTest {

    @Test
    void 마감_시간이_지나지_않았으면_마감되지_않은_상태다() {
        Poll poll = new Poll("123456", "점심 뭐 먹지?", "admin-token", LocalDateTime.now().plusHours(1));

        assertThat(poll.isClosed()).isFalse();
    }

    @Test
    void 마감_시간이_지났으면_마감된_상태다() {
        Poll poll =
                new Poll("123456", "점심 뭐 먹지?", "admin-token", LocalDateTime.now().minusHours(1));

        assertThat(poll.isClosed()).isTrue();
    }

    @Test
    void 마감_시간이_없어도_수동으로_마감하면_마감된_상태다() {
        Poll poll = new Poll("123456", "점심 뭐 먹지?", "admin-token", null);

        poll.close();

        assertThat(poll.isClosed()).isTrue();
    }

    @Test
    void 마감_시간도_없고_수동_마감도_하지_않았으면_마감되지_않은_상태다() {
        Poll poll = new Poll("123456", "점심 뭐 먹지?", "admin-token", null);

        assertThat(poll.isClosed()).isFalse();
    }
}
