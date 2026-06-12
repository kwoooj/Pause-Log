package com.booklog.domain.pauselog.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booklog.domain.activity.service.ActivityService;
import com.booklog.domain.community.dto.AiMatchDto;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.pauselog.model.PauseLog;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PauseLogServiceImpl implements PauseLogService {

    private final PauseLogDao pauseLogDao;
    private final ApplicationEventPublisher eventPublisher;
    private final ActivityService activityService;

    /**
     * 1. 퍼즈 로그 작성
     */
    @Transactional
    public Integer createLog(String userId, PauseLogDto.CreateRequest request) {
        if (request.getLogDate() == null) {
            request.setLogDate(LocalDate.now());
        }
        PauseLog log = request.toEntity(userId);
        pauseLogDao.insertLog(log);
        
        // ==========================================
        // [추가] 1. 스트릭 갱신 (동기 처리 - 빠름)
        activityService.recordActivityAndRefreshStreak(userId, request.getLogDate());
        
        // [추가] 2. AI 매칭 비동기 이벤트 발행 (백그라운드로 던짐)
        String fullContent = request.getQuotedText() + " " + request.getComment();
        AiMatchDto.PauseLogCreatedEvent matchEvent = 
                new AiMatchDto.PauseLogCreatedEvent(log.getLogId(), userId, request.getIsbn(), fullContent);
                
        eventPublisher.publishEvent(matchEvent); // 👈 여기서 던지면 리스너가 받아서 비동기로 돕니다.
        // ==========================================
        
        return log.getLogId(); // MyBatis useGeneratedKeys 덕분에 ID가 채워져 반환됨
    }

    /**
     * 2. 단건 로그 상세 조회
     */
    public PauseLogDto.Response getLogDetail(Integer logId, String requestUserId) {
        return pauseLogDao.selectLogDetail(logId, requestUserId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않거나 삭제된 기록입니다."));
    }

    /**
     * 3. 특정 도서의 로그 리스트 (페이징 적용)
     */
    public List<PauseLogDto.Response> getLogsOfBook(String isbn, String userId, int page, int size) {
        int offset = (page - 1) * size;
        return pauseLogDao.selectPublicLogsByIsbn(isbn, userId, offset, size);
    }

    /**
     * 4. 내 기록 모아보기 (페이징 적용)
     */
    public List<PauseLogDto.Response> getMyLogs(String userId, int page, int size) {
        int offset = (page - 1) * size;
        return pauseLogDao.selectMyLogs(userId, offset, size);
    }

    /**
     * 5. 퍼즈 로그 수정 (작성자 본인 확인 필수)
     */
    @Transactional
    public void updateLog(Integer logId, String userId, PauseLogDto.UpdateRequest request) {
        PauseLog log = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 기록입니다."));

        // 권한 검증: 남의 글을 URL 해킹 등으로 수정하려는 시도 차단
        if (!log.isOwner(userId)) {
            throw new IllegalArgumentException("본인의 기록만 수정할 수 있습니다.");
        }

        /*
         * 인용구와 코멘트를 수정할 수 있도록 로직 수정
         */
        if (request.getQuotedText() == null && request.getComment() == null) {
            throw new IllegalArgumentException("수정할 값이 없습니다.");
        }
        if (request.getQuotedText() != null && request.getQuotedText().isBlank()) {
            throw new IllegalArgumentException("인용구는 빈 값으로 수정할 수 없습니다.");
        }
        if (request.getComment() != null && request.getComment().isBlank()) {
            throw new IllegalArgumentException("코멘트는 빈 값으로 수정할 수 없습니다.");
        }
        
        log.updateContent(request.getQuotedText(), request.getComment());
        
        pauseLogDao.updateLog(log);
    }

    /**
     * 6. 퍼즈 로그 삭제 (Soft Delete, 작성자 본인 확인 필수)
     */
    @Transactional
    public void deleteLog(Integer logId, String userId) {
        PauseLog log = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 기록입니다."));

        if (!log.isOwner(userId)) {
            throw new IllegalArgumentException("본인의 기록만 삭제할 수 있습니다.");
        }

        pauseLogDao.deleteLog(logId);
    }
}
