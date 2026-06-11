package com.booklog.domain.activity.dao;

import com.booklog.domain.activity.dto.ActivityDto;
import com.booklog.domain.activity.model.UserStreak;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Optional;

@Mapper
public interface ActivityDao {

    // 스트릭 단건 조회
    Optional<UserStreak> selectStreakByUserId(String userId);

    // 스트릭 삽입 또는 업데이트 (MySQL의 ON DUPLICATE KEY UPDATE 활용)
    void upsertStreak(UserStreak streak);

    // 특정 연/월의 히트맵 데이터 집계 (pause_logs 테이블 쿼리)
    List<ActivityDto.HeatmapResponse> selectMonthlyHeatmap(
            @Param("userId") String userId, 
            @Param("year") int year, 
            @Param("month") int month);
}