package com.booklog.domain.notification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    private Integer notificationId;
    private String recipientId;   // 알림 수신자 (로그 작성자)
    private String actorId;       // 행위자 (좋아요/댓글 남긴 사람)
    private NotificationType type;
    private Integer logId;
    private Integer commentId;    // 댓글 알림의 경우
    private Boolean isRead;
    private LocalDateTime createdAt;

    public enum NotificationType {
        LIKE, COMMENT
    }
}
