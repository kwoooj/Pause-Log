package com.booklog.domain.book.model;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 도서(Book) 도메인 엔티티
 * DB의 'books' 테이블과 매핑되며, 외부 API에서 가져온 도서 메타데이터를 캐싱/저장하는 역할을 합니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {
    
    private String isbn;          // 국제 표준 도서 번호 (PK - 10자리 또는 13자리)
    private String title;         // 도서 제목
    private String author;        // 저자
    private String publisher;     // 출판사
    private String coverUrl;      // 도서 표지 이미지 URL
    private String description;   // 도서 소개 및 줄거리
    private int totalPages;       // 총 페이지 수 (독서 진행률 계산의 핵심 기준점)
    private boolean isDeleted;    // [추가] 판권 만료 등 Soft Delete용 플래그
    private String shortSummary;  // AI 생성 요약 소개글
    private String keyword;       // AI 생성 핵심 키워드 (쉼표 구분, 최대 3개)
    private Double averageRating; // user_books.rating을 5점 만점으로 실시간 집계한 평균 별점
    private Integer ratingCount;  // 평균 별점 계산에 참여한 사용자 수

    /**
     * 비즈니스 로직: 도서 정보 업데이트가 필요한 경우를 대비한 메서드
     * (출판사에서 표지나 소개글을 바꿀 경우 갱신할 수 있도록 열어둡니다)
     */
    public void updateInfo(String coverUrl, String description) {
        if (coverUrl != null && !coverUrl.isBlank()) this.coverUrl = coverUrl;
        if (description != null && !description.isBlank()) this.description = description;
    }
    
    /**
     * 서비스 레이어 요청에 따라 엔티티 내부의 데이터를 안전하게 변경합니다.
     */
    public void updateTitleAndAuthor(String title, String author) {
        if (title != null && !title.isBlank()) {
            this.title = title;
        }
        if (author != null && !author.isBlank()) {
            this.author = author;
        }
    }
    // [추가] 판권 만료 처리 (Soft Delete)
    public void expireCopyright() {
        this.isDeleted = true;
    }

    // AI 생성 요약 소개글 + 키워드 업데이트 (기존 도서 on-demand 보완용)
    public void updateSummary(String shortSummary, String keyword) {
        this.shortSummary = shortSummary;
        this.keyword = keyword;
    }
}
