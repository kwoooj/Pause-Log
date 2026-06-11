package com.booklog.domain.activity.service;

import com.booklog.domain.activity.dao.ActivityDao;
import com.booklog.domain.activity.dto.ActivityDto;
import com.booklog.domain.activity.model.UserStreak;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityServiceImpl implements ActivityService {

    private final ActivityDao activityDao;

    /**
     * 1. 내 독서 스트릭 조회
     */
    public ActivityDto.StreakResponse getMyStreak(String userId) {
        UserStreak streak = activityDao.selectStreakByUserId(userId)
                // 스트릭 테이블에 정보가 없는 신규 유저를 위한 빈 객체 반환
                .orElse(UserStreak.builder().userId(userId).currentStreak(0).maxStreak(0).build());

        // 현재 날짜를 기준으로 유효한(안 깨진) 스트릭을 계산하여 응답
        LocalDate today = LocalDate.now();
        
        return ActivityDto.StreakResponse.builder()
                .currentStreak(streak.getEffectiveCurrentStreak(today))
                .maxStreak(streak.getMaxStreak())
                .lastLogDate(streak.getLastLogDate())
                .build();
    }

    /**
     * 2. 월별 히트맵 조회 (잔디밭)
     */
    public List<ActivityDto.HeatmapResponse> getMonthlyHeatmap(String userId, int year, int month) {
        return activityDao.selectMonthlyHeatmap(userId, year, month);
    }

    /**
     * 3. [내부 비즈니스 로직] 퍼즈 로그 작성 시 스트릭 자동 갱신
     * 💡 주의: 이 메서드는 API 컨트롤러가 아니라, PauseLogService의 로그 작성(createLog) 
     * 성공 직후에 내부적으로 호출되어야 합니다.
     */
    @Transactional
    public void recordActivityAndRefreshStreak(String userId) {
        LocalDate today = LocalDate.now();

        // 기존 스트릭 정보를 가져오거나 새로 생성
        UserStreak streak = activityDao.selectStreakByUserId(userId)
                .orElse(UserStreak.builder()
                        .userId(userId)
                        .currentStreak(0)
                        .maxStreak(0)
                        .build());

        // 엔티티 내부의 갱신 규칙 적용
        streak.updateStreak(today);

        // DB에 결과 반영 (Upsert)
        activityDao.upsertStreak(streak);
    }
}