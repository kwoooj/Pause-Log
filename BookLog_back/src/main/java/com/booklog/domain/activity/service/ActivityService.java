package com.booklog.domain.activity.service;

import java.time.LocalDate;
import java.util.List;

import com.booklog.domain.activity.dto.ActivityDto;

public interface ActivityService {
	
	ActivityDto.StreakResponse getMyStreak(String userId);
	
	List<ActivityDto.HeatmapResponse> getMonthlyHeatmap(String userId, int year, int month);
	
	void recordActivityAndRefreshStreak(String userId, LocalDate logDate);
	
}
