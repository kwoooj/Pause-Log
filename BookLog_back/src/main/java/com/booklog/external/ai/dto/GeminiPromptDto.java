package com.booklog.external.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

public class GeminiPromptDto {

    /**
     * 커뮤니티 유사도 매칭 응답 DTO
     */
    @Getter
    @NoArgsConstructor
    public static class SimilarityResponse {
        @JsonProperty("similarity_score")
        private Double similarityScore;

        @JsonProperty("matched_reason")
        private String matchedReason;
    }

    /**
     * 주간 리포트 요약 응답 DTO (배치용)
     */
    @Getter
    @NoArgsConstructor
    public static class WeeklyReportResponse {
        private String summary;
        private List<String> keywords;
        
        @JsonProperty("quote_of_the_week")
        private String quoteOfTheWeek;
    }
}