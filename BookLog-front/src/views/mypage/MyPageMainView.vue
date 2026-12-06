<template>
  <section class="page">
    <p v-if="error" class="error">{{ error }}</p>

    <!-- ① 상단: 프로필 + 최근 활동 좌우 배치 -->
    <div class="top-row">
      <div class="profile-section" ref="profileSectionRef">
        <!-- 상단: 아바타 + 닉네임/bio -->
        <div class="profile-top">
          <img
            v-if="profile?.profileImage"
            :src="profile.profileImage"
            class="avatar"
            alt="프로필 이미지"
          />
          <div v-else class="avatar avatar-placeholder" />

          <div class="profile-info">
            <div class="profile-name-row">
              <h2 class="profile-name">{{ profile?.nickname ?? authStore.user?.nickname }}</h2>
              <span v-if="providerBadge" :class="['provider-badge', `provider-badge--${providerBadge.key}`]">
                {{ providerBadge.label }}
              </span>
            </div>
            <p v-if="profile?.bio" class="profile-bio">{{ profile.bio }}</p>
          </div>
        </div>

        <!-- 설정 아이콘 (우상단 절대 배치) -->
        <div class="settings-menu" ref="settingsMenuRef">
          <button class="btn-settings" @click="settingsOpen = !settingsOpen" title="설정">
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="3"/>
              <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>
            </svg>
          </button>
          <div v-if="settingsOpen" class="settings-dropdown">
            <router-link to="/my/edit" class="dropdown-item" @click="settingsOpen = false">프로필 수정</router-link>
            <router-link to="/my/settings" class="dropdown-item" @click="settingsOpen = false">회원정보 수정</router-link>
          </div>
        </div>

        <!-- 하단: 통계 행 -->
        <div class="stats-row">
          <div :class="['stat-item', 'streak-stat', { 'streak-stat--active': (streak?.currentStreak ?? 0) > 0 }]">
            <span class="stat-icon" aria-label="연속 기록">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <defs>
                  <linearGradient id="streakFlameOuter" x1="12" y1="2" x2="12" y2="22" gradientUnits="userSpaceOnUse">
                    <stop offset="0" stop-color="var(--color-primary)" />
                    <stop offset="1" stop-color="var(--color-primary-dark)" />
                  </linearGradient>
                  <linearGradient id="streakFlameInner" x1="12" y1="11" x2="12" y2="21" gradientUnits="userSpaceOnUse">
                    <stop offset="0" stop-color="#ffffff" stop-opacity="0.9" />
                    <stop offset="1" stop-color="var(--color-primary)" stop-opacity="0.55" />
                  </linearGradient>
                </defs>
                <path
                  class="flame-outer"
                  d="M13.4 2.5c.4 3.2-1.7 4.6-1.7 6.5 0 1.1.8 1.9 2 1.9 1.9 0 3.1-1.9 2.7-4.6 2.9 2.2 4.4 5 4.4 8.1 0 4.2-3.4 7.1-8.6 7.1-4.9 0-8.2-3-8.2-7.2 0-3.7 2.3-6.5 5.3-8.5.1 2.3 1.2 4.1 2.4 4.1 1.3 0 .4-3.7 1.7-7.4Z"
                />
                <path
                  class="flame-inner"
                  d="M12.3 20.5c-2.3 0-3.9-1.4-3.9-3.5 0-1.9 1.2-3.4 2.9-4.6 0 1.5.7 2.5 1.5 2.5.9 0 .7-1.7 1.8-3.3 1.5 1.3 2.4 3.2 2.4 5.1 0 2.3-1.9 3.8-4.7 3.8Z"
                />
              </svg>
            </span>
            <span class="number">{{ streak?.currentStreak ?? 0 }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-icon" aria-label="읽은 책">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v17H6.5A2.5 2.5 0 0 1 4 17.5v-12Z" />
                <path d="M8 3v17" />
                <path d="M6.5 17H20" />
              </svg>
            </span>
            <span class="number">{{ booksRead }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-icon" aria-label="작성한 로그">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 20h16" />
                <path d="M6 16.5 17.5 5a2.1 2.1 0 0 1 3 3L9 19l-4 1 1-3.5Z" />
              </svg>
            </span>
            <span class="number">{{ logsWritten }}</span>
          </div>
        </div>
      </div>

      <!-- 최근 활동 섹션 -->
      <section class="activity-card recent-activity-card" ref="recentCardRef">
        <div class="recent-header">
          <h2 class="section-title" style="margin:0">최근 활동</h2>
          <div class="activity-tabs">
            <button
              v-for="tab in activityTabs"
              :key="tab.value"
              :class="['activity-tab', { 'activity-tab--active': activityFilter === tab.value }]"
              @click="activityFilter = tab.value"
            >{{ tab.label }}</button>
          </div>
        </div>

        <div class="timeline-scroll">
          <p v-if="filteredRecentActivities.length === 0" class="recent-empty muted">활동 내역이 없습니다.</p>
          <ul v-else class="timeline-list">
            <li
              v-for="(item, idx) in filteredRecentActivities"
              :key="item.key"
              class="timeline-item"
              @click="item.link && router.push(item.link)"
              :style="item.link ? 'cursor:pointer' : ''"
            >
              <!-- 타임라인 좌측: 선 + 점 -->
              <div class="timeline-left">
                <div class="tl-dot" :class="`dot-${item.type}`" />
                <div v-if="idx < filteredRecentActivities.length - 1" class="tl-line" />
              </div>
              <!-- 날짜 + 내용 -->
              <div class="timeline-body">
                <span class="tl-date muted">{{ item.date?.slice(0, 16).replace('T', ' ') }}</span>
                <div class="tl-content">
                  <span :class="['recent-badge', `badge-${item.type}`]">{{ item.typeLabel }}</span>
                  <span class="tl-desc">{{ item.desc }}</span>
                </div>
                <p v-if="item.sub" class="tl-sub muted">{{ item.sub }}</p>
              </div>
            </li>
          </ul>
        </div>
      </section>
    </div>

    <!-- ② Reading Activity (히트맵) -->
    <section class="activity-card">
      <div class="heatmap-header">
        <button class="heatmap-nav-btn" @click="prevMonth">&#8249;</button>
        <span class="heatmap-month-label">{{ activeLabelStr }}</span>
        <button class="heatmap-nav-btn" @click="nextMonth">&#8250;</button>
      </div>
      <div class="heatmap-row">
        <div
          v-for="(m, idx) in visibleMonths"
          :key="`${m.year}-${m.month}`"
          :class="['heatmap-panel', idx === 5 ? 'heatmap-panel--active' : '']"
        >
          <p class="heatmap-panel-label">{{ m.month }}월</p>
          <div class="heatmap-grid">
            <div
              v-for="(level, i) in cellsForMonth(m.year, m.month)"
              :key="i"
              :class="['heat-cell', level < 0 ? 'heat-empty' : `heat-${level}`]"
            />
          </div>
        </div>
      </div>
      <div class="heatmap-legend">
        <span class="muted" style="font-size:12px">Less</span>
        <div v-for="n in [0,1,2,3,4]" :key="n" :class="['heat-cell', `heat-${n}`]" />
        <span class="muted" style="font-size:12px">More</span>
      </div>
    </section>

    <!-- ③ 나의 독서 기록 -->
    <section class="activity-card">
      <div class="reading-section-head">
        <h2 class="section-title">나의 독서 기록</h2>
      </div>

      <!--
        책장: 알라딘 표지 주소에서 같은 상품의 실제 책등 사진을 찾아 꽂는다.
        책을 가리키거나 고르면 앞으로 꺼내지며 표지가 돌아 나온다. 책등 사진이 없으면 단색 책등으로 대신한다.
      -->
      <div v-if="shelfLoading" class="shelf-loading muted">책장 불러오는 중...</div>
      <div v-else-if="shelfBooks.length > 0" class="shelf">
        <div class="shelf-books">
          <button
            v-for="book in shelfBooks"
            :key="book.userBookId"
            class="book"
            :class="{ open: isBookOpen(book), selected: book.isbn === selectedIsbn }"
            :style="bookStyle(book)"
            :aria-pressed="book.isbn === selectedIsbn"
            :aria-label="`${book.title}, ${book.author}`"
            @mouseenter="hoverIsbn = book.isbn"
            @mouseleave="hoverIsbn = ''"
            @focus="hoverIsbn = book.isbn"
            @blur="hoverIsbn = ''"
            @click="handleBookSelect(book.isbn)"
          >
            <span class="book-spine" aria-hidden="true">
              <img
                v-if="spineSrc(book) && !spineFailed[book.isbn]"
                :src="spineSrc(book)"
                alt=""
                draggable="false"
                @load="onSpineLoad(book, $event)"
                @error="spineFailed[book.isbn] = true"
              />
              <span v-else class="book-spine-plain" :style="{ background: spineColor(book.isbn) }">
                <span>{{ book.title }}</span>
              </span>
            </span>
            <span class="book-cover" aria-hidden="true">
              <img :src="book.coverUrl || '/default-cover.png'" alt="" loading="lazy" draggable="false" />
            </span>
          </button>
        </div>
      </div>

      <!-- 선택된 책 배지 -->
      <div v-if="selectedShelfBook" class="selected-book-badge">
        <span class="badge-title">{{ selectedShelfBook.title }}</span>
        <button class="badge-close" @click="selectedIsbn = ''">✕</button>
      </div>

      <!-- 검색 + 정렬 -->
      <div class="search-filter-row">
        <input
          v-model="searchQuery"
          class="search-input"
          placeholder="구절 또는 소감 검색..."
        />
        <div class="activity-tabs">
          <button
            v-for="tab in sortTabs"
            :key="tab.value"
            :class="['activity-tab', { 'activity-tab--active': sortOrder === tab.value }]"
            @click="sortOrder = tab.value"
          >{{ tab.label }}</button>
        </div>
      </div>

      <div v-if="filteredActivity.length === 0" class="empty-state" style="padding:var(--space-lg) 0">
        <p>{{ selectedShelfBook ? `${selectedShelfBook.title}의 기록이 없습니다.` : '최근 활동이 없습니다.' }}</p>
      </div>
      <ul v-else class="activity-list">
        <li
          v-for="item in pagedActivity"
          :key="item.id"
          class="activity-item"
          @click="router.push(`/pauselog/${item.id}`)"
        >
          <span class="activity-dot" />
          <div class="activity-content">
            <span class="activity-desc">{{ item.description }}</span>
            <p v-if="item.quotedText" class="activity-quote">"{{ item.quotedText }}"</p>
            <p v-if="item.comment" class="activity-comment muted">{{ item.comment }}</p>
          </div>
          <span class="activity-date muted">{{ item.date?.slice(0, 16).replace('T', ' ') }}</span>
        </li>
      </ul>

      <!-- 페이지 버튼 -->
      <div v-if="totalPages > 1" class="pagination-row">
        <button class="page-nav" :disabled="currentPage === 1" @click="currentPage--" aria-label="이전">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <button
          v-for="p in visiblePages"
          :key="p"
          :class="['page-btn', { active: p === currentPage }]"
          @click="currentPage = p"
        >{{ p }}</button>
        <button class="page-nav" :disabled="currentPage === totalPages" @click="currentPage++" aria-label="다음">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>
        </button>
      </div>
    </section>

  </section>
</template>

<script setup>
import { onMounted, onUnmounted, nextTick, ref, reactive, computed, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import { fetchMyInfo, fetchMyStreak, fetchMyHeatmap } from '../../api/mypage';
import { fetchMyLogs } from '../../api/pauselog';
import { fetchMyReadingSessions } from '../../api/readingSession';
import { fetchLibrary } from '../../api/book';
import api from '../../api/index';

const router = useRouter();
const authStore = useAuthStore();
const profile = ref(null);

const providerBadge = computed(() => {
  const p = profile.value?.provider ?? authStore.user?.provider;
  if (!p || p === 'LOCAL') return null;
  if (p === 'KAKAO') return { key: 'kakao', label: '카카오' };
  if (p === 'NAVER') return { key: 'naver', label: '네이버' };
  return { key: 'social', label: p };
});

const profileSectionRef = ref(null);
const recentCardRef = ref(null);
let profileResizeObserver = null;

const syncRecentCardHeight = () => {
  if (!profileSectionRef.value || !recentCardRef.value) return;
  recentCardRef.value.style.height = `${profileSectionRef.value.offsetHeight}px`;
};

// 설정 드롭다운
const settingsOpen = ref(false);
const settingsMenuRef = ref(null);
const handleOutsideClick = (e) => {
  if (settingsMenuRef.value && !settingsMenuRef.value.contains(e.target)) {
    settingsOpen.value = false;
  }
};

const streak = ref(null);
const booksRead = ref(0);
const logsWritten = ref(0);
const allLogs = ref([]);
const searchQuery = ref('');
const sortOrder = ref('desc');
const sortTabs = [
  { value: 'desc', label: '최신순' },
  { value: 'asc',  label: '오래된순' },
];
const currentPage = ref(1);
const PAGE_SIZE = 5;
const error = ref('');

// ── 최근 활동 (통합 타임라인) ─────────────────────────────────────
const recentActivities = ref([]);
const activityFilter = ref('all');
const activityTabs = [
  { value: 'all',     label: '전체' },
  { value: 'log',     label: '로그' },
  { value: 'reading', label: '읽기' },
  { value: 'status',  label: '책 상태' },
  { value: 'comment', label: '댓글' },
  { value: 'like',    label: '좋아요' },
];
const filteredRecentActivities = computed(() => {
  const list = activityFilter.value === 'all'
    ? [...recentActivities.value]
    : recentActivities.value.filter(a => a.type === activityFilter.value);
  list.sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''));
  return list;
});

const loadRecentActivities = async () => {
  const all = [];

  // 읽기 세션 (API)
  try {
    const { data } = await fetchMyReadingSessions(30);
    const sessions = Array.isArray(data) ? data : [];
    sessions.forEach(s => {
      const mins = Math.floor((s.durationSec ?? 0) / 60);
      const secs = (s.durationSec ?? 0) % 60;
      const durationStr = mins > 0 ? `${mins}분 ${secs}초` : `${secs}초`;
      all.push({
        key:       `reading-${s.sessionId}`,
        type:      'reading',
        typeLabel: '읽기',
        desc:      `${s.bookTitle ?? ''} ${s.startPage ?? ''}p → ${s.endPage ?? ''}p · ${durationStr}`,
        sub:       null,
        date:      s.createdAt ?? s.sessionDate ?? '',
        link:      s.isbn ? `/book/${s.isbn}` : null,
      });
    });
  } catch (e) { console.error('[ReadingSessions] fetch 실패', e); }

  // 로그 (API)
  try {
    const { data } = await fetchMyLogs(1, 50);
    const logs = Array.isArray(data) ? data : (data?.content ?? []);
    logs.forEach(log => {
      const dateStr = log.logDate ?? log.createdAt?.slice(0, 10) ?? '';
      all.push({
        key:       `log-${log.logId}`,
        type:      'log',
        typeLabel: '로그',
        desc:      `${log.bookTitle ?? log.isbn} p.${log.pageNum}`,
        sub:       null,
        date:      log.createdAt ?? dateStr,
        link:      `/pauselog/${log.logId}`,
      });
    });
  } catch { /* ignore */ }

  // 책 상태 변경
  try {
    const { data } = await api.get('/users/me/library/history', { params: { page: 1, size: 20 } });
    const list = Array.isArray(data) ? data : (data?.content ?? []);
    const statusMap = { WISH: '읽고 싶어요', READING: '읽는 중', COMPLETED: '다 읽었어요', STOPPED: '중단' };
    list.forEach(item => all.push({
      key:       `status-${item.userBookId}-${item.status}`,
      type:      'status',
      typeLabel: '상태',
      desc:      `${item.title ?? item.bookTitle ?? ''} · ${statusMap[item.status] ?? item.status ?? ''}`,
      sub:       null,
      date:      item.changedAt ?? '',
      link:      item.isbn ? `/book/${item.isbn}` : null,
    }));
  } catch { /* ignore */ }

  // 댓글
  try {
    const { data } = await api.get('/users/me/comments', { params: { page: 1, size: 20 } });
    const list = Array.isArray(data) ? data : (data?.content ?? []);
    list.forEach(c => all.push({
      key:       `comment-${c.commentId}`,
      type:      'comment',
      typeLabel: '댓글',
      desc:      `${c.bookTitle ?? c.isbn ?? ''} p.${c.pageNum ?? ''}`,
      sub:       null,
      date:      c.createdAt ?? '',
      link:      c.logId ? `/pauselog/${c.logId}` : null,
    }));
  } catch { /* ignore */ }

  // 좋아요
  try {
    const { data } = await api.get('/users/me/likes', { params: { page: 1, size: 20 } });
    const list = Array.isArray(data) ? data : (data?.content ?? []);
    list.forEach(l => all.push({
      key:       `like-${l.logId}`,
      type:      'like',
      typeLabel: '좋아요',
      desc:      `${l.bookTitle ?? ''} p.${l.pageNum ?? ''}`,
      sub:       null,
      date:      l.createdAt ?? '',
      link:      l.logId ? `/pauselog/${l.logId}` : null,
    }));
  } catch { /* ignore */ }

  // datetime 기준 내림차순 정렬
  all.sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''));
  recentActivities.value = all;
};

