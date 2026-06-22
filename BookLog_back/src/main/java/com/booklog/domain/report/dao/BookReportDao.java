package com.booklog.domain.report.dao;

import com.booklog.domain.report.dto.ReportDto;
import com.booklog.domain.report.model.BookReport;
import com.booklog.domain.report.model.ReportStatus;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface BookReportDao {

    void insertReport(BookReport report);

    List<ReportDto.Response> selectMyReports(
            @Param("userId") String userId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    Optional<ReportDto.Response> selectReportDetail(
            @Param("reportId") Integer reportId,
            @Param("userId") String userId);

    /**
     * isbn 기준 해당 유저의 가장 최신 리포트 조회 (ReportDetailView 연결용)
     */
    Optional<ReportDto.Response> selectReportByIsbn(
            @Param("userId") String userId,
            @Param("isbn") String isbn);

    Optional<ReportDto.Response> selectLatestByUserAndIsbn(@Param("userId") String userId, @Param("isbn") String isbn);

    int countTodayReports(@Param("userId") String userId, @Param("isbn") String isbn);

    void updateReportResult(@Param("reportId") Integer reportId, @Param("aiSummary") String aiSummary, @Param("logCountSnapshot") Integer logCountSnapshot, @Param("status") ReportStatus status);
}
