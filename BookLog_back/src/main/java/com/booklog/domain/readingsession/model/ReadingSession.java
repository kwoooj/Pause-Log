package com.booklog.domain.readingsession.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 읽기 세션(ReadingSession) 도메인 엔티티
 * 사용자가 독서 타이머를 사용해 책을 읽은 한 세션의 기록을 저장합니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReadingSession {

    private Integer sessionId;   // 세션 고유 ID (PK, Auto Increment)
    private String userId;       // 사용자 ID (FK)
    private String isbn;         // 도서 ISBN (FK)
    private Integer userBookId;  // 내 서재 ID (FK)
    private Integer startPage;   // 읽기 시작 페이지
    private Integer endPage;     // 읽기 종료 페이지
    private Integer pagesRead;   // 읽은 페이지 수 (endPage - startPage)
    private Integer durationSec; // 집중 시간(초)
    private String mode;         // 모드 (timer / stopwatch / pageonly)
    private LocalDate sessionDate;   // 읽기 날짜
    private LocalDateTime createdAt; // 저장 일시
}
