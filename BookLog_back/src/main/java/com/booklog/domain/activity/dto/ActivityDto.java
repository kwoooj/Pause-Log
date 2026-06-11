package com.booklog.domain.activity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

public class ActivityDto {

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "독서 스트릭 응답")
    public static class StreakResponse {
        private Integer currentStreak;
        private Integer maxStreak;
        private LocalDate lastLogDate;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "월별 히트맵 응답")
    public static class HeatmapResponse {
        private LocalDate date;
        private Integer logCount;
    }
}
