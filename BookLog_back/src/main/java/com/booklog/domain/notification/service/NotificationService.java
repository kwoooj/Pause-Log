package com.booklog.domain.notification.service;

import com.booklog.domain.notification.dto.NotificationDto;

public interface NotificationService {

    /** 좋아요 알림 생성 (로그 작성자 != 행위자인 경우만) */
    void createLikeNotification(Integer logId, String logOwnerId, String actorId);

    /** 댓글 알림 생성 (로그 작성자 != 행위자인 경우만) */
    void createCommentNotification(Integer logId, String logOwnerId, String actorId, Integer commentId);

    /** 내 알림 목록 + 안 읽은 수 조회 */
    NotificationDto.ListResponse getMyNotifications(String userId);

    /** 전체 읽음 처리 */
    void markAllAsRead(String userId);

    /** 단건 읽음 처리 */
    void markAsRead(Integer notificationId, String userId);

    /** 단건 삭제 */
    void deleteNotification(Integer notificationId, String userId);
}
