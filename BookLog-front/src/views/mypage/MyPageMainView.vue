<template>
  <section class="page">
    <p v-if="error" class="error">{{ error }}</p>

    <!-- ① 프로필 섹션 -->
    <div class="profile-section">
      <!-- 아바타 -->
      <img
        v-if="profile?.profileImage"
        :src="profile.profileImage"
        class="avatar"
        alt="프로필 이미지"
      />
      <div v-else class="avatar avatar-placeholder" />

      <!-- 텍스트 정보 -->
      <div class="profile-content">
        <div class="profile-header">
          <div>
            <div class="profile-name-row">
              <h2 class="profile-name">{{ profile?.nickname ?? authStore.user?.nickname }}</h2>
              <!-- 소셜 연동 뱃지 -->
              <span v-if="providerBadge" :class="['provider-badge', `provider-badge--${providerBadge.key}`]">
                {{ providerBadge.label }}
              </span>
            </div>
            <p v-if="profile?.bio" class="profile-bio">{{ profile.bio }}</p>
          </div>
          <div class="profile-actions">
            <router-link to="/my/edit" class="btn outline small">프로필 수정</router-link>
            <router-link to="/my/settings" class="btn-settings" title="회원정보 수정">
              <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="3"/>
                <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>
              </svg>
            </router-link>
          </div>
        </div>

        <!-- 통계 행 -->
        <div class="stats-row">
          <div class="stat-item">
            <span class="number">{{ streak?.currentStreak ?? 0 }}</span>
            <span class="label muted">연속 스트릭</span>
          </div>
          <div class="stat-item">
            <span class="number">{{ booksRead }}</span>
            <span class="label muted">Books Read</span>
          </div>
          <div class="stat-item">
            <span class="number">{{ logsWritten }}</span>
            <span class="label muted">Logs Written</span>
          </div>
        </div>
      </div>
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
              :class="['heat-cell', `heat-${level}`]"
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
      <h2 class="section-title">나의 독서 기록</h2>

      <!-- 책장 -->
      <div v-if="shelfLoading" class="shelf-loading muted">책장 불러오는 중...</div>
      <div v-else-if="shelfBooks.length > 0" class="shelf-wrap">
        <div class="shelf-books">
          <button
            v-for="book in shelfBooks"
            :key="book.userBookId"
            class="spine"
            :class="{ selected: book.isbn === selectedIsbn }"
            :style="spineStyle(book)"
            :data-title="book.title"
            :title="book.title"
            @click="handleBookSelect(book.isbn)"
          />
        </div>
        <div class="shelf-line" />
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
          placeholder="구절 또는 코멘트 검색..."
        />
        <select v-model="sortOrder" class="filter-select">
          <option value="desc">최신순</option>
          <option value="asc">오래된순</option>
        </select>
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
          <span class="activity-date muted">{{ item.date }}</span>
        </li>
      </ul>

      <!-- 페이지 버튼 -->
      <div v-if="totalPages > 1" class="pagination-row">
        <button
          v-for="p in totalPages"
          :key="p"
          :class="['page-btn', { active: p === currentPage }]"
          @click="currentPage = p"
        >{{ p }}</button>
      </div>
    </section>

  </section>
</template>

