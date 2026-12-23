package com.choosecake.poll;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class PollSseRegistry {
    private final Map<String, List<SseEmitter>> emittersByCode = new ConcurrentHashMap<>();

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
}
