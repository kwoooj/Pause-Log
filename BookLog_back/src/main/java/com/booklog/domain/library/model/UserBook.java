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
    
    private LocalDate readStartDate;  // 독서 시작일
    private LocalDate readCompleteDate; // 독서 완독일
    private LocalDateTime createdAt;  // 서재 등록 일시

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

        // 2. totalPages가 유효하고 끝 페이지에 도달한 경우에만 자동 완독
        boolean reachedEnd = effectiveTotalPages > 0 && page >= effectiveTotalPages;

        if (reachedEnd || newStatus == ReadingStatus.COMPLETED) {
            this.status = ReadingStatus.COMPLETED;
            if (effectiveTotalPages > 0) this.currentPage = effectiveTotalPages;
            if (this.readCompleteDate == null) {
                this.readCompleteDate = LocalDate.now();
            }
        } else {
            // 일반 상태 전환 (완독 → 다른 상태 롤백 포함)
            this.status = newStatus;
            if (this.readCompleteDate != null) {
                this.readCompleteDate = null;
            }
        }

        // 3. 처음 읽기 시작했을 때 시작일 기록
        if ((this.status == ReadingStatus.READING || this.status == ReadingStatus.COMPLETED)
                && this.readStartDate == null) {
            this.readStartDate = LocalDate.now();
        }
    }
}
