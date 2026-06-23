package com.booklog.domain.community.similarity;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class QuoteTokenizer implements QuoteTokenExtractor {

    /*
     * [오류 교정 6번 - 토큰 추출 인터페이스 적용 예정 위치]
     * 역할: 현재 검증된 공백 분리·조사 제거 로직은 그대로 유지하면서
     * 향후 형태소 분석 구현체와 동일한 QuoteTokenExtractor 계약을 사용한다.
     *
     * 적용 예정 클래스 선언(현재 실행 코드 아님):
     * public class QuoteTokenizer implements QuoteTokenExtractor
     */
    @Override
    public Set<String> extract(String normalizedText) {
        return tokenize(normalizedText);
    }

    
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
