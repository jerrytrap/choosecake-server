package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.choosecake.common.BusinessException;
import com.choosecake.common.ErrorCode;
import com.choosecake.poll.dto.CreatePollRequest;
import com.choosecake.poll.dto.PollResultResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PollServiceTest {
    @Autowired private PollService pollService;

    @Test
    void 투표를_생성하면_6자리_코드와_선택지가_생성된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식", "양식"), null));

        assertThat(poll.getCode()).hasSize(6);
        assertThat(poll.getOptions()).hasSize(3);
    }

    @Test
    void 투표에_참여하면_결과에_반영된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));
        Long optionId = poll.getOptions().get(0).getId();

        pollService.vote(poll.getCode(), optionId, "voter-1");

        PollResultResponse result = pollService.getResults(poll.getCode());
        assertThat(result.totalVotes()).isEqualTo(1);
        assertThat(result.options().get(0).voteCount()).isEqualTo(1);
    }

    @Test
    void 같은_투표자_토큰으로_중복_투표하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));
        Long optionId = poll.getOptions().get(0).getId();
        pollService.vote(poll.getCode(), optionId, "voter-1");

        assertThatThrownBy(() -> pollService.vote(poll.getCode(), optionId, "voter-1"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_VOTED);
    }

    @Test
    void 존재하지_않는_코드로_조회하면_예외가_발생한다() {
        assertThatThrownBy(() -> pollService.getPollByCode("000000"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_NOT_FOUND);
    }

    @Test
    void 생성자가_마감한_투표에_투표하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));
        Long optionId = poll.getOptions().get(0).getId();

        pollService.close(poll.getCode(), poll.getAdminToken());

        assertThatThrownBy(() -> pollService.vote(poll.getCode(), optionId, "voter-1"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_ALREADY_CLOSED);
    }

    @Test
    void 잘못된_관리자_토큰으로_마감하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));

        assertThatThrownBy(() -> pollService.close(poll.getCode(), "wrong-token"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_ADMIN_TOKEN);
    }

    @Test
    void 이미_마감된_투표를_다시_마감하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));
        pollService.close(poll.getCode(), poll.getAdminToken());

        assertThatThrownBy(() -> pollService.close(poll.getCode(), poll.getAdminToken()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_ALREADY_CLOSED);
    }
}
