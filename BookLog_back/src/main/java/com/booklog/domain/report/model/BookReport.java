package com.booklog.domain.report.model;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookReport {
    private Integer reportId;
    private String userId;
    private String isbn;              // 완독한 도서 ISBN
    private Integer logCount;         // 해당 도서에 작성한 퍼즈로그 총 개수
    private String aiContext;         // AI 리포트 JSON (생각 변화, 단어 빈도 등)
    private ReportStatus status;
    private LocalDateTime createdAt;
    private Integer logCountSnapshot; // 리포트 생성 시점의 로그 수 (재발행 조건 비교용)
}
