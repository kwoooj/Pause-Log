package com.booklog.domain.report.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklog.domain.report.service.ReportService;
import com.booklog.domain.report.dto.ReportDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Report API", description = "AI 독서 리포트 API")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "내 리포트 목록 조회")
    @GetMapping
    public ResponseEntity<List<ReportDto.Response>> getMyReports(
            @AuthenticationPrincipal String userId,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ResponseEntity.ok(reportService.getMyReports(userId, page, size));
    }

    @Operation(summary = "리포트 상세 조회")
    @GetMapping("/{reportId}")
    public ResponseEntity<ReportDto.Response> getReportDetail(
            @AuthenticationPrincipal String userId,
            @PathVariable("reportId") Integer reportId) {
        return ResponseEntity.ok(reportService.getReportDetail(userId, reportId));
    }

    @Operation(summary = "ISBN으로 내 리포트 조회", description = "isbn 기준 가장 최신 리포트를 조회합니다.")
    @GetMapping("/isbn/{isbn}")
    public ResponseEntity<ReportDto.Response> getReportByIsbn(
            @AuthenticationPrincipal String userId,
            @PathVariable("isbn") String isbn) {
        return ResponseEntity.ok(reportService.getReportByIsbn(userId, isbn));
    }

    @Operation(summary = "독서 리포트 발행 요청",
               description = "'다 읽었어요' 상태 + 퍼즈 로그 5건 이상인 경우 AI 리포트를 비동기 생성합니다.")
    @PostMapping("/isbn/{isbn}/generate")
    public ResponseEntity<ReportDto.GenerateResponse> generateReport(
            @AuthenticationPrincipal String userId,
            @PathVariable("isbn") String isbn) {
        ReportDto.GenerateResponse response = reportService.generateReport(userId, isbn);
        return ResponseEntity.accepted().body(response);
    }
}
