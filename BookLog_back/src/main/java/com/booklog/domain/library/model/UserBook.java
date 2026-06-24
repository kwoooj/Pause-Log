package com.booklog.domain.library.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 내 서재(UserBook) 도메인 엔티티
 * 유저 개인의 특정 도서에 대한 소유 상태 및 독서 진행률(진척도)을 관리합니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBook {
    
    private Integer userBookId;       // 내 서재 고유 번호 (PK)
    private String userId;            // 사용자 ID (FK)
    private String isbn;              // 도서 ISBN (FK)
    private ReadingStatus status;     // 독서 상태 (WISH, READING, COMPLETED)
    private Integer currentPage;      // 현재까지 읽은 페이지 번호 (기본값: 0)
   
    // 추가 사항
    private Integer customTotalPages;
    /*
     * [내서재 고도화 6단계 - 완성 코드: 사용자별 별점 필드]
     * 역할: 0.5점~5.0점을 1~10 정수 스케일로 저장해 사용자 개인 평가를 관리한다.
     */
    private Integer rating;
    /*
     * [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 필드]
     * 역할: 공용 books.title과 분리해 사용자 개인의 도서 표시 제목을 저장한다.
     */
    private String customTitle;
    
    private LocalDate readStartDate;    // 독서 시작일
    private LocalDate readCompleteDate; // 독서 완독일
    private LocalDateTime createdAt;    // 서재 등록 일시
    private LocalDateTime updatedAt;    // 마지막 상태 변경 일시

    /**
     * 추가 사항 - 인자 추가 및 page 검증
     * 비즈니스 로직: 독서 상태 및 페이지 업데이트 규칙
     * @param page 현재 읽은 페이지
     * @param newStatus 변경할 독서 상태
     * @param customTotalPages 사용자 보정 전체 페이지 수
     * @param effectiveTotalPages 진행률 계산 및 페이지 검증에 사용할 전체 페이지 수
     */
    public void updateProgress(Integer page, ReadingStatus newStatus, Integer customTotalPages, Integer effectiveTotalPages) {
        
		if (page == null) {
			page = this.currentPage != null ? this.currentPage : 0;
		}
		if (customTotalPages != null) {
			this.customTotalPages = customTotalPages;
		}
    	
    	// 1. 방어 코드: totalPages가 유효할 때만 초과 여부 검증
        if (effectiveTotalPages > 0 && page > effectiveTotalPages) {
            throw new IllegalArgumentException("입력한 페이지가 도서의 총 페이지 수(" + effectiveTotalPages + "p)를 초과할 수 없습니다.");
        }
        if (page < 0) {
            throw new IllegalArgumentException("페이지는 0보다 작을 수 없습니다.");
        }

        this.currentPage = page;

        /*
         * [내서재 고도화 5단계 - 완성 코드: 명시적 상태 변경 우선]
         * 역할: 사용자가 READING 또는 WISH를 명시적으로 선택하면 현재 페이지가 끝 페이지여도 자동 완독보다 해당 상태를 우선 적용한다.
         */
        boolean explicitStatusChange = newStatus != null;
        boolean explicitNonCompletedStatus = explicitStatusChange && newStatus != ReadingStatus.COMPLETED;
        ReadingStatus targetStatus = explicitStatusChange ? newStatus : this.status;

        // 2. totalPages가 유효하고 끝 페이지에 도달한 경우에만 자동 완독
        boolean reachedEnd = effectiveTotalPages > 0 && page >= effectiveTotalPages;

        if (newStatus == ReadingStatus.COMPLETED || (!explicitNonCompletedStatus && reachedEnd)) {
            this.status = ReadingStatus.COMPLETED;
            if (effectiveTotalPages > 0) this.currentPage = effectiveTotalPages;
            if (this.readCompleteDate == null) {
                this.readCompleteDate = LocalDate.now();
            }
        } else {
            // 일반 상태 전환 (완독 → 다른 상태 롤백 포함)
            this.status = targetStatus;
            if (this.status != ReadingStatus.COMPLETED && this.readCompleteDate != null) {
                this.readCompleteDate = null;
            }
        }

        // 3. 처음 읽기 시작했을 때 시작일 기록
        if ((this.status == ReadingStatus.READING || this.status == ReadingStatus.COMPLETED)
                && this.readStartDate == null) {
            this.readStartDate = LocalDate.now();
        }
    }

    /*
     * [내서재 고도화 6단계 - 완성 코드: 별점 병합]
     * 역할: 별점만 수정하는 요청도 허용하고, 1~10 범위 밖의 값은 저장하지 않는다.
     */
    public void updateRating(Integer rating) {
        if (rating == null) {
            return;
        }
        if (rating < 1 || rating > 10) {
            throw new IllegalArgumentException("별점은 0.5점부터 5.0점까지 선택할 수 있습니다.");
        }
        this.rating = rating;
    }

    /*
     * [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 병합]
     * 역할: blank 제목 저장을 막고, 공용 도서 제목 대신 내 계정에서만 쓰는 표시 제목을 갱신한다.
     */
    public void updateCustomTitle(String customTitle) {
        if (customTitle == null) {
            return;
        }

        String trimmedTitle = customTitle.trim();
        if (trimmedTitle.isBlank()) {
            throw new IllegalArgumentException("표시 제목은 빈 값으로 수정할 수 없습니다.");
        }

        this.customTitle = trimmedTitle;
    }
}
