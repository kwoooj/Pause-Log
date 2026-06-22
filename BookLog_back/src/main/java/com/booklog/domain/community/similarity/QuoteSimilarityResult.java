package com.booklog.domain.community.similarity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QuoteSimilarityResult {

    // [검증 결과] 전체 인자 생성자와 두 getter가 컴파일 및 실행 단계에서 정상 동작한다.
    private final Integer targetLogId;
    private final double similarityScore;
}