<script setup>
import { onMounted, ref, computed, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import { fetchMyInfo, fetchMyStreak, fetchMyHeatmap } from '../../api/mypage';
import { fetchMyLogs } from '../../api/pauselog';
import { fetchLibrary } from '../../api/book';
import api from '../../api/index';

const router = useRouter();
const authStore = useAuthStore();
const profile = ref(null);

// 소셜 연동 뱃지 정보 — provider 값이 있고 LOCAL이 아닐 때만 표시
const providerBadge = computed(() => {
  const p = profile.value?.provider ?? authStore.user?.provider;
  if (!p || p === 'LOCAL') return null;
  if (p === 'KAKAO') return { key: 'kakao', label: '카카오' };
  if (p === 'NAVER') return { key: 'naver', label: '네이버' };
  return { key: 'social', label: p };
});
const streak = ref(null);
const booksRead = ref(0);
const logsWritten = ref(0);
const allLogs = ref([]);
const searchQuery = ref('');
const sortOrder = ref('desc');
const currentPage = ref(1);
const PAGE_SIZE = 5;
const error = ref('');

// ── 책장 (watch·filteredActivity보다 먼저 선언해야 TDZ 오류 방지) ──
const shelfBooks   = ref([]);
const shelfLoading = ref(false);
const selectedIsbn = ref('');

// 검색·정렬·책 선택 변경 시 1페이지로 초기화
watch([searchQuery, sortOrder, selectedIsbn], () => { currentPage.value = 1; });

const filteredActivity = computed(() => {
  let list = [...allLogs.value];

  // 책장에서 책 선택 시 해당 책 로그만 표시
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
  list.sort((a, b) =>
    sortOrder.value === 'desc'
      ? (b.date ?? '').localeCompare(a.date ?? '')
      : (a.date ?? '').localeCompare(b.date ?? ''),
  );
  return list;
});

const totalPages = computed(() => Math.ceil(filteredActivity.value.length / PAGE_SIZE));
const pagedActivity = computed(() => {
  const start = (currentPage.value - 1) * PAGE_SIZE;
  return filteredActivity.value.slice(start, start + PAGE_SIZE);
});

// ── 책장 나머지 ───────────────────────────────────────────────────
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

// 같은 책 재클릭 시 토글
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

const spineStyle = (book) => ({
  width: `${spineWidth(book)}px`,
  background: spineColor(book.isbn),
});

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

const monthsData = ref({}); // { "YYYY-MM": { "YYYY-MM-DD": count } }

const daysInMonth = (year, month) => new Date(year, month, 0).getDate();

const cellsForMonth = (year, month) => {
  const key = `${year}-${String(month).padStart(2, '0')}`;
  const data = monthsData.value[key] ?? {};
  const total = daysInMonth(year, month);
  return Array.from({ length: total }, (_, i) => {
    const day = String(i + 1).padStart(2, '0');
    const cnt = data[`${key}-${day}`] ?? 0;
    if (cnt === 0) return 0;
    if (cnt === 1) return 1;
    if (cnt <= 3)  return 2;
    if (cnt <= 5)  return 3;
    return 4;
  });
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

const loadProfile = async () => {
  const { data } = await fetchMyInfo();
  profile.value = data;
  authStore.setUser({
    userId:       data.userId,
    nickname:     data.nickname,
    profileImage: data.profileImage,
    bio:          data.bio,
    provider:     data.provider,  // 소셜 연동 뱃지 표시에 사용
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
  // 페이지네이션 응답이면 totalElements, 아니면 배열 길이
  logsWritten.value = data?.totalElements ?? (Array.isArray(data) ? data.length : 0);
};

const loadActivity = async () => {
  const { data } = await fetchMyLogs(1, 100);
  const logs = Array.isArray(data) ? data : (data?.content ?? []);
  allLogs.value = logs.map((log) => ({
    id: log.logId,
    bookTitle: log.bookTitle ?? log.isbn,
    description: `${log.bookTitle ?? log.isbn} p.${log.pageNum} 기록`,
    date: log.logDate ?? log.createdAt?.slice(0, 10) ?? '',
    quotedText: log.quotedText ?? '',
    comment: log.comment ?? '',
  }));
};

onMounted(async () => {
  error.value = '';
  const results = await Promise.allSettled([
    loadProfile(),
    loadStreak(),
    loadBooksRead(),
    loadLogsWritten(),
    loadActivity(),
    loadAllHeatmaps(),
    loadShelf(),
  ]);
  const firstFail = results.find(
    (r) => r.status === 'rejected' && r.reason?.response?.status >= 500,
  );
  if (firstFail) {
    error.value = '일부 정보를 불러오지 못했습니다.';
  }
});
</script>

<style scoped>
/* ── 프로필 섹션 ─────────────────────────────────────────────────── */
.profile-section {
  display: flex;
  align-items: center;
  gap: var(--space-lg);
  padding: var(--space-xl);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  margin-bottom: var(--space-lg);
}

.btn-settings {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background: var(--color-bg);
  color: var(--color-text-sub);
  cursor: pointer;
  text-decoration: none;
  flex-shrink: 0;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
}

.btn-settings:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 8%, transparent);
}

.profile-actions {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  flex-shrink: 0;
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

.profile-content {
  flex: 1;
  min-width: 0;
}

.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-sm);
  margin-bottom: var(--space-md);
}

.profile-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}

.profile-name {
  font-size: 20px;
  font-weight: 700;
  margin: 0;
}

/* 소셜 연동 뱃지 */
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

.provider-badge--kakao {
  background: #FEE500;
  color: #3C1E1E;
}