// ── 책장 ──────────────────────────────────────────────────────────
const shelfBooks   = ref([]);
const shelfLoading = ref(false);
const selectedIsbn = ref('');

watch([searchQuery, sortOrder, selectedIsbn], () => { currentPage.value = 1; });

const filteredActivity = computed(() => {
  let list = [...allLogs.value];
  if (selectedIsbn.value) {
    const book = shelfBooks.value.find(b => b.isbn === selectedIsbn.value);
    if (book) list = list.filter(item => item.bookTitle === book.title);
  }
  const q = searchQuery.value.trim().toLowerCase();
  if (q) {
    list = list.filter(item =>
      (item.quotedText ?? '').toLowerCase().includes(q) ||
      (item.comment ?? '').toLowerCase().includes(q) ||
      (item.description ?? '').toLowerCase().includes(q),
    );
  }
  if (sortOrder.value === 'page') {
    list.sort((a, b) => (a.pageNum ?? 0) - (b.pageNum ?? 0));
  } else if (sortOrder.value === 'asc') {
    list.sort((a, b) => (a.date ?? '').localeCompare(b.date ?? ''));
  } else {
    list.sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''));
  }
  return list;
});

const totalPages = computed(() => Math.ceil(filteredActivity.value.length / PAGE_SIZE));

