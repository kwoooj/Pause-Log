package com.booklog.domain.community.service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.booklog.domain.community.similarity.InclusionSimilarityCalculator;
import com.booklog.domain.community.similarity.QuoteNormalizer;
import com.booklog.domain.community.similarity.QuoteSimilarityResult;
import com.booklog.domain.community.similarity.QuoteTokenizer;
import com.booklog.domain.pauselog.model.PauseLog;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class QuoteSimilarityService {

    // 포함 유사도 운영 기준과 짧은 인용구 오탐을 막기 위한 최소 조건을 관리한다.
    private static final double MATCH_THRESHOLD = 0.6;
    private static final int MIN_SHORTER_TOKEN_COUNT = 3;
    private static final int MIN_COMMON_TOKEN_COUNT = 2;

    private final QuoteNormalizer quoteNormalizer;
    // 자카드 유사도 대신 포함 유사도를 계산하는 전용 계산기를 사용한다.
    private final InclusionSimilarityCalculator similarityCalculator;

    private final QuoteTokenizer quoteTokenizer;
    
    /*
     * [오류 교정 6번 - 토큰 추출 의존성 교체 예정 위치]
     * 역할: 구체 클래스 QuoteTokenizer 대신 QuoteTokenExtractor 인터페이스에 의존한다.
     * 이벤트·매칭 갱신·포함 유사도 계산을 변경하지 않고 형태소 분석 구현체를 교체할 수 있다.
     *
     * 적용 예정 필드(현재 실행 코드 아님):
     * private final QuoteTokenExtractor tokenExtractor;
     *
     * 적용 예정 호출(현재 실행 코드 아님):
     * Set<String> sourceTokens = tokenExtractor.extract(normalizedSource);
     * Set<String> targetTokens = tokenExtractor.extract(normalizedTarget);
     *
     * 실제 적용 시 quoteTokenizer 필드와 기존 tokenize 호출을 중복 유지하지 않는다.
     * 형태소 분석기로 교체하는 배포에서는 기존 pause_log_matches 전체 재계산이 필요하다.
     */

    /**
     * 기준 로그와 후보들의 인용구를 비교해 임계값 이상의 결과를 유사도 내림차순으로 반환한다.
     * [검증 결과] 0.6 경계값 포함, 낮은 점수·자기 자신·null 제외, 동점 ID 정렬이 정상 동작한다.
     */
    public List<QuoteSimilarityResult> findSimilarQuotes(
            PauseLog source,
            List<PauseLog> candidates) {

        if (source == null
                || source.getQuotedText() == null
                || source.getQuotedText().isBlank()
                || candidates == null
                || candidates.isEmpty()) {
            return List.of();
        }

        String normalizedSource = quoteNormalizer.normalize(source.getQuotedText());
        Set<String> sourceTokens = quoteTokenizer.tokenize(normalizedSource);

        if (sourceTokens.isEmpty()) {
            return List.of();
        }

        return candidates.stream()
                .filter(Objects::nonNull)
                .filter(candidate -> candidate.getLogId() != null)
                .filter(candidate -> !candidate.getLogId().equals(source.getLogId()))
                .filter(candidate -> candidate.getQuotedText() != null)
                .filter(candidate -> !candidate.getQuotedText().isBlank())
                .map(candidate -> compare(sourceTokens, candidate))
                .filter(Objects::nonNull)
                .sorted(Comparator
                        .comparingDouble(QuoteSimilarityResult::getSimilarityScore)
                        .reversed()
                        .thenComparing(QuoteSimilarityResult::getTargetLogId))
                .toList();
    }

    private QuoteSimilarityResult compare(Set<String> sourceTokens, PauseLog candidate) {
        String normalizedTarget = quoteNormalizer.normalize(candidate.getQuotedText());
        Set<String> targetTokens = quoteTokenizer.tokenize(normalizedTarget);

        if (targetTokens.isEmpty()) {
            return null;
        }

        // 포함 유사도 특성상 짧은 문장이 과매칭되지 않도록 토큰 수와 공통 토큰 수를 먼저 검증한다.
        int shorterTokenCount = similarityCalculator.countShorterTokens(sourceTokens, targetTokens);
        int commonTokenCount = similarityCalculator.countCommonTokens(sourceTokens, targetTokens);
        if (shorterTokenCount < MIN_SHORTER_TOKEN_COUNT
                || commonTokenCount < MIN_COMMON_TOKEN_COUNT) {
            return null;
        }

        double score = similarityCalculator.calculate(sourceTokens, targetTokens);
        if (score < MATCH_THRESHOLD) {
            return null;
        }

        return new QuoteSimilarityResult(candidate.getLogId(), score);
    }
}
