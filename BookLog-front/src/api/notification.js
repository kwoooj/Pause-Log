import api from './index';

/** 내 알림 목록 + 안 읽은 수 조회 */
export const fetchNotifications = () => api.get('/notifications');

/** 전체 읽음 처리 */
export const markAllNotificationsRead = () => api.patch('/notifications/read-all');

/** 단건 읽음 처리 */
export const markNotificationRead = (notificationId) =>
  api.patch(`/notifications/${notificationId}/read`);

/** 알림 단건 삭제 */
export const deleteNotification = (notificationId) =>
  api.delete(`/notifications/${notificationId}`);
