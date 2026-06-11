package com.booklog.domain.report.model;
/**
 * 리포트 처리 상태 Enum
 */
public enum ReportStatus {
    PENDING,    // 이벤트 수신 후 처리 중
    COMPLETED,  // AI 요약 및 PDF 생성 완료
    FAILED      // 외부 AI API 통신 오류 등 작업 실패
}

