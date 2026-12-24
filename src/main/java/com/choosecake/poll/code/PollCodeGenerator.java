package com.choosecake.poll.code;

import com.choosecake.poll.PollRepository;
import java.security.SecureRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PollCodeGenerator {
    public static final String PATTERN = "^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{6}$";
    public static final String PATTERN_MESSAGE = "투표 코드 형식이 올바르지 않습니다.";

    private static final int CODE_LENGTH = 6;
    private static final String CODE_CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PollRepository pollRepository;

    public String generateUnique() {
        String code;

        do {
            code = generate();
        } while (pollRepository.existsByCode(code));

        return code;
    }

    private String generate() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);

        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_CHARACTERS.charAt(RANDOM.nextInt(CODE_CHARACTERS.length())));
        }

        return sb.toString();
    }
}
