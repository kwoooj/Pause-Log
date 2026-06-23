package com.booklog.external.springai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Spring AI .entity() structured output 수신용 DTO
 * AI가 반환하는 독서 리포트 JSON을 타입 안전하게 매핑합니다.
 *
 * @JsonProperty: Jackson이 RecordDeserializer(생성자 방식)를 사용하도록 강제.
 * 미적용 시 BeanDeserializer(setter 방식)로 폴백되어 AI가 중복 키를 생성할 때 실패함.
 */
public record BookReportResult(
        @JsonProperty("bookIntroduction") String bookIntroduction,
        @JsonProperty("flowSegments")     List<FlowSegment> flowSegments,
        @JsonProperty("flowAnalysis")     String flowAnalysis
) {

    public record FlowSegment(
            @JsonProperty("tag")     String tag,
            @JsonProperty("pageNum") Integer pageNum,
            @JsonProperty("logDate") String logDate,
            @JsonProperty("mainLog") String mainLog,
            @JsonProperty("insight") String insight
    ) {}
}
