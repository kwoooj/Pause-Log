package com.booklog.domain.pauselog.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

import com.booklog.domain.pauselog.event.PauseLogUpdatedEvent;
import com.booklog.domain.activity.service.ActivityService;
import com.booklog.domain.pauselog.dao.PauseLogDao;
import com.booklog.domain.pauselog.dto.PauseLogDto;
import com.booklog.domain.pauselog.event.PauseLogCreatedEvent;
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
        // 히트맵은 사용자 지정 logDate 기반이지만, 연속 스트릭은 실제 작성일(created_at) 기준
        activityService.recordActivityAndRefreshStreak(userId, LocalDate.now());
        
        // [변경] 로그 저장 트랜잭션 완료 후 유사 구절 매칭 이벤트 발행
        // 리스너가 logId로 원본 로그를 다시 조회하므로 중복 데이터는 이벤트에 포함하지 않는다.
        // [검증 결과] 생성된 logId를 단일 이벤트 값으로 전달하며 리스너 시그니처와 컴파일이 일치한다.
        eventPublisher.publishEvent(new PauseLogCreatedEvent(log.getLogId()));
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

    /*
     * [오류 교정 7번 - 책 상세 나의 기록 페이지 응답 구성]
     * 역할: 인증 사용자 ID와 ISBN을 함께 사용해 현재 책에 대한 내 로그만 조회하고,
     * totalCount를 기준으로 정확한 전체 페이지 수를 계산한다.
     */
    /*
     * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 기준 정규화]
     * 역할: 프런트에서 넘어온 sort 값을 허용 목록으로 제한하고, 잘못된 값은 최신순(date_desc)으로 보정한다.
     */
    public PauseLogDto.PageResponse getMyLogsOfBook(String userId, String isbn, int page, int size, String sort) {
        int offset = (page - 1) * size;
        String normalizedSort = normalizeMyLogsSort(sort);

        List<PauseLogDto.Response> items =
                pauseLogDao.selectMyLogsByIsbn(userId, isbn, offset, size, normalizedSort);

        int totalCount = pauseLogDao.countLogsByUserAndIsbn(userId, isbn);
        int totalPages = totalCount == 0 ? 0 : (totalCount + size - 1) / size;

        return PauseLogDto.PageResponse.builder()
                .items(items)
                .page(page)
                .size(size)
                .totalCount(totalCount)
                .totalPages(totalPages)
                .build();
    }

    /*
     * [내서재 고도화 4단계 - 완성 코드: 정렬 허용값 제한]
     * 역할: MyBatis 정렬 분기에 전달할 값을 page_asc, page_desc, date_desc, date_asc, likes, comments 중 하나로 제한한다.
     * 기존 page 값은 페이지 오름차순 호환값으로 처리한다.
     */
    private String normalizeMyLogsSort(String sort) {
        if (sort == null) {
            return "date_desc";
        }

        return switch (sort) {
            case "page" -> "page_asc";
            case "page_asc", "page_desc", "date_desc", "date_asc", "likes", "comments" -> sort;
            default -> "date_desc";
        };
    }

    /**
     * 5. 퍼즈 로그 수정 (작성자 본인 확인 필수)
     */
    @Transactional
    public void updateLog(Integer logId, String userId, PauseLogDto.UpdateRequest request) {
        /*
         * [오류 교정 6번 - import 추가 예정]
         * 역할: 수정 전후 값을 null-safe하게 비교하고 수정 이벤트를 발행한다.
         */
        PauseLog log = pauseLogDao.selectLogById(logId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 기록입니다."));

        // 권한 검증: 남의 글을 URL 해킹 등으로 수정하려는 시도 차단
        if (!log.isOwner(userId)) {
            throw new IllegalArgumentException("본인의 기록만 수정할 수 있습니다.");
        }

        /*
         * 인용구, 코멘트, 페이지, 날짜 중 하나라도 전달된 경우만 수정 요청으로 인정한다.
         */
        if (request.getQuotedText() == null
                && request.getComment() == null
                && request.getPageNum() == null
                && request.getLogDate() == null) {
            throw new IllegalArgumentException("수정할 값이 없습니다.");
        }
        if (request.getQuotedText() != null && request.getQuotedText().isBlank()) {
            throw new IllegalArgumentException("인용구는 빈 값으로 수정할 수 없습니다.");
        }
        if (request.getComment() != null && request.getComment().isBlank()) {
            throw new IllegalArgumentException("코멘트는 빈 값으로 수정할 수 없습니다.");
        }
        
        // 기존 코드
//        log.updateContent(request.getQuotedText(), request.getComment());
//        
//        pauseLogDao.updateLog(log);

        /*
         * [오류 교정 6번 - 위 updateContent/updateLog 구간 확장 예정 위치]
         * 역할:
         * 1) 인용구와 페이지의 실제 변경 여부를 엔티티 변경 전에 계산한다.
         * 2) 모든 수정 필드를 한 번에 병합하고 DB에 먼저 저장한다.
         * 3) 매칭 영향 필드가 바뀐 경우에만 이벤트를 한 번 발행한다.
         * 코멘트·날짜만 바뀐 요청에는 불필요한 포함 유사도 계산을 실행하지 않는다.
         */
        boolean quotedTextChanged = request.getQuotedText() != null
                && !Objects.equals(log.getQuotedText(), request.getQuotedText());
        boolean pageNumChanged = request.getPageNum() != null
                && !Objects.equals(log.getPageNum(), request.getPageNum());
        
        log.updateDetails(
                request.getQuotedText(), request.getComment(),
                request.getPageNum(), request.getLogDate());
        pauseLogDao.updateLog(log);
        
        if (quotedTextChanged || pageNumChanged) {
            eventPublisher.publishEvent(new PauseLogUpdatedEvent(logId));
        }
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
