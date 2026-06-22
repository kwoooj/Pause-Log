package com.booklog.domain.community.similarity;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class QuoteNormalizer {

    /**
     * 인용구를 유사도 계산에 사용할 수 있는 일관된 문자열로 정규화한다.
     * [검증 결과] null 방어, NFKC 변환, 소문자화, 특수문자·연속 공백 정리가 정상 동작한다.
     */
    public String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);

        normalized = normalized.replaceAll("[^\\p{L}\\p{N}\\s]", " ");
        return normalized.replaceAll("\\s+", " ").trim();
    }
}
