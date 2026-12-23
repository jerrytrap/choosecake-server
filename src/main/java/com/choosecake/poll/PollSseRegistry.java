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
        emittersByCode.computeIfAbsent(code, key -> new CopyOnWriteArrayList<>()).add(emitter);
    }

    public void remove(String code, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByCode.get(code);
        if (emitters == null) {
            return;
        }

        emitters.remove(emitter);
        if (emitters.isEmpty()) {
            emittersByCode.remove(code);
        }
    }

    public Set<String> activeCodes() {
        return emittersByCode.keySet();
    }

    public List<SseEmitter> get(String code) {
        return emittersByCode.getOrDefault(code, List.of());
    }
}
