package com.booklog.domain.community.similarity;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class QuoteTokenizer {

    private static final List<String> PARTICLES = List.of(
            "으로부터", "에게서", "에서는",
            "에게", "에서", "으로", "까지", "부터", "처럼", "보다",
            "은", "는", "이", "가", "을", "를", "의", "에",
            "와", "과", "도", "만"
    );

    /**
     * 정규화된 문장을 공백으로 분리하고 조사와 중복을 제거한다.
     * [검증 결과] 긴 조사 우선 제거, 빈 입력 방어, 입력 순서 유지 및 중복 제거가 정상 동작한다.
     */
    public Set<String> tokenize(String normalizedText) {
        Set<String> tokens = new LinkedHashSet<>();
        if (normalizedText == null || normalizedText.isBlank()) {
            return tokens;
        }

        for (String token : normalizedText.split("\\s+")) {
            String strippedToken = stripParticle(token);
            if (!strippedToken.isBlank()) {
                tokens.add(strippedToken);
            }
        }
        return tokens;
    }

    private String stripParticle(String token) {
        for (String particle : PARTICLES) {
            if (token.endsWith(particle) && token.length() > particle.length()) {
                return token.substring(0, token.length() - particle.length());
            }
        }
        return token;
    }
}
