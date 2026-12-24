package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.choosecake.common.BusinessException;
import com.choosecake.common.ErrorCode;
import com.choosecake.poll.dto.CreatePollRequest;
import com.choosecake.poll.dto.PollResultResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PollServiceTest {
    @Autowired private PollService pollService;
    @Autowired private PollRepository pollRepository;
    @Autowired private VoteRepository voteRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 투표를_생성하면_6자리_코드와_선택지가_생성된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest(
                                "점심 뭐 먹지?", List.of("한식", "중식", "양식"), null, "test-token"),
                        "creator-1");

        assertThat(poll.getCode()).hasSize(6);
        assertThat(poll.getCode()).matches("[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{6}");
        assertThat(poll.getOptions()).hasSize(3);
    }

    @Test
    void 마감_시간을_지정하지_않으면_5분_뒤로_설정된다() {
        LocalDateTime before = LocalDateTime.now();

        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        LocalDateTime after = LocalDateTime.now();
        assertThat(poll.getCloseAt())
                .isAfter(before.plusMinutes(5).minusSeconds(1))
                .isBefore(after.plusMinutes(5).plusSeconds(1));
    }

    @Test
    void 마감_시간이_6시간_이내면_그대로_설정된다() {
        LocalDateTime closeAt = LocalDateTime.now().plusHours(3);

        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest(
                                "점심 뭐 먹지?", List.of("한식", "중식"), closeAt, "test-token"),
                        "creator-1");

        assertThat(poll.getCloseAt()).isEqualTo(closeAt);
    }

    @Test
    void 마감_시간이_6시간을_초과하면_예외가_발생한다() {
        LocalDateTime closeAt = LocalDateTime.now().plusHours(7);

        assertThatThrownBy(() ->
                        pollService.createPoll(
                                new CreatePollRequest(
                                        "점심 뭐 먹지?", List.of("한식", "중식"), closeAt, "test-token"),
                                "creator-1"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CLOSE_AT_TOO_FAR);
    }

    @Test
    void 투표에_참여하면_결과에_반영된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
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
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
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
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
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
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        assertThatThrownBy(() -> pollService.close(poll.getCode(), "wrong-token"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_ADMIN_TOKEN);
    }

    @Test
    void 이미_마감된_투표를_다시_마감하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        pollService.close(poll.getCode(), poll.getAdminToken());

        assertThatThrownBy(() -> pollService.close(poll.getCode(), poll.getAdminToken()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_ALREADY_CLOSED);
    }

    @Test
    void 이미_투표를_만든_토큰으로_또_생성하면_예외가_발생한다() {
        pollService.createPoll(
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                "creator-1");

        assertThatThrownBy(() ->
                        pollService.createPoll(
                                new CreatePollRequest(
                                        "저녁 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                                "creator-1"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_HAS_ACTIVE_POLL);
    }

    @Test
    void 투표를_삭제하면_같은_토큰으로_다시_생성할_수_있다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        pollService.delete(poll.getCode(), poll.getAdminToken());

        Poll newPoll =
                pollService.createPoll(
                        new CreatePollRequest("저녁 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        assertThat(newPoll.getCode()).isNotNull();
        assertThatThrownBy(() -> pollService.getPollByCode(poll.getCode()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_NOT_FOUND);
    }

    @Test
    void 투표를_삭제하면_달려있던_투표기록도_같이_삭제된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        Long optionId = poll.getOptions().get(0).getId();
        pollService.vote(poll.getCode(), optionId, "voter-1");

        pollService.delete(poll.getCode(), poll.getAdminToken());
        pollRepository.flush();

        assertThat(voteRepository.findAll()).isEmpty();
    }

    @Test
    void 잘못된_토큰으로_삭제하면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        assertThatThrownBy(() -> pollService.delete(poll.getCode(), "wrong-token"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_ADMIN_TOKEN);
    }

    @Test
    void 생성자_토큰이_일치하면_poll을_가져온다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        Poll found = pollService.getPollForCreator(poll.getCode(), "creator-1");

        assertThat(found.getCode()).isEqualTo(poll.getCode());
    }

    @Test
    void 생성자_토큰이_일치하지_않으면_예외가_발생한다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        assertThatThrownBy(() -> pollService.getPollForCreator(poll.getCode(), "wrong-token"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_ADMIN_TOKEN);
    }

    @Test
    void 생성자_토큰으로_내_투표를_조회할_수_있다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        List<Poll> myPolls = pollService.getPollsByCreatorToken("creator-1");

        assertThat(myPolls).hasSize(1);
        assertThat(myPolls.get(0).getCode()).isEqualTo(poll.getCode());
    }

    @Test
    void 투표가_없는_토큰으로_조회하면_빈_목록이_반환된다() {
        List<Poll> myPolls = pollService.getPollsByCreatorToken("no-poll-token");

        assertThat(myPolls).isEmpty();
    }

    @Test
    void 보관기한이_지난_투표는_삭제된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        backdateCreatedAt(poll.getCode(), LocalDateTime.now().minusDays(8));

        int deletedCount = pollService.deleteExpiredPolls();

        assertThat(deletedCount).isEqualTo(1);
        assertThatThrownBy(() -> pollService.getPollByCode(poll.getCode()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.POLL_NOT_FOUND);
    }

    @Test
    void 보관기한이_지나지_않은_투표는_삭제되지_않는다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        backdateCreatedAt(poll.getCode(), LocalDateTime.now().minusDays(6));

        int deletedCount = pollService.deleteExpiredPolls();

        assertThat(deletedCount).isEqualTo(0);
        assertThat(pollService.getPollByCode(poll.getCode())).isNotNull();
    }

    @Test
    void 보관기한이_지난_투표를_삭제하면_달려있던_투표기록도_같이_삭제된다() {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        Long optionId = poll.getOptions().get(0).getId();
        pollService.vote(poll.getCode(), optionId, "voter-1");
        backdateCreatedAt(poll.getCode(), LocalDateTime.now().minusDays(8));

        pollService.deleteExpiredPolls();
        pollRepository.flush();

        assertThat(voteRepository.findAll()).isEmpty();
    }

    private void backdateCreatedAt(String code, LocalDateTime createdAt) {
        jdbcTemplate.update("UPDATE poll SET created_at = ? WHERE code = ?", createdAt, code);
    }

    @Test
    void 관리자_토큰은_DB_레벨에서도_유일해야_한다() {
        Poll first = new Poll("111111", "첫 투표", "same-token", null);
        pollRepository.saveAndFlush(first);

        Poll second = new Poll("222222", "둘째 투표", "same-token", null);

        assertThatThrownBy(() -> pollRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
