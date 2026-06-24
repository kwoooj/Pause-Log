package com.booklog.domain.readingsession.service;

import java.util.List;

import com.booklog.domain.readingsession.dto.ReadingSessionDto;

public interface ReadingSessionService {

    /**
     * 읽기 세션 저장
     * - reading_sessions 테이블에 기록
     * - user_books.current_page 업데이트
     * - 스트릭 및 히트맵 갱신 트리거
     */
    void saveSession(String userId, ReadingSessionDto.CreateRequest request);

    /**
     * 내 읽기 세션 목록 조회 (최신순)
     */
    List<ReadingSessionDto.Response> getMyReadingSessions(String userId, int size);
}
