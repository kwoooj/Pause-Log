package com.booklog.domain.community.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

public class CommunityDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "댓글 작성 요청")
    public static class CommentRequest {
        @NotBlank(message = "댓글 내용은 필수입니다.")
        private String content;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "댓글 응답")
    public static class CommentResponse {
        private Integer commentId;
        private String userId;
        private String nickname;
        private String content;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "좋아요 상태 응답")
    public static class LikeResponse {
        private boolean isLiked;
        private int totalCount;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "AI 유사 기록 매칭 응답")
    public static class MatchResponse {
        private Integer matchId;
        private Integer matchedLogId;
        private String matchedUserId;
        private String matchedNickname;
        private String matchedQuotedText;
        private String matchedComment;
        private Double similarityScore;
        private String matchedReason;
    }
}
