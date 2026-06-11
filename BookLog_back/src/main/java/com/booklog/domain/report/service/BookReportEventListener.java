package com.booklog.domain.report.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.report.dao.BookReportDao;
import com.booklog.domain.report.event.BookCompletedEvent;
import com.booklog.domain.report.model.BookReport;
import com.booklog.domain.report.model.ReportStatus;
import com.booklog.external.ai.GeminiAiClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookReportEventListener {

    private final PauseLogDao pauseLogDao;
    private final BookReportDao reportDao;
    private final GeminiAiClient aiClient;

    @Async("bookReportExecutor")
    @EventListener
    public void handleBookCompleted(BookCompletedEvent event) {
        log.info("📚 [Report] 유저 [{}]의 [{}] 완독 리포트 생성 시작", event.getUserId(), event.getBookTitle());

        List<PauseLogDto.Response> logs = pauseLogDao.selectLogsByUserAndIsbn(event.getUserId(), event.getIsbn());

        if (logs.isEmpty()) {
            log.info("📚 [Report] 퍼즈 로그가 없어 리포트 생성을 건너뜁니다.");
            return;
        }

        String logContents = logs.stream()
                .map(l -> String.format("- p.%d | 인용구: [%s] | 감상: %s",
                        l.getPageNum(), l.getQuotedText(), l.getComment()))
                .collect(Collectors.joining("\n"));

        String aiSummary = "";
        try {
            aiSummary = aiClient.generateBookReport(event.getBookTitle(), logContents);
            log.info("📚 [Report] AI 리포트 요약 완료");
        } catch (Exception e) {
            log.error("📚 [Report] AI 리포트 요약 실패: {}", e.getMessage());
        }

        String aiBookRecommendation = "";
        try {
            aiBookRecommendation = aiClient.generateBookIntroduction(event.getBookTitle(), logContents);
            log.info("📚 [Report] AI 책 소개 생성 완료");
        } catch (Exception e) {
            log.error("📚 [Report] AI 책 소개 생성 실패: {}", e.getMessage());
        }

        ReportStatus status = aiSummary.isBlank() ? ReportStatus.FAILED : ReportStatus.COMPLETED;
        String mockPdfUrl = status == ReportStatus.COMPLETED
                ? "https://cdn.booklog.com/reports/" + event.getUserId() + "_" + event.getIsbn() + ".pdf"
                : null;

        BookReport report = BookReport.builder()
                .userId(event.getUserId())
                .isbn(event.getIsbn())
                .logCount(logs.size())
                .aiSummary(aiSummary.isBlank() ? null : aiSummary)
                .aiBookRecommendation(aiBookRecommendation.isBlank() ? null : aiBookRecommendation)
                .pdfUrl(mockPdfUrl)
                .status(status)
                .build();

        reportDao.insertReport(report);
        log.info("📚 [Report] 유저 [{}]의 [{}] 리포트 저장 완료 (status: {})", event.getUserId(), event.getBookTitle(), status);
    }
}
