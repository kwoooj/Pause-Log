package com.booklog.domain.community.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

public class CommunityModels {

    /**
     * 퍼즈 로그 댓글(Comment) 엔티티
     */
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Comment {
        private Integer commentId;
        private Integer logId;
        private String userId;
        private String content;
        private Boolean isDeleted;
        private LocalDateTime createdAt;

        // 권한 검증 비즈니스 로직
        public boolean isOwner(String requestUserId) {
            return this.userId.equals(requestUserId);
        }
    }

    /**
     * 퍼즈 로그 좋아요(Like) 엔티티
     */
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Like {
        private Integer logId;
        private String userId;
        private LocalDateTime createdAt;
    }
}