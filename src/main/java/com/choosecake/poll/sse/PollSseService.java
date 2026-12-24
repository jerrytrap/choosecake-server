package com.choosecake.poll.sse;

import com.choosecake.common.BusinessException;
import com.choosecake.poll.PollService;
import com.choosecake.poll.dto.PollResultResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
@RequiredArgsConstructor
public class PollSseService {
    private final Map<String, List<SseEmitter>> emittersByCode = new ConcurrentHashMap<>();
    private final PollService pollService;

    public SseEmitter register(String code) {
        SseEmitter emitter = new SseEmitter(0L);
        add(code, emitter);
        emitter.onCompletion(() -> remove(code, emitter));
        emitter.onTimeout(() -> remove(code, emitter));
        emitter.onError(e -> remove(code, emitter));

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("result")
                            .data(pollService.getResults(code), MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            emitter.completeWithError(e);
        }

        return emitter;
    }

    @Scheduled(fixedRateString = "${app.sse.broadcast-interval-ms:1000}")
    public void broadcast() {
        for (String code : activeCodes()) {
            broadcastOne(code);
        }
    }

    public void add(String code, SseEmitter emitter) {
        emittersByCode.compute(
                code,
                (key, emitters) -> {
                    List<SseEmitter> list =
                            emitters != null ? emitters : new CopyOnWriteArrayList<>();
                    list.add(emitter);
                    return list;
                });
    }

    public void remove(String code, SseEmitter emitter) {
        emittersByCode.computeIfPresent(
                code,
                (key, emitters) -> {
                    emitters.remove(emitter);
                    return emitters.isEmpty() ? null : emitters;
                });
    }

    public Set<String> activeCodes() {
        return emittersByCode.keySet();
    }

    public List<SseEmitter> get(String code) {
        return emittersByCode.getOrDefault(code, List.of());
    }

    private void broadcastOne(String code) {
        List<SseEmitter> emitters = get(code);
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
            completeAll(code, get(code));
        }
    }

    private void send(String code, List<SseEmitter> emitters, PollResultResponse result) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(
                        SseEmitter.event().name("result").data(result, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException e) {
                emitter.complete();
                remove(code, emitter);
            }
        }
    }

    private void completeAll(String code, List<SseEmitter> emitters) {
        for (SseEmitter emitter : emitters) {
            emitter.complete();
            remove(code, emitter);
        }
    }
}
