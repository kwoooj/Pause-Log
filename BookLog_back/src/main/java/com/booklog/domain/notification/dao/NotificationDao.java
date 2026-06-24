package com.booklog.domain.notification.dao;

import com.booklog.domain.notification.dto.NotificationDto;
import com.booklog.domain.notification.model.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotificationDao {

    // 알림 저장
    void insertNotification(Notification notification);

    // 내 알림 목록 조회 (최신순, 최대 50개)
    List<NotificationDto.Response> selectNotificationsByRecipient(@Param("recipientId") String recipientId);

    // 안 읽은 알림 수 조회
    int countUnreadByRecipient(@Param("recipientId") String recipientId);

    // 전체 읽음 처리
    void markAllAsRead(@Param("recipientId") String recipientId);

    // 단건 읽음 처리
    void markAsRead(@Param("notificationId") Integer notificationId, @Param("recipientId") String recipientId);

    // 단건 삭제
    void deleteNotification(@Param("notificationId") Integer notificationId, @Param("recipientId") String recipientId);

    // 중복 좋아요 알림 방지: 동일 actor가 동일 로그에 LIKE 알림이 이미 있는지 확인
    int checkLikeNotificationExists(@Param("logId") Integer logId, @Param("actorId") String actorId);
}
