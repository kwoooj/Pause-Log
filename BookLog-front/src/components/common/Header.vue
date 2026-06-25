<template>
  <header class="header">
    <div class="header-inner">
      <router-link to="/" class="header-logo">
        <span class="logo-serif">Pause</span><span class="logo-sans">Log</span>
      </router-link>

      <div class="search-wrap">
        <input
          v-model="query"
          class="search-input"
          type="text"
          placeholder="Search books, authors, or put..."
          @keyup.enter="navigate"
        />
      </div>

      <nav class="header-nav">
        <template v-if="authStore.isLoggedIn">
          <router-link to="/library" class="nav-link">Library</router-link>
          <router-link to="/my" class="nav-link">My Page</router-link>

          <!-- 알림 벨 아이콘 -->
          <div class="alarm-wrap" ref="alarmWrap">
            <button class="alarm-btn" @click="toggleAlarm" aria-label="알림">
              <svg class="alarm-icon" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M15 17H20L18.5951 15.5951C18.2141 15.2141 18 14.6973 18 14.1585V11C18 8.38757 16.3304 6.16509 14 5.34142V5C14 3.89543 13.1046 3 12 3C10.8954 3 10 3.89543 10 5V5.34142C7.66962 6.16509 6 8.38757 6 11V14.1585C6 14.6973 5.78595 15.2141 5.40493 15.5951L4 17H9M15 17H9M15 17V18C15 19.6569 13.6569 21 12 21C10.3431 21 9 19.6569 9 18V17"
                  stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
              <span v-if="unreadCount > 0" class="alarm-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
            </button>

            <!-- 알림 드롭다운 -->
            <div v-if="alarmOpen" class="alarm-dropdown">
              <div class="alarm-header">
                <span class="alarm-title">알림</span>
                <button v-if="unreadCount > 0" class="read-all-btn" @click="handleMarkAllRead">
                  모두 읽음
                </button>
              </div>

              <div v-if="loading" class="alarm-empty">불러오는 중...</div>

              <div v-else-if="notifications.length === 0" class="alarm-empty">
                새로운 알림이 없습니다
              </div>

              <ul v-else class="alarm-list">
                <li
                  v-for="n in notifications"
                  :key="n.notificationId"
                  class="alarm-item"
                  :class="{ unread: !n.isRead }"
                  @click="handleNotificationClick(n)"
                >
                  <div class="alarm-item-icon" :class="n.type === 'LIKE' ? 'icon-like' : 'icon-comment'">
                    <!-- 좋아요 아이콘 -->
                    <svg v-if="n.type === 'LIKE'" viewBox="0 0 24 24" fill="currentColor" xmlns="http://www.w3.org/2000/svg">
                      <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                    </svg>
                    <!-- 댓글 아이콘 -->
                    <svg v-else viewBox="0 0 24 24" fill="currentColor" xmlns="http://www.w3.org/2000/svg">
                      <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                    </svg>
                  </div>
                  <div class="alarm-item-body">
                    <p class="alarm-item-text">
                      <strong>{{ n.actorNickname }}</strong>
                      <span v-if="n.type === 'LIKE'">님이 내 로그를 좋아합니다.</span>
                      <span v-else>님이 내 로그에 댓글을 남겼습니다.</span>
                    </p>
                    <p v-if="n.bookTitle" class="alarm-item-book">『{{ n.bookTitle }}』</p>
                    <p v-if="n.logQuotedText" class="alarm-item-preview">"{{ n.logQuotedText }}"</p>
                    <p v-if="n.type === 'COMMENT' && n.commentContent" class="alarm-item-comment">{{ n.commentContent }}</p>
                    <time class="alarm-item-time">{{ formatTime(n.createdAt) }}</time>
                  </div>
                  <div class="alarm-item-actions">
                    <button
                      v-if="!n.isRead"
                      class="alarm-action-btn"
                      @click.stop="handleMarkRead(n)"
                      aria-label="읽음 처리"
                      title="읽음 처리"
                    >
                      <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M20 6L9 17l-5-5" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                      </svg>
                    </button>
                    <button
                      v-else
                      class="alarm-action-btn delete"
                      @click.stop="handleDeleteNotification(n)"
                      aria-label="알림 삭제"
                      title="삭제"
                    >
                      <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M18 6L6 18M6 6l12 12" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
                      </svg>
                    </button>
                  </div>
                </li>
              </ul>
            </div>
          </div>

          <button class="btn primary" @click="handleLogout">로그아웃</button>
        </template>
        <template v-else>
          <router-link to="/login" class="btn primary">로그인</router-link>
        </template>
      </nav>
    </div>
  </header>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import {
  fetchNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  deleteNotification,
} from '../../api/notification';

const router = useRouter();
const authStore = useAuthStore();

const query = ref('');
const alarmOpen = ref(false);
const alarmWrap = ref(null);
const notifications = ref([]);
const unreadCount = ref(0);
const loading = ref(false);

// 폴링 인터벌 (30초마다 안 읽은 수 갱신)
let pollTimer = null;

