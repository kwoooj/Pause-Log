package com.booklog.domain.report.dao;

import com.booklog.domain.report.dto.ReportDto;
import com.booklog.domain.report.model.BookReport;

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
}
