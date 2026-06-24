package com.booklog.domain.notification.dto;

import com.booklog.domain.notification.model.Notification.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

public class NotificationDto {

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Integer notificationId;
        private String actorNickname;
        private String actorProfileImage;
        private NotificationType type;
        private Integer logId;
        private String bookTitle;      // 알림이 발생한 로그의 책 제목
        private String logQuotedText;  // 어떤 로그에 달린 알림인지 미리보기
        private Integer commentId;
        private String commentContent; // 댓글 알림의 경우 내용 미리보기
        private Boolean isRead;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UnreadCountResponse {
        private int unreadCount;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListResponse {
        private List<Response> notifications;
        private int unreadCount;
    }
}