const navigate = async () => {
  const q = query.value.trim();
  if (!q) return;
  if (!authStore.isLoggedIn) {
    query.value = '';
    router.push('/login');
    return;
  }
  await router.push({ path: '/book', query: { q, queryType: 'Keyword', page: '1' } });
  query.value = '';
};

const handleLogout = async () => {
  await authStore.logout();
  router.push('/');
};

// 알림 드롭다운 토글
const toggleAlarm = async () => {
  alarmOpen.value = !alarmOpen.value;
  if (alarmOpen.value) {
    await loadNotifications();
  }
};

// 알림 목록 로드
const loadNotifications = async () => {
  loading.value = true;
  try {
    const { data } = await fetchNotifications();
    notifications.value = [...data.notifications].sort((a, b) => {
      if (a.isRead !== b.isRead) return a.isRead ? 1 : -1;
      return new Date(b.createdAt) - new Date(a.createdAt);
    });
    unreadCount.value = data.unreadCount;
  } catch (e) {
    // 에러 시 조용히 처리
  } finally {
    loading.value = false;
  }
};

// 안 읽은 수만 갱신 (폴링용)
const loadUnreadCount = async () => {
  if (!authStore.isLoggedIn) return;
  try {
    const { data } = await fetchNotifications();
    unreadCount.value = data.unreadCount;
  } catch (e) {
    // 조용히 처리
  }
};

// 전체 읽음 처리
const handleMarkAllRead = async () => {
  await markAllNotificationsRead();
  notifications.value = notifications.value.map((n) => ({ ...n, isRead: true }));
  unreadCount.value = 0;
};

// 알림 클릭: 읽음 처리 + 해당 로그로 이동
const handleNotificationClick = (n) => {
  // 읽음 처리는 백그라운드로 — 실패해도 이동에 영향 없음
  if (!n.isRead) {
    markNotificationRead(n.notificationId)
      .then(() => {
        n.isRead = true;
        unreadCount.value = Math.max(0, unreadCount.value - 1);
      })
      .catch(() => {});
  }
  alarmOpen.value = false;
  router.push(`/pauselog/${n.logId}`);
};

// 체크 버튼: 읽음 처리만 (이동 없음)
const handleMarkRead = (n) => {
  markNotificationRead(n.notificationId)
    .then(() => {
      n.isRead = true;
      unreadCount.value = Math.max(0, unreadCount.value - 1);
      // 읽은 항목이 아래로, 같은 그룹 내 최신순 재정렬
      notifications.value = [...notifications.value].sort((a, b) => {
        if (a.isRead !== b.isRead) return a.isRead ? 1 : -1;
        return new Date(b.createdAt) - new Date(a.createdAt);
      });
    })
    .catch(() => {});
};

// 알림 단건 삭제
const handleDeleteNotification = (n) => {
  deleteNotification(n.notificationId)
    .then(() => {
      if (!n.isRead) unreadCount.value = Math.max(0, unreadCount.value - 1);
      notifications.value = notifications.value.filter(
        (item) => item.notificationId !== n.notificationId
      );
    })
    .catch(() => {});
};

