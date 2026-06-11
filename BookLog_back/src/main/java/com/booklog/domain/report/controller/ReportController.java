package com.booklog.domain.report.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.report.service.ReportService;
import com.booklog.domain.report.dto.ReportDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Report API", description = "마이페이지 주간 독서 AI 리포트 조회 API")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    // Dao 대신 분리된 비즈니스 로직(Service) 인터페이스를 주입받습니다.
    private final ReportService reportService;

    /**
     * [GET] 내 리포트 목록 페이징 조회
     */
    @Operation(summary = "내 리포트 목록 조회", description = "배치로 생성된 주간 리포트 목록을 페이징하여 가져옵니다.")
    @GetMapping
    public ResponseEntity<List<ReportDto.Response>> getMyReports(
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        
        // 비즈니스 로직은 서비스에게 위임하고, 컨트롤러는 결과만 반환합니다.
        List<ReportDto.Response> responses = reportService.getMyReports(userId, page, size);
        return ResponseEntity.ok(responses);
    }

    /**
     * [GET] 리포트 상세 조회
     */
    @Operation(summary = "리포트 상세 조회", description = "특정 주간 리포트의 상세 정보(AI 요약본, PDF 링크 등)를 가져옵니다.")
    @GetMapping("/{reportId}")
    public ResponseEntity<ReportDto.Response> getReportDetail(
            @AuthenticationPrincipal String userId,
            @PathVariable("reportId") Integer reportId) {
            
        ReportDto.Response response = reportService.getReportDetail(userId, reportId);
        return ResponseEntity.ok(response);
    }
}