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
            <h2 class="profile-name">{{ profile?.nickname ?? authStore.user?.nickname }}</h2>
            <p v-if="profile?.bio" class="profile-bio">{{ profile.bio }}</p>
          </div>
          <router-link to="/my/edit" class="btn outline small">프로필 수정</router-link>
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

    <!-- ③ Recent Activity -->
    <section class="activity-card">
      <h2 class="section-title">Recent Activity</h2>
      <div v-if="recentActivity.length === 0" class="empty-state" style="padding:var(--space-lg) 0">
        <p>최근 활동이 없습니다.</p>
      </div>
      <ul v-else class="activity-list">
        <li
          v-for="item in recentActivity"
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
    </section>

    <!-- ④ 내 서재 -->
    <section class="activity-card library-card-section">
      <div class="section-head">
        <h2 class="section-title" style="margin:0">내 서재</h2>
        <router-link to="/library" class="btn outline small">전체 보기</router-link>
      </div>
      <p class="muted" style="margin:var(--space-sm) 0 0; font-size:14px">
        서재 도서 목록은 내 서재 페이지에서 관리하세요.
      </p>
    </section>

  </section>
</template>

<script setup>
import { onMounted, ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import { fetchMyInfo, fetchMyStreak, fetchMyHeatmap } from '../../api/mypage';
import { fetchMyLogs } from '../../api/pauselog';
import api from '../../api/index';

const router = useRouter();
const authStore = useAuthStore();
const profile = ref(null);
const streak = ref(null);
const booksRead = ref(0);
const logsWritten = ref(0);
const recentActivity = ref([]);
const error = ref('');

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
    userId: data.userId,
    nickname: data.nickname,
    profileImage: data.profileImage,
    bio: data.bio,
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
  const { data } = await fetchMyLogs(1, 5);
  const logs = Array.isArray(data) ? data : (data?.content ?? []);
  recentActivity.value = logs.map((log) => ({
    id: log.logId,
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

.profile-name {
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 4px;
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
  opacity: 0.6;
  padding: 8px;
  border-radius: var(--radius-md);
  border: 1px solid transparent;
}

.heatmap-panel--active {
  opacity: 1;
  background: var(--color-surface);
  border-color: var(--color-primary);
}

.heatmap-panel-label {
  font-size: 11px;
  color: var(--color-text-sub);
  margin: 0;
}

.heatmap-panel--active .heatmap-panel-label {
  color: var(--color-primary);
  font-weight: 700;
}

.heatmap-grid {
  display: grid;
  grid-template-rows: repeat(7, 8px);
  grid-auto-flow: column;
  grid-auto-columns: 8px;
  gap: 2px;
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

/* ── 내 서재 카드 ────────────────────────────────────────────────── */
.library-card-section .section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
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