.provider-badge--naver {
  background: #03C75A;
  color: #fff;
}

.provider-badge--social {
  background: var(--color-muted);
  color: var(--color-text-sub);
}

.profile-bio {
  font-size: 14px;
  color: var(--color-text-sub);
  margin: 0;
}

/* ── 통계 행 ─────────────────────────────────────────────────────── */
.stats-row {
  display: flex;
  gap: var(--space-xl);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.stat-item .number {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-main);
  line-height: 1;
}

.stat-item .label {
  font-size: 12px;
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

.section-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 var(--space-md);
  color: var(--color-text-main);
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

.heat-cell {
  width: 8px;
  height: 8px;
  border-radius: 1px;
}

.heat-0 { background: var(--color-muted); }
.heat-1 { background: #C4BFFF; }
.heat-2 { background: #9D96F5; }
.heat-3 { background: #7B72F0; }
.heat-4 { background: var(--color-primary); }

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
.shelf-loading {
  font-size: 13px;
  margin-bottom: var(--space-md);
}

.shelf-wrap {
  margin-bottom: var(--space-md);
}

/* 가로 스크롤 컨테이너 — 세로 overflow 차단으로 페이지 세로 스크롤 방지 */
.shelf-books {
  display: flex;
  align-items: flex-end;
  gap: 3px;
  /* hover 최대 translateY(-12px)를 흡수하는 padding-top */
  padding: 14px 4px 0;
  overflow-x: auto;
  overflow-y: hidden;   /* ← 세로 스크롤 완전 차단 */
  scrollbar-width: thin;
  scrollbar-color: var(--color-border) transparent;
}

.shelf-books::-webkit-scrollbar { height: 4px; }
.shelf-books::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 2px;
}

.spine {
  height: 140px;
  flex-shrink: 0;
  border: none;
  border-radius: 2px 0 0 2px;
  cursor: pointer;
  position: relative;
  padding: 0;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.spine:hover {
  transform: translateY(-7px);
  box-shadow: 2px -2px 10px rgba(0, 0, 0, 0.2);
  z-index: 1;
}

.spine.selected {
  transform: translateY(-12px);
  box-shadow: 2px -4px 14px rgba(0, 0, 0, 0.28);
  outline: 2px solid var(--color-primary);
  outline-offset: 1px;
  z-index: 2;
}

/* writing-mode로 세로 텍스트 — 위→아래 방향, spine 안에 클립 */
.spine::after {
  content: attr(data-title);
  writing-mode: vertical-rl;         /* 세로 텍스트 흐름 */
  transform: none;                    /* 위→아래 (기본 방향) */
  font-size: 10px;
  font-weight: 500;
  color: var(--color-text-main);
  text-shadow: none;
  pointer-events: none;
  max-height: 126px;                  /* spine 높이 - 상하 여백 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  letter-spacing: 0.3px;
}

.shelf-line {
  height: 9px;
  background: linear-gradient(
    to bottom,
    #bbb 0%,
    #d0d0d0 55%,
    transparent 100%
  );
  border-radius: 0 0 3px 3px;
  box-shadow: 0 3px 6px rgba(0, 0, 0, 0.09);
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

.search-input:focus {
  border-color: var(--color-primary);
}

.filter-select {
  padding: 7px 10px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 13px;
  background: var(--color-bg);
  color: var(--color-text-main);
  cursor: pointer;
  outline: none;
  transition: border-color 0.15s;
}

.filter-select:focus {
  border-color: var(--color-primary);
}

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

.page-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.page-btn.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
  font-weight: 600;
}

/* ── 활동 타임라인 ───────────────────────────────────────────────── */
.activity-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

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

.activity-item:hover {
  background: var(--color-muted);
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary);
  margin-top: 6px;
  flex-shrink: 0;
}

.activity-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.activity-desc {
  font-size: 14px;
  font-weight: 500;
}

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

.activity-date {
  font-size: 12px;
  white-space: nowrap;
  flex-shrink: 0;
}

/* ── 작은 버튼 ───────────────────────────────────────────────────── */
.btn.small {
  padding: 6px 14px;
  font-size: 13px;
}

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 600px) {
  .profile-section {
    flex-direction: column;
    align-items: flex-start;
    padding: var(--space-lg);
  }

  .profile-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .stats-row {
    gap: var(--space-lg);
  }
}
</style>
