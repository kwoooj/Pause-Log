package com.booklog.domain.report.service;

import com.booklog.domain.report.dto.ReportDto;
import java.util.List;

public interface ReportService {

    List<ReportDto.Response> getMyReports(String userId, int page, int size);

    ReportDto.Response getReportDetail(String userId, Integer reportId);

    /** isbn 기준 최신 리포트 조회 (ReportDetailView 연결용) */
    ReportDto.Response getReportByIsbn(String userId, String isbn);

    /**
     * 독서 리포트 수동 발행 요청
     * 조건: COMPLETED 상태 + 퍼즈 로그 5건 이상
     * 조건 미충족 시 IllegalStateException
     */
    void requestGenerate(String userId, String isbn);

    /**
     * 독서 리포트 수동 발행
     * - COMPLETED 상태 + 로그 5개 이상 조건 검증
     * - 로그 변동 없으면 IllegalArgumentException (400)
     * - 1일 2회 초과 시 IllegalStateException (429)
     */
    ReportDto.GenerateResponse generateReport(String userId, String isbn);
}
