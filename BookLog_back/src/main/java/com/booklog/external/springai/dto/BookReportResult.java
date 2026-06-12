package com.booklog.external.springai.dto;

import java.util.List;

/**
 * Spring AI .entity() structured output 수신용 DTO
 * AI가 반환하는 독서 리포트 JSON을 타입 안전하게 매핑합니다.
 */
public record BookReportResult(
        String bookIntroduction,
        List<String> keywords,
        List<FlowSegment> flowSegments,
        List<Theme> themes,
        List<ReadingStyle> readingStyle,
        List<Insight> insights
) {

    public record FlowSegment(
            String tag,
            String mainLog,
            String insight
    ) {}

    public record Theme(
            String name,
            String description
    ) {}

    public record ReadingStyle(
            String type,
            String description
    ) {}

    public record Insight(
            String title,
            String description
    ) {}
}
