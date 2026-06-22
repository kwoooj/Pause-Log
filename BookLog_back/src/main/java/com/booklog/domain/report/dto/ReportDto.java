package com.booklog.domain.report.dto;

import com.booklog.domain.report.model.ReportStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public class ReportDto {

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "완독 리포트 응답")
    public static class Response {
        private Integer reportId;
        private String isbn;
        private Integer logCount;
        private Integer logCountSnapshot;  // 재발행 조건 비교용 (생성 시점 로그 수)
        private String aiSummary;
        private String aiBookRecommendation;
        private String pdfUrl;
        private ReportStatus status;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "리포트 발행 응답")
    public static class GenerateResponse {
        private String message;
        private Integer reportId;
    }
}