const visiblePages = computed(() => {
  const total = totalPages.value;
  if (total <= 0) return [];
  if (total <= 5) return Array.from({ length: total }, (_, i) => i + 1);

  const cur = currentPage.value;
  const maxVisible = 5;
  const half = Math.floor(maxVisible / 2);
  const start = Math.max(1, Math.min(cur - half, total - maxVisible + 1));
  const end = Math.min(total, start + maxVisible - 1);
  return Array.from({ length: end - start + 1 }, (_, i) => start + i);
});
const pagedActivity = computed(() => {
  const start = (currentPage.value - 1) * PAGE_SIZE;
  return filteredActivity.value.slice(start, start + PAGE_SIZE);
});

watch(totalPages, (nextTotal) => {
  if (nextTotal > 0 && currentPage.value > nextTotal) {
    currentPage.value = nextTotal;
  }
});

const selectedShelfBook = computed(() =>
  shelfBooks.value.find(b => b.isbn === selectedIsbn.value) ?? null,
);

const loadShelf = async () => {
  shelfLoading.value = true;
  try {
    const { data } = await fetchLibrary();
    shelfBooks.value = Array.isArray(data) ? data : [];
  } catch {
    shelfBooks.value = [];
  } finally {
    shelfLoading.value = false;
  }
};

