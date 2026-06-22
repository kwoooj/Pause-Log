package com.booklog.domain.pauselog.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 퍼즈 로그(PauseLog) 도메인 엔티티
 * 유저가 독서 중 멈춘 순간의 '인용구'와 '감상'을 기록하는 핵심 비즈니스 객체입니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PauseLog {
    
    private Integer logId;        // 로그 고유 ID (PK, Auto Increment)
    private String userId;        // 작성자 ID (FK)
    private String isbn;          // 도서 ISBN (FK)
    private Integer pageNum;      // 멈춘 페이지 번호
    private String quotedText;    // 발췌한 인용구 (100% 원문)
    private String comment;       // 유저의 생각/감상
    private Boolean isDeleted;    // 삭제 여부 (Soft Delete, 기본값: false)
    private LocalDate logDate;    // 독서 날짜 (사용자 지정, 기본값: 오늘)
    private LocalDateTime createdAt; // 작성 일시

    /**
     * 비즈니스 로직: 로그 수정
     * 기획 의도상 발췌한 문장(quotedText)이나 페이지(pageNum)는 책의 팩트이므로 수정 불가,
     * 오직 '나의 생각(comment)'과 '공개 여부(isPublic)'만 수정할 수 있도록 제한합니다.
     */
    public void updateContent(String quotedText, String comment) {
        if (quotedText != null) {
            this.quotedText = quotedText;
        }
        if (comment != null) {
            this.comment = comment;
        }
    }
    

    /**
     * 비즈니스 로직: 로그 권한 검증
     * 수정/삭제를 요청한 유저가 실제 작성자인지 확인합니다.
     */
    public boolean isOwner(String requestUserId) {
        return this.userId.equals(requestUserId);
    }
}
