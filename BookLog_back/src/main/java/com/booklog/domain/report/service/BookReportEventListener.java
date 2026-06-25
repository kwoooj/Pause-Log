package com.booklog.domain.report.service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.report.dao.BookReportDao;
import com.booklog.domain.report.dto.ReportDto;
import com.booklog.domain.report.event.BookCompletedEvent;
import com.booklog.domain.report.model.BookReport;
import com.booklog.domain.report.model.ReportStatus;
import com.booklog.external.springai.SpringAiBookReportService;
import com.booklog.external.springai.util.WordFrequencyUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookReportEventListener {

    private final PauseLogDao pauseLogDao;
    private final BookReportDao reportDao;
    private final SpringAiBookReportService springAiBookReportService;
    private final ObjectMapper objectMapper;

    /**
     * @TransactionalEventListener(AFTER_COMMIT) — 트랜잭션이 커밋된 뒤에 실행되므로
     * INSERT된 PENDING 레코드가 DB에 확정된 상태에서 조회 가능.
     */
    @Async("bookReportExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBookCompleted(BookCompletedEvent event) {
        log.info("📚 [Report] 유저 [{}]의 [{}] AI 리포트 생성 시작", event.getUserId(), event.getBookTitle());

        // reportId가 이벤트에 포함돼 있으면 직접 사용, 없으면 DB에서 조회
        Integer reportId = event.getReportId();
        if (reportId == null) {
            Optional<ReportDto.Response> pendingOpt =
                    reportDao.selectLatestByUserAndIsbn(event.getUserId(), event.getIsbn());
            if (pendingOpt.isEmpty()) {
                log.warn("📚 [Report] PENDING 리포트를 찾을 수 없음 — 유저: {}, isbn: {}",
                        event.getUserId(), event.getIsbn());
                return;
            }
            reportId = pendingOpt.get().getReportId();
        }

        // AI 리포트 생성
        String aiContext = springAiBookReportService.generateBookReport(
                event.getUserId(), event.getIsbn(), event.getBookTitle());

        // 단어 빈도 계산 후 AI 결과 JSON에 병합
        if (aiContext != null && !aiContext.isBlank()) {
            try {
                List<PauseLogDto.Response> allLogs =
                        pauseLogDao.selectLogsByUserAndIsbn(event.getUserId(), event.getIsbn());

                List<WordFrequencyUtil.WordEntry> topQuoteWords = WordFrequencyUtil.topWords(
                        allLogs.stream()
                               .map(l -> new WordFrequencyUtil.TextEntry(l.getQuotedText(), l.getPageNum()))
                               .collect(Collectors.toList()), 3);

                List<WordFrequencyUtil.WordEntry> topInsightWords = WordFrequencyUtil.topWords(
                        allLogs.stream()
                               .map(l -> new WordFrequencyUtil.TextEntry(l.getComment(), l.getPageNum()))
                               .collect(Collectors.toList()), 3);

                ObjectNode node = (ObjectNode) objectMapper.readTree(aiContext);
                node.remove("flowAnalysis");  // 구버전 필드 제거
                node.set("topQuoteWords",   objectMapper.valueToTree(topQuoteWords));
                node.set("topInsightWords", objectMapper.valueToTree(topInsightWords));
                aiContext = objectMapper.writeValueAsString(node);

                log.info("📚 [Report] 단어 빈도 병합 완료 — 인용구 Top3: {}, 생각 Top3: {}",
                        topQuoteWords, topInsightWords);
            } catch (Exception e) {
                log.warn("📚 [Report] 단어 빈도 병합 실패 (AI 결과는 그대로 저장) — {}", e.getMessage());
            }
        }

        ReportStatus status = (aiContext != null && !aiContext.isBlank())
                ? ReportStatus.COMPLETED
                : ReportStatus.FAILED;

        int logCount = pauseLogDao.countLogsByUserAndIsbn(event.getUserId(), event.getIsbn());
        reportDao.updateReportResult(reportId, aiContext, logCount, status);

        log.info("📚 [Report] 리포트 UPDATE 완료 — reportId: {}, status: {}", reportId, status);
    }
}
