package com.choosecake.poll;

import static java.util.stream.Collectors.*;

import com.choosecake.common.BusinessException;
import com.choosecake.common.ErrorCode;
import com.choosecake.poll.dto.CreatePollRequest;
import com.choosecake.poll.dto.PollOptionResultResponse;
import com.choosecake.poll.dto.PollResultResponse;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PollService {
    private static final int CODE_LENGTH = 6;
    private static final String CODE_CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int DEFAULT_CLOSE_AT_MINUTES = 5;
    private static final int MAX_CLOSE_AT_HOURS = 6;

    private final PollRepository pollRepository;
    private final VoteRepository voteRepository;

    @Value("${app.poll.retention-days:7}")
    private int retentionDays;

    @Transactional
    public Poll createPoll(CreatePollRequest request, String creatorToken) {
        if (pollRepository.existsByAdminToken(creatorToken)) {
            throw new BusinessException(ErrorCode.ALREADY_HAS_ACTIVE_POLL);
        }

        Poll poll =
                new Poll(
                        generateUniqueCode(),
                        request.title(),
                        creatorToken,
                        resolveCloseAt(request.closeAt()));
        List<String> options = request.options();

        for (int i = 0; i < options.size(); i++) {
            poll.addOption(options.get(i), i);
        }

        try {
            return pollRepository.save(poll);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_HAS_ACTIVE_POLL);
        }
    }

    public Poll getPollByCode(String code) {
        return pollRepository
                .findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.POLL_NOT_FOUND));
    }

    public Poll getPollForCreator(String code, String creatorToken) {
        Poll poll = getPollByCode(code);
        verifyOwnership(poll, creatorToken);
        return poll;
    }

    @Transactional
    public void vote(String code, Long optionId, String voterToken) {
        Poll poll = getPollByCode(code);

        if (poll.isClosed()) {
            throw new BusinessException(ErrorCode.POLL_ALREADY_CLOSED);
        }

        if (voteRepository.existsByPollAndVoterToken(poll, voterToken)) {
            throw new BusinessException(ErrorCode.ALREADY_VOTED);
        }

        PollOption option =
                poll.getOptions().stream()
                        .filter(o -> o.getId().equals(optionId))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(ErrorCode.OPTION_NOT_IN_POLL));

        voteRepository.save(new Vote(poll, option, voterToken));
    }

    @Transactional
    public void close(String code, String adminToken) {
        Poll poll = getPollForCreator(code, adminToken);

        if (poll.isClosed()) {
            throw new BusinessException(ErrorCode.POLL_ALREADY_CLOSED);
        }

        poll.close();
    }

    @Transactional
    public void delete(String code, String creatorToken) {
        Poll poll = getPollForCreator(code, creatorToken);

        pollRepository.delete(poll);
    }

    public List<Poll> getPollsByCreatorToken(String creatorToken) {
        return pollRepository.findByAdminToken(creatorToken).map(List::of).orElseGet(List::of);
    }

    @Transactional
    public int deleteExpiredPolls() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retentionDays);
        return pollRepository.deleteByCreatedAtBefore(threshold);
    }

    public PollResultResponse getResults(String code) {
        Poll poll = getPollByCode(code);
        List<Vote> votes = voteRepository.findByPoll(poll);

        Map<Long, Long> voteCountByOptionId =
                votes.stream().collect(groupingBy(v -> v.getOption().getId(), counting()));

        List<PollOptionResultResponse> options =
                poll.getOptions().stream()
                        .map(option ->
                                new PollOptionResultResponse(
                                        option.getId(),
                                        option.getContent(),
                                        voteCountByOptionId.getOrDefault(option.getId(), 0L)))
                        .toList();

        return new PollResultResponse(
                poll.getCode(), poll.getTitle(), votes.size(), options, poll.isClosed());
    }

    private LocalDateTime resolveCloseAt(LocalDateTime requestedCloseAt) {
        LocalDateTime now = LocalDateTime.now();

        if (requestedCloseAt == null) {
            return now.plusMinutes(DEFAULT_CLOSE_AT_MINUTES);
        }

        if (requestedCloseAt.isAfter(now.plusHours(MAX_CLOSE_AT_HOURS))) {
            throw new BusinessException(ErrorCode.CLOSE_AT_TOO_FAR);
        }

        return requestedCloseAt;
    }

    private void verifyOwnership(Poll poll, String creatorToken) {
        if (!poll.getAdminToken().equals(creatorToken)) {
            throw new BusinessException(ErrorCode.INVALID_ADMIN_TOKEN);
        }
    }

    private String generateUniqueCode() {
        String code;

        do {
            code = generateCode();
        } while (pollRepository.existsByCode(code));

        return code;
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);

        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_CHARACTERS.charAt(RANDOM.nextInt(CODE_CHARACTERS.length())));
        }

        return sb.toString();
    }
}
