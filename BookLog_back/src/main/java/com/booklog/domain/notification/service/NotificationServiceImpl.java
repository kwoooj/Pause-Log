package com.booklog.domain.notification.service;

import com.booklog.domain.notification.dao.NotificationDao;
import com.booklog.domain.notification.dto.NotificationDto;
import com.booklog.domain.notification.model.Notification;
import com.booklog.domain.notification.model.Notification.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final NotificationDao notificationDao;

    @Override
    @Transactional
    public void createLikeNotification(Integer logId, String logOwnerId, String actorId) {
        // 본인 로그에 본인이 좋아요 → 알림 미생성
        if (logOwnerId.equals(actorId)) return;

        // 동일 actor의 동일 로그 좋아요 알림 중복 방지 (토글 후 재좋아요 시 중복 방지)
        if (notificationDao.checkLikeNotificationExists(logId, actorId) > 0) return;

        Notification notification = Notification.builder()
                .recipientId(logOwnerId)
                .actorId(actorId)
                .type(NotificationType.LIKE)
                .logId(logId)
                .build();
        notificationDao.insertNotification(notification);
    }

    @Override
    @Transactional
    public void createCommentNotification(Integer logId, String logOwnerId, String actorId, Integer commentId) {
        // 본인 로그에 본인이 댓글 → 알림 미생성
        if (logOwnerId.equals(actorId)) return;

        Notification notification = Notification.builder()
                .recipientId(logOwnerId)
                .actorId(actorId)
                .type(NotificationType.COMMENT)
                .logId(logId)
                .commentId(commentId)
                .build();
        notificationDao.insertNotification(notification);
    }

    @Override
    public NotificationDto.ListResponse getMyNotifications(String userId) {
        List<NotificationDto.Response> notifications = notificationDao.selectNotificationsByRecipient(userId);
        int unreadCount = notificationDao.countUnreadByRecipient(userId);
        return new NotificationDto.ListResponse(notifications, unreadCount);
    }

    @Override
    @Transactional
    public void markAllAsRead(String userId) {
        notificationDao.markAllAsRead(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Integer notificationId, String userId) {
        notificationDao.markAsRead(notificationId, userId);
    }

    @Override
    @Transactional
    public void deleteNotification(Integer notificationId, String userId) {
        notificationDao.deleteNotification(notificationId, userId);
    }
}