const handleBookSelect = (isbn) => {
  selectedIsbn.value = selectedIsbn.value === isbn ? '' : isbn;
};

// ── spine 헬퍼 ────────────────────────────────────────────────────
const SPINE_PALETTE = [
  '#A8C5DA', '#B5CADA', '#C4B5D4', '#D4B5B5',
  '#B5D4C4', '#D4CDB5', '#C9B5D4', '#B5D4D4',
];
const spineColor = (isbn) => {
  const seed = parseInt((isbn ?? '00').slice(-2), 10);
  return SPINE_PALETTE[seed % SPINE_PALETTE.length];
};
const spineWidth = (book) => {
  const pages = (book.effectiveTotalPages > 0)
    ? book.effectiveTotalPages
    : (book.totalPages ?? 0);
  return Math.min(56, Math.max(18, Math.round(pages / 8)));
};

// 알라딘 표지 주소(.../product/…/cover500/ISBN_1.jpg)와 같은 위치에 실제 책등 사진(spineflip/ISBN_d.jpg)이 있다.
const spineSrc = (book) => {
  const url = book.coverUrl ?? '';
  if (!/image\.aladin\.co\.kr\/product\//.test(url)) return '';
  return url.replace(/\/cover\d*\//, '/spineflip/').replace(/_\d+\.(jpe?g|png|gif)$/i, '_d.jpg');
};
const spineRatio  = reactive({});
const spineFailed = reactive({});
const hoverIsbn   = ref('');

const onSpineLoad = (book, event) => {
  const { naturalWidth: w, naturalHeight: h } = event.target;
  if (w && h) spineRatio[book.isbn] = w / h;
};

const isBookOpen = (book) => book.isbn === selectedIsbn.value || book.isbn === hoverIsbn.value;

// 같은 책은 늘 같은 높이로 서도록 ISBN에서 작은 편차를 만든다. 두께는 실제 책등 사진의 비율을 따른다.
const bookStyle = (book) => {
  const seed = [...(book.isbn ?? '')].reduce((acc, ch) => (acc * 31 + ch.charCodeAt(0)) % 997, 7);
  const height = 196 + (seed % 4) * 6;
  const ratio = spineRatio[book.isbn];
  const spine = ratio ? Math.max(14, Math.round(height * ratio)) : spineWidth(book);
  return {
    '--book-h': `${height}px`,
    '--spine-w': `${spine}px`,
    '--cover-w': `${Math.round(height * 0.68)}px`,
  };
};

// ── 히트맵 ────────────────────────────────────────────────────────
const today = new Date();
const centerYear  = ref(today.getFullYear());
const centerMonth = ref(today.getMonth() + 1);

// 중앙 기준 ±5개월, 총 11개월
const visibleMonths = computed(() => {
  const result = [];
  for (let i = -5; i <= 5; i++) {
    let m = centerMonth.value + i;
    let y = centerYear.value;
    while (m < 1)  { m += 12; y -= 1; }
    while (m > 12) { m -= 12; y += 1; }
    result.push({ year: y, month: m });
  }
  return result;
});

const monthsData = ref({});
const daysInMonth = (year, month) => new Date(year, month, 0).getDate();

const cellsForMonth = (year, month) => {
  const key = `${year}-${String(month).padStart(2, '0')}`;
  const data = monthsData.value[key] ?? {};
  const firstDay = new Date(year, month - 1, 1).getDay();
  const total = daysInMonth(year, month);
  const cells = Array(firstDay).fill(-1);

  for (let dayNum = 1; dayNum <= total; dayNum++) {
    const day = String(dayNum).padStart(2, '0');
    const dateKey = `${key}-${day}`;
    // 백엔드 UNION(pause_logs + reading_sessions) 합산 카운트
    const cnt = data[dateKey] ?? 0;
    if (cnt === 0) cells.push(0);
    else if (cnt === 1) cells.push(1);
    else if (cnt <= 3) cells.push(2);
    else if (cnt <= 5) cells.push(3);
    else cells.push(4);
  }

  return cells;
};

const activeLabelStr = computed(() => `${centerYear.value}년 ${centerMonth.value}월`);

const fetchAndStore = async (year, month) => {
  const key = `${year}-${String(month).padStart(2, '0')}`;
  if (key in monthsData.value) return;
  try {
    const { data } = await fetchMyHeatmap(year, month);
    if (data && typeof data === 'object' && !Array.isArray(data)) {
      monthsData.value = { ...monthsData.value, [key]: data };
    } else if (Array.isArray(data)) {
      const map = {};
      data.forEach(({ date, logCount }) => { map[date] = logCount; });
      monthsData.value = { ...monthsData.value, [key]: map };
    } else {
      monthsData.value = { ...monthsData.value, [key]: {} };
    }
  } catch {
    monthsData.value = { ...monthsData.value, [key]: {} };
  }
};

const prevMonth = async () => {
  if (centerMonth.value === 1) { centerMonth.value = 12; centerYear.value -= 1; }
  else { centerMonth.value -= 1; }
  await fetchAndStore(visibleMonths.value[0].year, visibleMonths.value[0].month);
};

const nextMonth = async () => {
  if (centerMonth.value === 12) { centerMonth.value = 1; centerYear.value += 1; }
  else { centerMonth.value += 1; }
  await fetchAndStore(visibleMonths.value[10].year, visibleMonths.value[10].month);
};

const loadAllHeatmaps = async () => {
  await Promise.allSettled(
    visibleMonths.value.map(({ year, month }) => fetchAndStore(year, month))
  );
};

// ── 데이터 로드 ───────────────────────────────────────────────────
const loadProfile = async () => {
  const { data } = await fetchMyInfo();
  profile.value = data;
  authStore.setUser({
    userId:       data.userId,
    nickname:     data.nickname,
    profileImage: data.profileImage,
    bio:          data.bio,
    provider:     data.provider,
  });
};

const loadStreak = async () => {
  const { data } = await fetchMyStreak();
  streak.value = data;
};

const loadBooksRead = async () => {
  const { data } = await api.get('/library', { params: { status: 'COMPLETED' } });
  booksRead.value = Array.isArray(data) ? data.length : 0;
};

const loadLogsWritten = async () => {
  const { data } = await fetchMyLogs(1, 1);
  logsWritten.value = data?.totalElements ?? (Array.isArray(data) ? data.length : 0);
};

const loadActivity = async () => {
  const { data } = await fetchMyLogs(1, 100);
  const logs = Array.isArray(data) ? data : (data?.content ?? []);
  allLogs.value = logs.map((log) => ({
    id:          log.logId,
    bookTitle:   log.bookTitle ?? log.isbn,
    description: `${log.bookTitle ?? log.isbn} p.${log.pageNum}`,
    pageNum:     log.pageNum ?? 0,
    date:        log.logDate ?? log.createdAt?.slice(0, 10) ?? '',
    quotedText:  log.quotedText ?? '',
    comment:     log.comment ?? '',
  }));
};

onMounted(async () => {
  document.addEventListener('click', handleOutsideClick);
  error.value = '';
  const results = await Promise.allSettled([
    loadProfile(),
    loadStreak(),
    loadBooksRead(),
    loadLogsWritten(),
    loadActivity(),
    loadAllHeatmaps(),
    loadShelf(),
    loadRecentActivities(),
  ]);
  const firstFail = results.find(
    (r) => r.status === 'rejected' && r.reason?.response?.status >= 500,
  );
  if (firstFail) {
    error.value = '일부 정보를 불러오지 못했습니다.';
  }

  await nextTick();
  syncRecentCardHeight();
  if (profileSectionRef.value) {
    profileResizeObserver = new ResizeObserver(syncRecentCardHeight);
    profileResizeObserver.observe(profileSectionRef.value);
  }
});

onUnmounted(() => {
  document.removeEventListener('click', handleOutsideClick);
  profileResizeObserver?.disconnect();
});
</script>

<style scoped>
/* ── 상단 2열 레이아웃 ───────────────────────────────────────────── */
.top-row {
  display: flex;
  gap: var(--space-lg);
  align-items: flex-start;
  margin-bottom: var(--space-lg);
}

/* ── 프로필 섹션 ─────────────────────────────────────────────────── */
.profile-section {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--space-lg);
  padding: var(--space-xl);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  flex: 0 0 380px;
  margin-bottom: 0;
}

.recent-activity-card {
  flex: 1;
  margin-bottom: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  box-sizing: border-box;
}

.profile-top {
  display: flex;
  align-items: center;
  gap: var(--space-lg);
}

.settings-menu {
  position: absolute;
  top: var(--space-md);
  right: var(--space-md);
}

.btn-settings {
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  background: none;
  color: var(--color-text-sub);
  cursor: pointer;
  padding: 0;
  transition: color 0.15s;
}

.btn-settings:hover {
  color: var(--color-primary);
}

.settings-dropdown {
  position: absolute;
  top: calc(100% + 6px);
  right: 0;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  min-width: 120px;
  z-index: 100;
  overflow: hidden;
}

.dropdown-item {
  display: block;
  padding: 9px 14px;
  font-size: 13px;
  color: var(--color-text-main);
  text-decoration: none;
  transition: background 0.12s;
}

.dropdown-item:hover {
  background: var(--color-muted);
  color: var(--color-primary);
}

.avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.avatar-placeholder {
  background: var(--color-muted);
}

.profile-info {
  flex: 1;
  min-width: 0;
}

.profile-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}

