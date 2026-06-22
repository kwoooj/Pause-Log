package com.booklog.domain.community.service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.booklog.domain.community.similarity.JaccardSimilarityCalculator;
import com.booklog.domain.community.similarity.QuoteNormalizer;
import com.booklog.domain.community.similarity.QuoteSimilarityResult;
import com.booklog.domain.community.similarity.QuoteTokenizer;
import com.booklog.domain.pauselog.model.PauseLog;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class QuoteSimilarityService {

    private static final double MATCH_THRESHOLD = 0.6;

    private final QuoteNormalizer quoteNormalizer;
    private final QuoteTokenizer quoteTokenizer;
    private final JaccardSimilarityCalculator similarityCalculator;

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
                .filter(result -> result.getSimilarityScore() >= MATCH_THRESHOLD)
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

        double score = similarityCalculator.calculate(sourceTokens, targetTokens);
        return new QuoteSimilarityResult(candidate.getLogId(), score);
    }
}