// 시간 포맷
const formatTime = (isoString) => {
  if (!isoString) return '';
  const date = new Date(isoString);
  const now = new Date();
  const diffMs = now - date;
  const diffMin = Math.floor(diffMs / 60000);
  if (diffMin < 1) return '방금 전';
  if (diffMin < 60) return `${diffMin}분 전`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}시간 전`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay < 7) return `${diffDay}일 전`;
  return date.toLocaleDateString('ko-KR', { month: 'short', day: 'numeric' });
};

// 드롭다운 외부 클릭 시 닫기
const handleOutsideClick = (e) => {
  if (alarmWrap.value && !alarmWrap.value.contains(e.target)) {
    alarmOpen.value = false;
  }
};

// isLoggedIn이 true로 바뀌는 순간 (restoreSession 완료 후 포함) 폴링 시작
watch(
  () => authStore.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      loadUnreadCount();
      if (!pollTimer) {
        pollTimer = setInterval(loadUnreadCount, 30000);
      }
    } else {
      clearInterval(pollTimer);
      pollTimer = null;
      unreadCount.value = 0;
    }
  },
  { immediate: true }
);

onMounted(() => {
  document.addEventListener('click', handleOutsideClick);
});

onBeforeUnmount(() => {
  clearInterval(pollTimer);
  document.removeEventListener('click', handleOutsideClick);
});
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--color-border);
  height: 62px;
  display: flex;
  align-items: center;
}

.header-inner {
  width: min(1120px, calc(100% - 32px));
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: var(--space-lg);
}

.header-logo {
  display: flex;
  align-items: baseline;
  gap: 1px;
  white-space: nowrap;
  flex-shrink: 0;
  text-decoration: none;
  line-height: 1;
}

.logo-serif {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 20px;
  font-weight: 700;
  font-style: italic;
  color: var(--color-primary);
  letter-spacing: -0.01em;
}

.logo-sans {
  font-family: var(--font-sans, "Inter", sans-serif);
  font-size: 17px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: 0.02em;
}

.search-wrap {
  flex: 1;
}

.search-input {
  width: 100%;
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-pill);
  padding: 9px 18px 9px 40px;
  font-size: 14px;
  outline: none;
  background: var(--color-background);
  color: var(--color-text-main);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, background 0.18s ease;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='%23A1A1AA' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Ccircle cx='11' cy='11' r='8'/%3E%3Cpath d='m21 21-4.35-4.35'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: 14px center;
  background-size: 15px;
}

.search-input:focus {
  border-color: var(--color-primary);
  background-color: var(--color-surface);
  box-shadow: 0 0 0 3px var(--color-primary-soft);
}

.header-nav {
  display: flex;
  align-items: center;
  gap: var(--space-md);
  flex-shrink: 0;
}

.nav-link {
  font-size: 12px;
  font-weight: 700;
  color: var(--color-text-sub);
  letter-spacing: 0.06em;
  text-transform: uppercase;
  position: relative;
  padding-bottom: 2px;
  transition: color 0.18s ease;
}

.nav-link::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  right: 0;
  height: 1.5px;
  background: var(--color-primary);
  border-radius: 2px;
  transform: scaleX(0);
  transform-origin: left;
  transition: transform 0.18s ease;
}

.nav-link:hover {
  color: var(--color-text-main);
}

.nav-link:hover::after,
.nav-link.router-link-active::after {
  transform: scaleX(1);
}

.nav-link.router-link-active {
  color: var(--color-text-main);
}

/* ── 알림 벨 ── */
.alarm-wrap {
  position: relative;
}

.alarm-btn {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: transparent;
  border: none;
  cursor: pointer;
  color: var(--color-text-sub);
  transition: background 0.15s, color 0.15s;
}

.alarm-btn:hover {
  background: var(--color-border);
  color: var(--color-text-main);
}

.alarm-icon {
  width: 20px;
  height: 20px;
}

.alarm-badge {
  position: absolute;
  top: 2px;
  right: 2px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 8px;
  background: var(--color-primary, #6366f1);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 16px;
  text-align: center;
}

/* ── 드롭다운 ── */
.alarm-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 420px;
  max-height: 480px;
  overflow-y: auto;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md, 12px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  z-index: 200;
}

.alarm-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px 10px;
  border-bottom: 1px solid var(--color-border);
}

.alarm-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-main);
}

.read-all-btn {
  font-size: 12px;
  color: var(--color-primary, #6366f1);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
}

.read-all-btn:hover {
  text-decoration: underline;
}

.alarm-empty {
  padding: 32px 16px;
  text-align: center;
  font-size: 14px;
  color: var(--color-text-sub);
}

.alarm-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.alarm-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 16px;
  cursor: pointer;
  border-bottom: 1px solid var(--color-border);
  transition: background 0.12s;
  position: relative;
}

.alarm-item:last-child {
  border-bottom: none;
}

.alarm-item:hover {
  background: var(--color-background);
}

.alarm-item.unread {
  background: color-mix(in srgb, var(--color-primary, #6366f1) 6%, transparent);
}

.alarm-item-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 1px;
}

.alarm-item-icon svg {
  width: 14px;
  height: 14px;
}

.alarm-item-icon.icon-like {
  background: rgba(239, 68, 68, 0.12);
  color: #ef4444;
}

.alarm-item-icon.icon-comment {
  background: color-mix(in srgb, var(--color-primary, #6366f1) 12%, transparent);
  color: var(--color-primary, #6366f1);
}

.alarm-item-body {
  flex: 1;
  min-width: 0;
}

.alarm-item-text {
  font-size: 13px;
  color: var(--color-text-main);
  margin: 0 0 3px;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.alarm-item-book {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-primary, #6366f1);
  margin: 0 0 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.alarm-item-preview {
  font-size: 12px;
  color: var(--color-text-sub);
  margin: 0 0 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.alarm-item-comment {
  font-size: 12px;
  color: var(--color-text-sub);
  margin: 0 0 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.alarm-item-time {
  font-size: 11px;
  color: var(--color-text-sub);
  opacity: 0.7;
}

.alarm-item-actions {
  display: flex;
  flex-direction: row;
  gap: 2px;
  flex-shrink: 0;
  align-items: center;
  opacity: 0;
  transition: opacity 0.15s;
}

.alarm-item:hover .alarm-item-actions {
  opacity: 1;
}

.alarm-action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border: none;
  background: transparent;
  color: var(--color-text-sub);
  cursor: pointer;
  border-radius: 4px;
  padding: 0;
  transition: background 0.15s, color 0.15s;
}

.alarm-action-btn svg {
  width: 13px;
  height: 13px;
}

.alarm-action-btn:hover {
  background: var(--color-border);
  color: var(--color-primary, #6366f1);
}

.alarm-action-btn.delete:hover {
  color: var(--color-danger, #ef4444);
}

@media (max-width: 480px) {
  .search-wrap {
    display: none;
  }

  .alarm-dropdown {
    width: calc(100vw - 32px);
    right: -60px;
  }
}
</style>
