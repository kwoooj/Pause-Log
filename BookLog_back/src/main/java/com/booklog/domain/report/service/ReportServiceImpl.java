package com.booklog.domain.report.service;

import com.booklog.domain.report.dao.BookReportDao;
import com.booklog.domain.report.dto.ReportDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * ReportService의 실제 구현체
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 단순 조회용이므로 성능 최적화를 위해 readOnly 적용
public class ReportServiceImpl implements ReportService {

    private final BookReportDao reportDao;

    @Override
    public List<ReportDto.Response> getMyReports(String userId, int page, int size) {
        // 페이징 쿼리를 위한 offset 계산을 서비스 단에서 처리하여 Controller를 가볍게 유지합니다.
        int offset = (page - 1) * size;
        return reportDao.selectMyReports(userId, offset, size);
    }

    @Override
    public ReportDto.Response getReportDetail(String userId, Integer reportId) {
        // 단건 조회의 경우 리포트가 존재하지 않거나, 본인의 리포트가 아닐 경우의 예외 처리를 수행합니다.
        return reportDao.selectReportDetail(reportId, userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않거나 접근 권한이 없는 리포트입니다."));
    }
}