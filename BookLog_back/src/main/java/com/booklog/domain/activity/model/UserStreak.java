package com.booklog.domain.activity.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 유저 독서 스트릭(UserStreak) 엔티티
 * 유저의 연속 독서 기록 일수를 관리합니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStreak {
    
    private String userId;           // 사용자 ID (PK)
    private Integer currentStreak;   // 현재 연속 기록 일수
    private Integer maxStreak;       // 역대 최고 연속 기록 일수
    private LocalDate lastLogDate;   // 마지막으로 로그를 남긴 날짜

    /**
     * 비즈니스 로직: 새로운 퍼즈 로그 작성 시 스트릭 갱신 규칙
     * @param todayLogDate 새로 작성된 로그의 날짜 (보통 LocalDate.now())
     */
    public void updateStreak(LocalDate todayLogDate) {
        if (this.lastLogDate == null) {
            // 첫 기록인 경우
            this.currentStreak = 1;
            this.maxStreak = 1;
            this.lastLogDate = todayLogDate;
            return;
        }

        long daysBetween = ChronoUnit.DAYS.between(this.lastLogDate, todayLogDate);

        if (daysBetween == 0) {
            // 오늘 이미 기록을 남겼다면 스트릭 변화 없음
            return;
        } else if (daysBetween == 1) {
            // 정확히 하루 만에 기록했다면 연속(Streak) 성공!
            this.currentStreak += 1;
        } else if (daysBetween > 1) {
            // 하루 이상 빼먹었다면 스트릭 초기화 후 1일차부터 다시 시작
            this.currentStreak = 1;
        }

        // 역대 최고 기록 갱신 체크
        if (this.currentStreak > this.maxStreak) {
            this.maxStreak = this.currentStreak;
        }

        // 마지막 기록일 업데이트
        this.lastLogDate = todayLogDate;
    }

    /**
     * 비즈니스 로직: 현재 시점의 '유효한' 스트릭 반환
     */
    public Integer getEffectiveCurrentStreak(LocalDate today) {
        // [핵심] 신규 유저이거나 기록이 아예 없는 경우 방어
        if (this.lastLogDate == null) {
            return 0; 
        }

        long daysBetween = ChronoUnit.DAYS.between(this.lastLogDate, today);

        // 마지막 기록일로부터 하루 넘게 지났다면 현재 스트릭은 깨진 것(0)으로 응답
        if (daysBetween > 1) {
            return 0;
        }
        
        return this.currentStreak;
    }
}