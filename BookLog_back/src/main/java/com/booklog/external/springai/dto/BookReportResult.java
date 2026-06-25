package com.booklog.external.springai.dto;

import com.booklog.external.springai.util.WordFrequencyUtil;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Spring AI .entity() structured output 수신용 DTO
 * AI가 반환하는 독서 리포트 JSON을 타입 안전하게 매핑합니다.
 *
 * topQuoteWords / topInsightWords 는 AI가 빈 배열로 반환하며,
 * BookReportEventListener에서 서버 계산 값으로 대체됩니다.
 */
public record BookReportResult(
        @JsonProperty("bookIntroduction")  String bookIntroduction,
        @JsonProperty("flowSegments")      List<FlowSegment> flowSegments,
        @JsonProperty("topQuoteWords")     List<WordFrequencyUtil.WordEntry> topQuoteWords,
        @JsonProperty("topInsightWords")   List<WordFrequencyUtil.WordEntry> topInsightWords,
        @JsonProperty("recommendedBooks")  List<RecommendedBook> recommendedBooks
) {

    public record FlowSegment(
            @JsonProperty("tag")     String tag,
            @JsonProperty("pageNum") Integer pageNum,
            @JsonProperty("logDate") String logDate,
            @JsonProperty("mainLog") String mainLog,
            @JsonProperty("insight") String insight
    ) {}

    public record RecommendedBook(
            @JsonProperty("title")  String title,
            @JsonProperty("author") String author,
            @JsonProperty("reason") String reason,
            @JsonProperty("tags")   List<String> tags
    ) {}
}
