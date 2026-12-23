package com.choosecake.poll;

import com.choosecake.common.BusinessException;
import com.choosecake.poll.dto.PollResultResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
@RequiredArgsConstructor
public class PollResultBroadcaster {
    private final PollSseRegistry registry;
    private final PollService pollService;

    @Scheduled(fixedRateString = "${app.sse.broadcast-interval-ms:1000}")
    public void broadcast() {
        for (String code : registry.activeCodes()) {
            broadcastOne(code);
        }
    }

    private void broadcastOne(String code) {
        List<SseEmitter> emitters = registry.get(code);
        if (emitters.isEmpty()) {
            return;
        }

        PollResultResponse result;
        try {
            result = pollService.getResults(code);
        } catch (BusinessException e) {
            completeAll(code, emitters);
            return;
        }

        send(code, emitters, result);

        if (result.closed()) {
            completeAll(code, registry.get(code));
        }
    }

    private void send(String code, List<SseEmitter> emitters, PollResultResponse result) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(
                        SseEmitter.event().name("result").data(result, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException e) {
                emitter.complete();
                registry.remove(code, emitter);
            }
        }
    }

    private void completeAll(String code, List<SseEmitter> emitters) {
        for (SseEmitter emitter : emitters) {
            emitter.complete();
            registry.remove(code, emitter);
        }
    }
}
