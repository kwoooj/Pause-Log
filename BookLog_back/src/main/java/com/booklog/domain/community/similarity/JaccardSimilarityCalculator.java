package com.booklog.domain.community.similarity;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class JaccardSimilarityCalculator {

    /**
     * 두 토큰 집합의 교집합 크기를 합집합 크기로 나눈 자카드 유사도를 계산한다.
     * [검증 결과] null·빈 집합은 0.0이며 교집합 1, 합집합 3인 경우 1/3을 반환한다.
     */
    public double calculate(Set<String> source, Set<String> target) {
        if (source == null || target == null || source.isEmpty() || target.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(source);
        intersection.retainAll(target);

        Set<String> union = new HashSet<>(source);
        union.addAll(target);

        return (double) intersection.size() / union.size();
    }
}
