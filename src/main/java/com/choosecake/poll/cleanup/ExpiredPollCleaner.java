package com.choosecake.poll.cleanup;

import com.choosecake.poll.PollService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredPollCleaner {
    private final PollService pollService;

    @Scheduled(fixedRateString = "${app.poll.cleanup-interval-ms:86400000}")
    public void cleanup() {
        int deletedCount = pollService.deleteExpiredPolls();
        log.info("만료된 투표 {}건을 정리했습니다.", deletedCount);
    }
}
