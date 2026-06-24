package com.booklog.domain.community.similarity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

class InclusionSimilarityCalculatorTest {

    private final InclusionSimilarityCalculator calculator = new InclusionSimilarityCalculator();

    @Test
    void calculateReturnsOneWhenShorterTokensAreAllIncluded() {
        Set<String> source = Set.of("마음", "쉽게", "흔들렸다");
        Set<String> target = Set.of("마음", "쉽게", "흔들렸다", "그러나", "다시", "침묵했다");

        double result = calculator.calculate(source, target);

        assertThat(result).isEqualTo(1.0);
    }

    @Test
    void calculateReturnsZeroWhenEitherTokenSetIsEmpty() {
        double result = calculator.calculate(Set.of("마음"), Set.of());

        assertThat(result).isZero();
    }

    @Test
    void countCommonAndShorterTokensReturnsValuesForGuardConditions() {
        Set<String> source = Set.of("마음", "쉽게", "흔들렸다");
        Set<String> target = Set.of("마음", "쉽게", "조용했다", "다시");

        assertThat(calculator.countCommonTokens(source, target)).isEqualTo(2);
        assertThat(calculator.countShorterTokens(source, target)).isEqualTo(3);
    }
}
