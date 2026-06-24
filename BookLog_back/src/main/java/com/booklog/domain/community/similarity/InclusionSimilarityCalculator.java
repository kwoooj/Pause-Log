package com.booklog.domain.community.similarity;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class InclusionSimilarityCalculator {

    /**
     * 두 토큰 집합의 교집합 크기를 더 짧은 쪽 토큰 수로 나눈 포함 유사도를 계산한다.
     */
    public double calculate(Set<String> source, Set<String> target) {
        int shorterTokenCount = countShorterTokens(source, target);
        if (shorterTokenCount == 0) {
            return 0.0;
        }

        return (double) countCommonTokens(source, target) / shorterTokenCount;
    }

    /**
     * 두 토큰 집합이 함께 가진 고유 토큰 개수를 계산한다.
     */
    public int countCommonTokens(Set<String> source, Set<String> target) {
        if (source == null || target == null || source.isEmpty() || target.isEmpty()) {
            return 0;
        }

        Set<String> intersection = new HashSet<>(source);
        intersection.retainAll(target);
        return intersection.size();
    }

    /**
     * 포함 유사도의 분모로 사용할 더 짧은 쪽의 고유 토큰 개수를 계산한다.
     */
    public int countShorterTokens(Set<String> source, Set<String> target) {
        if (source == null || target == null || source.isEmpty() || target.isEmpty()) {
            return 0;
        }

        return Math.min(source.size(), target.size());
    }
}
