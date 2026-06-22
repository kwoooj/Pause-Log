package com.booklog.domain.report.service;

import com.booklog.domain.book.dao.BookDao;
import com.booklog.domain.library.dao.UserBookDao;
import com.booklog.domain.library.model.ReadingStatus;
import com.booklog.domain.library.model.UserBook;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.report.dao.BookReportDao;
import com.booklog.domain.report.dto.ReportDto;
import com.booklog.domain.report.event.BookCompletedEvent;
import com.booklog.domain.report.model.BookReport;
import com.booklog.domain.report.model.ReportStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final BookReportDao reportDao;
    private final UserBookDao userBookDao;
    private final PauseLogDao pauseLogDao;
    private final BookDao bookDao;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public List<ReportDto.Response> getMyReports(String userId, int page, int size) {
        int offset = (page - 1) * size;
        return reportDao.selectMyReports(userId, offset, size);
    }

    @Override
    public ReportDto.Response getReportDetail(String userId, Integer reportId) {
        return reportDao.selectReportDetail(reportId, userId)
                .orElseThrow(() -> new IllegalArgumentException("리포트를 찾을 수 없습니다."));
    }

    @Override
    public ReportDto.Response getReportByIsbn(String userId, String isbn) {
        return reportDao.selectLatestByUserAndIsbn(userId, isbn)
                .orElseThrow(() -> new IllegalArgumentException("해당 도서의 리포트가 없습니다."));
    }

    @Override
    @Transactional
    public void requestGenerate(String userId, String isbn) {
        // 조건 1: COMPLETED 상태 확인
        UserBook userBook = userBookDao.selectUserBookByUserIdAndIsbn(userId, isbn)
                .orElseThrow(() -> new IllegalArgumentException("내 서재에 해당 도서가 없습니다."));

        if (userBook.getStatus() != ReadingStatus.COMPLETED) {
            throw new IllegalStateException("'다 읽었어요' 상태인 도서만 리포트를 발행할 수 있습니다.");
        }

        // 조건 2: 로그 5건 이상
        List<PauseLogDto.Response> logs = pauseLogDao.selectLogsByUserAndIsbn(userId, isbn);
        if (logs.size() < 5) {
            throw new IllegalStateException(
                    "퍼즈 로그가 " + logs.size() + "건입니다. 5건 이상 작성해야 리포트를 발행할 수 있습니다.");
        }

        // 책 제목 조회 (없으면 isbn 대체)
        String bookTitle = bookDao.selectBookByIsbn(isbn)
                .map(b -> b.getTitle())
                .orElse(isbn);

        // 비동기 AI 생성 이벤트 발행
        eventPublisher.publishEvent(new BookCompletedEvent(userId, isbn, bookTitle));
    }

    @Override
    @Transactional
    public ReportDto.GenerateResponse generateReport(String userId, String isbn) {

        // 1. COMPLETED 상태 검증
        UserBook userBook = userBookDao.selectUserBookByUserIdAndIsbn(userId, isbn)
                .orElseThrow(() -> new IllegalArgumentException("서재에 등록되지 않은 도서입니다."));
        if (userBook.getStatus() != ReadingStatus.COMPLETED) {
            throw new IllegalArgumentException("'다 읽었어요' 상태인 도서만 리포트를 발행할 수 있습니다.");
        }

        // 2. 로그 수 검증
        int currentLogCount = pauseLogDao.countLogsByUserAndIsbn(userId, isbn);
        if (currentLogCount < 5) {
            throw new IllegalArgumentException("퍼즈 로그를 더 작성해주세요. (현재 " + currentLogCount + "개 / 최소 5개)");
        }

        // 3. 재발행 조건 검증
        reportDao.selectLatestByUserAndIsbn(userId, isbn).ifPresent(latest -> {
            Integer snapshot = latest.getLogCountSnapshot();
            if (snapshot != null && snapshot >= currentLogCount) {
                throw new IllegalArgumentException("새로운 로그가 없으면 리포트를 재발행할 수 없습니다.");
            }
            int todayCount = reportDao.countTodayReports(userId, isbn);
            if (todayCount >= 2) {
                throw new IllegalStateException("오늘 이미 2회 발행했습니다. 내일 다시 시도해 주세요.");
            }
        });

        // 4. PENDING 상태 레코드 INSERT
        String bookTitle = bookDao.selectBookByIsbn(isbn)
                .map(book -> book.getTitle())
                .orElse(isbn);

        BookReport report = BookReport.builder()
                .userId(userId)
                .isbn(isbn)
                .logCount(currentLogCount)
                .logCountSnapshot(0)
                .status(ReportStatus.PENDING)
                .build();
        reportDao.insertReport(report);

        // 5. 비동기 AI 생성 이벤트 발행 (reportId 포함 — 트랜잭션 커밋 후 리스너가 직접 사용)
        eventPublisher.publishEvent(new BookCompletedEvent(userId, isbn, bookTitle, report.getReportId()));

        return ReportDto.GenerateResponse.builder()
                .message("리포트 생성이 요청되었습니다. 잠시 후 확인해주세요.")
                .reportId(report.getReportId())
                .build();
    }
}