.profile-name {
  font-size: 22px;
  font-weight: 700;
  margin: 0;
  letter-spacing: -0.01em;
}

.provider-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.3px;
  flex-shrink: 0;
}
.provider-badge--kakao { background: #FEE500; color: #3C1E1E; }
.provider-badge--naver { background: #03C75A; color: #fff; }
.provider-badge--social { background: var(--color-muted); color: var(--color-text-sub); }

.profile-bio {
  font-size: 14px;
  color: var(--color-text-sub);
  margin: 0;
}

/* ── 통계 행 ─────────────────────────────────────────────────────── */
.stats-row {
  display: flex;
  gap: 22px;
  align-items: center;
}

.stat-item {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 82px;
  min-height: 32px;
}

.stat-item .number {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-main);
  line-height: 1;
}

.stat-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  color: var(--color-text-sub);
}

.streak-stat--active .number,
.streak-stat--active .stat-icon {
  color: var(--color-primary);
}

.streak-stat--active .stat-icon {
  filter: drop-shadow(0 2px 5px color-mix(in srgb, var(--color-primary) 36%, transparent));
  transform: translateY(-1px);
}

.streak-stat--active .stat-icon svg {
  width: 21px;
  height: 21px;
  fill: none;
  stroke: none;
}

.streak-stat--active .flame-outer {
  fill: url("#streakFlameOuter");
  opacity: 1;
}

