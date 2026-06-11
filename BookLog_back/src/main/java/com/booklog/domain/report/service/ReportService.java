package com.booklog.domain.report.service;

import com.booklog.domain.report.dto.ReportDto;
import java.util.List;

/**
 * 주간 리포트 관련 비즈니스 로직을 정의하는 Service Interface
 */
public interface ReportService {
    
    // 내 리포트 목록 조회
    List<ReportDto.Response> getMyReports(String userId, int page, int size);
    
    // 리포트 단건 상세 조회
    ReportDto.Response getReportDetail(String userId, Integer reportId);
}