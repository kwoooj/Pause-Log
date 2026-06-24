package com.booklog.domain.readingsession.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booklog.domain.activity.service.ActivityService;
import com.booklog.domain.library.dao.UserBookDao;
import com.booklog.domain.readingsession.dao.ReadingSessionDao;
import com.booklog.domain.readingsession.dto.ReadingSessionDto;
import com.booklog.domain.readingsession.model.ReadingSession;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReadingSessionServiceImpl implements ReadingSessionService {

    private final ReadingSessionDao readingSessionDao;
    private final UserBookDao userBookDao;
    private final ActivityService activityService;

    /**
     * 읽기 세션 저장
     * 1. reading_sessions 테이블에 기록
     * 2. user_books.current_page를 endPage로 업데이트
     * 3. 스트릭 & 히트맵용 activity 갱신
     */
    @Override
    @Transactional
    public void saveSession(String userId, ReadingSessionDto.CreateRequest req) {

        LocalDate sessionDate = req.getSessionDate() != null
                ? req.getSessionDate()
                : LocalDate.now();

        int startPage   = req.getStartPage()   != null ? req.getStartPage()   : 0;
        int endPage     = req.getEndPage()      != null ? req.getEndPage()     : 0;
        int pagesRead   = Math.max(0, endPage - startPage);
        int durationSec = req.getDurationSec()  != null ? req.getDurationSec() : 0;
        String mode     = req.getMode()         != null ? req.getMode()        : "timer";

        // 1. 읽기 세션 저장
        ReadingSession session = ReadingSession.builder()
                .userId(userId)
                .isbn(req.getIsbn())
                .userBookId(req.getUserBookId())
                .startPage(startPage)
                .endPage(endPage)
                .pagesRead(pagesRead)
                .durationSec(durationSec)
                .mode(mode)
                .sessionDate(sessionDate)
                .build();

        readingSessionDao.insert(session);

        // 2. user_books.current_page만 업데이트 (status 변경 없음 → 상태 히스토리 미포함)
        userBookDao.updateCurrentPage(req.getUserBookId(), endPage);

        // 3. 스트릭 갱신 (읽기 세션도 활동 기록으로 인정)
        activityService.recordActivityAndRefreshStreak(userId, sessionDate);
    }

    @Override
    public List<ReadingSessionDto.Response> getMyReadingSessions(String userId, int size) {
        return readingSessionDao.selectByUserId(userId, size);
    }
}