.streak-stat--active .flame-inner {
  fill: url("#streakFlameInner");
  opacity: 1;
}

.stat-icon svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

/* ── 최근 활동 헤더 ──────────────────────────────────────────────── */
.recent-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-md);
}

.activity-tabs {
  display: flex;
  gap: 4px;
}

.activity-tab {
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 500;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: none;
  color: var(--color-text-sub);
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
  white-space: nowrap;
}

.activity-tab:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.activity-tab--active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
}

/* ── 타임라인 ────────────────────────────────────────────────────── */
.timeline-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-right: 4px;
  scrollbar-width: thin;
  scrollbar-color: var(--color-border) transparent;
}

.timeline-scroll::-webkit-scrollbar {
  width: 4px;
}

.timeline-scroll::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 999px;
}

.timeline-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.timeline-item {
  display: flex;
  gap: 12px;
  position: relative;
}

.timeline-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  width: 12px;
}

.tl-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 3px;
}

.dot-log     { background: var(--color-primary); }
.dot-reading { background: #7C3AED; }
.dot-status  { background: #4CAF50; }
.dot-comment { background: #FF9800; }
.dot-like    { background: #E91E63; }

.tl-line {
  width: 2px;
  flex: 1;
  background: var(--color-border);
  margin: 4px 0;
  min-height: 16px;
}

.timeline-body {
  flex: 1;
  min-width: 0;
  padding-bottom: 18px;
  min-height: 62px;
}

.tl-date {
  font-size: 11px;
  display: block;
  margin-bottom: 4px;
}

.tl-content {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.recent-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 6px;
  border-radius: 8px;
  font-size: 11px;
  font-weight: 600;
  flex-shrink: 0;
}

.badge-log     { background: color-mix(in srgb, var(--color-primary) 15%, transparent); color: var(--color-primary); }
.badge-reading { background: color-mix(in srgb, #7C3AED 15%, transparent); color: #6d28d9; }
.badge-status  { background: color-mix(in srgb, #4CAF50 15%, transparent); color: #2e7d32; }
.badge-comment { background: color-mix(in srgb, #FF9800 15%, transparent); color: #e65100; }
.badge-like    { background: color-mix(in srgb, #E91E63 15%, transparent); color: #c2185b; }

.tl-desc {
  font-size: 13px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}

.tl-sub {
  font-size: 12px;
  margin: 3px 0 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-empty {
  font-size: 13px;
  padding: var(--space-md) 0;
  text-align: center;
}

/* ── 섹션 카드 ───────────────────────────────────────────────────── */
.activity-card {
  padding: var(--space-lg) var(--space-xl);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  margin-bottom: var(--space-lg);
}

.reading-section-head {
  margin-bottom: var(--space-md);
}


.section-title {
  font-size: 17px;
  font-weight: 700;
  margin: 0 0 var(--space-md);
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}

/* ── 히트맵 ──────────────────────────────────────────────────────── */
.heatmap-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

.heatmap-nav-btn {
  background: none;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  color: var(--color-text-sub);
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
  line-height: 1;
}

.heatmap-nav-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.heatmap-month-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-main);
}

.heatmap-row {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  gap: 12px;
  flex-wrap: nowrap;
}

.heatmap-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  opacity: 0.45;
  padding: 8px;
  border-radius: var(--radius-md);
  border: 1px solid transparent;
  transition: opacity 0.2s;
}

.heatmap-panel--active {
  opacity: 1;
  background: var(--color-surface);
  border-color: var(--color-primary);
  transform: scale(1.08);
  transform-origin: center bottom;
  z-index: 1;
}

.heatmap-panel-label {
  font-size: 11px;
  color: var(--color-text-sub);
  margin: 0;
}

.heatmap-panel--active .heatmap-panel-label {
  color: var(--color-primary);
  font-weight: 700;
  font-size: 12px;
}

.heatmap-grid {
  display: grid;
  grid-template-rows: repeat(7, 8px);
  grid-auto-flow: column;
  grid-auto-columns: 8px;
  gap: 2px;
}

.heatmap-panel--active .heatmap-grid {
  grid-template-rows: repeat(7, 10px);
  grid-auto-columns: 10px;
  gap: 3px;
}

.heat-cell { width: 100%; height: 100%; border-radius: 1px; }
.heat-empty { background: transparent; }
.heat-0 { background: var(--color-muted); }
.heat-1 { background: #B2DFDB; }
.heat-2 { background: #80CBC4; }
.heat-3 { background: #4DB6AC; }
.heat-4 { background: #00897B; }

.heatmap-legend {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: var(--space-sm);
}

.heatmap-legend .heat-cell {
  width: 11px;
  height: 11px;
  flex-shrink: 0;
}

/* ── 책장 ────────────────────────────────────────────────────────── */
.shelf-loading { font-size: 13px; margin-bottom: var(--space-md); }
/*
  선반은 한 줄의 가는 선과 그 아래 옅은 그림자만 둔다. 책 자체(실제 책등 사진)가 주인공이다.
  꺼내기: 책등이 왼쪽 모서리를 축으로 돌아 사라지고, 같은 축에서 표지가 돌아 나온다.
*/
.shelf {
  --ease-out-expo: cubic-bezier(0.16, 1, 0.3, 1);
  position: relative;
  margin-bottom: var(--space-lg);
}

.shelf::after {
  content: '';
  position: absolute;
  inset: auto 0 -10px;
  height: 10px;
  background: linear-gradient(180deg, rgba(24, 20, 16, 0.07), transparent);
  pointer-events: none;
}

.shelf-books {
  display: flex;
  align-items: flex-end;
  gap: 1px;
  padding: 20px 2px 0;
  border-bottom: 1px solid color-mix(in srgb, var(--color-text-main) 22%, transparent);
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: none;
}

.shelf-books::-webkit-scrollbar { display: none; }

.book {
  position: relative;
  flex: 0 0 auto;
  width: var(--spine-w);
  height: var(--book-h);
  padding: 0;
  border: none;
  background: none;
  cursor: pointer;
  perspective: 800px;
  transition:
    width 0.6s var(--ease-out-expo),
    transform 0.6s var(--ease-out-expo);
}

.book.open {
  z-index: 1;
  width: var(--cover-w);
  transform: translateY(-12px);
}

.book:focus-visible { outline: none; }
.book:focus-visible .book-cover {
  outline: 2px solid var(--color-primary);
  outline-offset: 3px;
}

.book-spine,
.book-cover {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  overflow: hidden;
  transform-origin: left center;
  backface-visibility: hidden;
  transition:
    transform 0.6s var(--ease-out-expo),
    opacity 0.35s ease;
}

.book-spine {
  width: var(--spine-w);
  border-radius: 1px 2px 2px 1px;
  box-shadow: 1px 0 2px rgba(24, 20, 16, 0.14);
}

/* 둥근 책등에 빛이 닿는 정도만 살짝 */
.book-spine::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg,
    rgba(0, 0, 0, 0.16),
    rgba(255, 255, 255, 0.10) 22%,
    transparent 55%,
    rgba(0, 0, 0, 0.12));
  pointer-events: none;
}

.book-spine img,
.book-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  user-select: none;
}

.book-spine-plain {
  display: flex;
  justify-content: center;
  height: 100%;
  padding-top: 14px;
}

.book-spine-plain span {
  max-height: calc(100% - 28px);
  overflow: hidden;
  color: var(--color-text-main);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.04em;
  white-space: nowrap;
  writing-mode: vertical-rl;
}

.book-cover {
  width: var(--cover-w);
  border-radius: 1px 3px 3px 1px;
  opacity: 0;
  transform: rotateY(90deg);
  background: var(--color-muted);
}

/* 책등이 접히는 자리의 음영 */
.book-cover::after {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 10px;
  background: linear-gradient(90deg, rgba(0, 0, 0, 0.18), transparent);
}

.book.open .book-spine {
  opacity: 0;
  transform: rotateY(-90deg);
}

.book.open .book-cover {
  opacity: 1;
  transform: rotateY(0deg);
  box-shadow:
    0 16px 28px -14px rgba(24, 20, 16, 0.45),
    0 2px 6px rgba(24, 20, 16, 0.12);
}

@media (prefers-reduced-motion: reduce) {
  .book,
  .book-spine,
  .book-cover { transition-duration: 0.01ms; }
}

/* ── 선택된 책 배지 ───────────────────────────────────────────────── */
.selected-book-badge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-sm);
  padding: 4px 10px 4px 12px;
  background: color-mix(in srgb, var(--color-primary) 12%, transparent);
  border: 1px solid var(--color-primary);
  border-radius: 20px;
  margin-bottom: var(--space-sm);
}
.badge-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-primary);
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.badge-close {
  background: none;
  border: none;
  color: var(--color-primary);
  font-size: 11px;
  cursor: pointer;
  padding: 0;
  line-height: 1;
  opacity: 0.7;
  transition: opacity 0.15s;
}
.badge-close:hover { opacity: 1; }

/* ── 검색·필터 ───────────────────────────────────────────────────── */
.search-filter-row {
  display: flex;
  gap: var(--space-sm);
  margin-bottom: var(--space-md);
  flex-wrap: wrap;
}
.search-input {
  flex: 1;
  min-width: 160px;
  padding: 7px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 13px;
  background: var(--color-bg);
  color: var(--color-text-main);
  outline: none;
  transition: border-color 0.15s;
}
.search-input:focus { border-color: var(--color-primary); }

/* ── 페이지 버튼 ──────────────────────────────────────────────────── */
.pagination-row {
  display: flex;
  justify-content: center;
  gap: var(--space-xs, 4px);
  margin-top: var(--space-md);
  flex-wrap: wrap;
}
.page-btn {
  min-width: 32px;
  height: 32px;
  padding: 0 8px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: none;
  color: var(--color-text-sub);
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
}
.page-btn:hover:not(:disabled) { border-color: var(--color-primary); color: var(--color-primary); }
.page-btn.active { background: var(--color-primary); border-color: var(--color-primary); color: #fff; font-weight: 600; }
.page-btn:disabled { opacity: 0.35; cursor: default; }

.page-nav {
  display: flex;
  align-items: center;
  justify-content: center;
  background: none;
  border: none;
  padding: 0 4px;
  color: var(--color-text-sub);
  cursor: pointer;
  transition: color 0.15s;
}
.page-nav:hover:not(:disabled) { color: var(--color-primary); }
.page-nav:disabled { opacity: 0.35; cursor: default; }

/* ── 활동 타임라인 ───────────────────────────────────────────────── */
.activity-list { list-style: none; margin: 0; padding: 0; }
.activity-item {
  display: flex;
  align-items: flex-start;
  gap: var(--space-md);
  padding: var(--space-md) var(--space-sm);
  border-bottom: 1px solid var(--color-border);
  cursor: pointer;
  border-radius: var(--radius-md);
  transition: background 0.12s;
}
.activity-item:hover { background: var(--color-muted); }
.activity-item:last-child { border-bottom: none; }
.activity-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--color-primary); margin-top: 6px; flex-shrink: 0; }
.activity-content { display: flex; flex-direction: column; gap: 4px; flex: 1; min-width: 0; }
.activity-desc { font-size: 14px; font-weight: 500; }
.activity-quote {
  font-size: 13px;
  color: var(--color-primary);
  border-left: 2px solid var(--color-primary);
  padding-left: 8px;
  margin: 2px 0 0;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.activity-comment {
  font-size: 13px;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.activity-date { font-size: 12px; white-space: nowrap; flex-shrink: 0; }

/* ── 작은 버튼 ───────────────────────────────────────────────────── */
.btn.small { padding: 6px 14px; font-size: 13px; }

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 768px) {
  .top-row { flex-direction: column; }
  .profile-section { flex: none; padding: var(--space-lg); }
  .profile-top { flex-wrap: wrap; }
  .stats-row { gap: var(--space-lg); }
}
</style>
