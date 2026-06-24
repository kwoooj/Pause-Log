package com.booklog.domain.community.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.booklog.domain.community.similarity.InclusionSimilarityCalculator;
import com.booklog.domain.community.similarity.QuoteNormalizer;
import com.booklog.domain.community.similarity.QuoteTokenizer;
import com.booklog.domain.pauselog.model.PauseLog;

class QuoteSimilarityServiceTest {

    private final QuoteSimilarityService service = new QuoteSimilarityService(
            new QuoteNormalizer(),
            new InclusionSimilarityCalculator(),
            new QuoteTokenizer()
    );

    @Test
    void findSimilarQuotesIncludesCandidateWhenInclusionScorePassesGuardConditions() {
        PauseLog source = log(1, "마음은 쉽게 흔들렸다");
        PauseLog candidate = log(2, "마음은 쉽게 흔들렸다 그러나 다시 침묵했다");

        var results = service.findSimilarQuotes(source, List.of(candidate));

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTargetLogId()).isEqualTo(2);
        assertThat(results.get(0).getSimilarityScore()).isEqualTo(1.0);
    }

    @Test
    void findSimilarQuotesExcludesCandidateWhenShorterTokenCountIsTooSmall() {
        PauseLog source = log(1, "사랑");
        PauseLog candidate = log(2, "사랑은 모든 것을 견딘다");

        var results = service.findSimilarQuotes(source, List.of(candidate));

        assertThat(results).isEmpty();
    }

    @Test
    void findSimilarQuotesExcludesCandidateWhenCommonTokenCountIsTooSmall() {
        PauseLog source = log(1, "깊은 마음 흔들림");
        PauseLog candidate = log(2, "깊은 바다 침묵");

        var results = service.findSimilarQuotes(source, List.of(candidate));

        assertThat(results).isEmpty();
    }

    @Test
    void findSimilarQuotesExcludesCandidateWhenInclusionScoreIsTooLow() {
        PauseLog source = log(1, "봄 여름 가을 겨울 바람");
        PauseLog candidate = log(2, "봄 여름 바다 숲길 하늘");

        var results = service.findSimilarQuotes(source, List.of(candidate));

        assertThat(results).isEmpty();
    }

    private PauseLog log(Integer logId, String quotedText) {
        return PauseLog.builder()
                .logId(logId)
                .quotedText(quotedText)
                .build();
    }
}
