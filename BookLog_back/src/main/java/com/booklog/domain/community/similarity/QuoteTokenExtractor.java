/*
 * [오류 교정 6번 - 토큰 추출 계약 자리표시자]
 *
 * 현재 파일은 주석만 포함하므로 기존 QuoteTokenizer 주입이나 계산 흐름에 영향을 주지 않는다.
 *
 * 역할:
 * 현재 공백·조사 제거 방식과 향후 형태소 분석 방식이 동일한 Set<String> 계약을
 * 사용하게 하여 QuoteSimilarityService가 구체 토크나이저에 의존하지 않도록 한다.
 */
package com.booklog.domain.community.similarity;

import java.util.Set;

public interface QuoteTokenExtractor {
    Set<String> extract(String normalizedText);
}

// 향후 형태소 분석기는 MorphologyQuoteTokenizer 같은 별도 구현체로 추가한다.
// 기존 QuoteTokenizer 로직을 직접 덮어쓰지 않는다.
