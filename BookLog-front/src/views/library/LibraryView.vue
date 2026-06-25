<template>
  <section class="page">

    <!-- 툴바 -->
    <div class="library-toolbar">
      <div class="library-title-wrap">
        <span class="library-eyebrow">My Collection</span>
        <h1 class="page-title library-heading" style="margin:0">Library</h1>
      </div>
      <select v-model="sort" class="select" style="width:auto" @change="load">
        <option value="recent">최근 등록순</option>
        <option value="title">가나다순</option>
      </select>
    </div>

    <!-- 상태 필터 탭 -->
    <div class="tab-bar status-tab-bar">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        :class="['tab-item', 'status-tab', tabClass(tab.value), { active: filter === tab.value }]"
        @click="setFilter(tab.value)"
      >
        <span class="status-tab-icon" aria-hidden="true" v-html="tab.icon" />
        {{ tab.label }}
        <span v-if="tabCounts[tab.value]" class="tab-count">{{ tabCounts[tab.value] }}</span>
      </button>
    </div>

    <!-- 도서 그리드 -->
    <div v-if="books.length > 0" class="library-grid">
      <article
        v-for="item in books"
        :key="item.userBookId"
        class="library-card"
        @click="router.push(`/book/${item.isbn}`)"
      >
        <!-- 커버 -->
        <div class="cover-wrap">
          <img
            :src="item.coverUrl || '/default-cover.png'"
            :alt="displayBookTitle(item)"
            class="book-cover"
          />
          <span class="status-badge" :class="statusClass(item.status)">
            {{ statusLabel(item.status) }}
          </span>
          <div class="card-hover-overlay">
            <button
              v-if="item.status === 'READING' || item.status === 'WISH'"
              class="overlay-btn"
              @click.stop="openReadingSession(item)"
              :title="item.status === 'WISH' ? '읽기 시작' : '이어서 읽기'"
              :aria-label="item.status === 'WISH' ? '읽기 시작' : '이어서 읽기'"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
                <polygon points="5,3 19,12 5,21" />
              </svg>
            </button>
            <button
              class="overlay-btn danger"
              @click.stop="showDeleteConfirm = item.userBookId"
              title="삭제"
              aria-label="삭제"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M3 6h18" />
                <path d="M8 6V4h8v2" />
                <path d="M6 6l1 15h10l1-15" />
                <path d="M10 11v6" />
                <path d="M14 11v6" />
              </svg>
            </button>
          </div>
          <div class="log-count-overlay">
            내가 작성한 로그 {{ item.myLogCount ?? 0 }}개
          </div>
        </div>

        <!-- 진행률 바 (커버 바로 아래) -->
        <div class="progress-row">
          <div class="progress-bar-track">
            <div
              :class="['progress-bar-fill', statusClass(item.status)]"
              :style="{ width: `${progressPercent(item)}%` }"
            />
          </div>
          <span class="progress-pct">{{ progressPercent(item) }}%</span>
        </div>

        <!-- 카드 정보 -->
        <div class="card-info">
          <strong class="card-title">{{ displayBookTitle(item) }}</strong>
          <p class="card-author muted">{{ item.author }}</p>
          <div class="card-rating" :aria-label="ratingText(item.rating)">
            <span class="rating-stars" aria-hidden="true">
              <span
                v-for="starIndex in 5"
                :key="starIndex"
                :class="starClass(item.rating, starIndex)"
              >★</span>
            </span>
            <span v-if="item.rating" class="rating-value">{{ ratingText(item.rating) }}</span>
          </div>
        </div>
      </article>
    </div>

    <!-- 빈 상태 -->
    <div v-else class="empty-state">
      <p>서재에 담긴 책이 없습니다.</p>
      <router-link to="/book" class="btn primary">첫 도서 추가하기</router-link>
    </div>

    <!--
      내 서재에서 현재까지 읽은 페이지를 수정하는 모달을 추가한다.
      selectedProgressBook에 선택된 서재 항목을 저장하고, currentPageInput으로 현재 페이지를 입력받는다.
      저장 시 백엔드 5단계 PUT /library/{userBookId} 부분 수정 API에 { currentPage }만 전송한다.
    -->
    <div v-if="showProgressEditModal" class="modal-overlay" @click.self="closeProgressEditModal">
      <div class="modal card card-pad">
        <p class="modal-msg">현재까지 읽은 페이지를 입력해 주세요.</p>
        <input
          v-model="currentPageInput"
          type="number"
          min="0"
          class="input"
          placeholder="예: 120"
        />
        <p v-if="currentPageError" class="error">{{ currentPageError }}</p>
        <div class="modal-actions">
          <button class="btn outline" @click="closeProgressEditModal">취소</button>
          <button class="btn primary" @click="submitCurrentPage">저장</button>
        </div>
      </div>
    </div>
    
    <!-- 삭제 확인 모달 -->
    <div
      v-if="showDeleteConfirm"
      class="modal-overlay modal-overlay--delete"
      @click.self="showDeleteConfirm = null"
    >
      <div class="modal card card-pad" @click.stop>
        <p class="modal-msg">서재에서 삭제하시겠습니까?</p>
        <p v-if="deleteError" class="error" style="margin:0 0 8px;font-size:13px">{{ deleteError }}</p>
        <div class="modal-actions">
          <button class="btn outline" :disabled="deleteLoading" @click="showDeleteConfirm = null">취소</button>
          <button class="btn danger" :disabled="deleteLoading" @click="removeBook(showDeleteConfirm)">
            {{ deleteLoading ? '삭제 중…' : '삭제' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 읽기 세션 모달 -->
    <ReadingSessionModal
      v-if="showReadingSessionModal && readingSessionBook"
      :book="readingSessionBook"
      @close="closeReadingSession"
      @session-complete="onSessionComplete"
    />

  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';

/*
 * 현재 페이지 저장을 위해 updateLibraryBook도 함께 import한다.
 */
import { removeLibraryBook, updateLibraryBook } from '../../api/book';
import ReadingSessionModal from '../../components/library/ReadingSessionModal.vue';
 

const router = useRouter();
const books = ref([]);
const allBooks = ref([]);
const filter = ref('');
const sort = ref('recent');
const showDeleteConfirm = ref(null);
const deleteLoading = ref(false);
const deleteError = ref('');

/*
 * 읽기 세션 모달 상태
 */
const showReadingSessionModal = ref(false);
const readingSessionBook = ref(null);

const openReadingSession = (item) => {
  // WISH 상태는 1p부터 시작, READING은 마지막 읽은 페이지부터
  readingSessionBook.value = item.status === 'WISH'
    ? { ...item, currentPage: 1 }
    : item;
  showReadingSessionModal.value = true;
};

const closeReadingSession = () => {
  showReadingSessionModal.value = false;
  readingSessionBook.value = null;
};

const onSessionComplete = async (sessionRecord) => {
  // 세션 완료 후 목록 새로고침 (currentPage, status 반영)
  await load();
};


/*
 * 현재 페이지 수정 모달 상태를 추가한다.
 */
const showProgressEditModal = ref(false);
const selectedProgressBook = ref(null);
const currentPageInput = ref('');
const currentPageError = ref('');

const tabs = [
  {
    value: '',
    label: '전체',
    icon: '<svg viewBox="0 0 24 24"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M4 4.5A2.5 2.5 0 0 1 6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15Z"/></svg>',
  },
  {
    value: 'WISH',
    label: '읽고 싶어요',
    icon: '<svg viewBox="0 0 24 24"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16Z"/></svg>',
  },
  {
    value: 'READING',
    label: '읽는 중',
    icon: '<svg viewBox="0 0 24 24"><path d="M12 7v14"/><path d="M3 18a1 1 0 0 0 1 1h6a2 2 0 0 1 2 2 2 2 0 0 1 2-2h6a1 1 0 0 0 1-1V4a1 1 0 0 0-1-1h-5a3 3 0 0 0-3 3 3 3 0 0 0-3-3H4a1 1 0 0 0-1 1v14Z"/></svg>',
  },
  {
    value: 'COMPLETED',
    label: '다 읽었어요',
    icon: '<svg viewBox="0 0 24 24"><path d="M20 6 9 17l-5-5"/></svg>',
  },
];

const tabCounts = computed(() => {
  const counts = { '': allBooks.value.length };
  allBooks.value.forEach((item) => {
    counts[item.status] = (counts[item.status] ?? 0) + 1;
  });
  return counts;
});

const progressPercent = (item) => {
  if (item.status === 'COMPLETED') return 100;
  if (item.status === 'READING') return item.progressRate ?? 0;
  return 0; // WISH
};

/*
 * 독서 상태별 진행바 색상을 한 곳에서 결정한다.
 * 카드의 상태 문구와 진행률 색이 어긋나지 않도록 동일한 status 값을 기준으로 class를 만든다.
 */
const statusClass = (status) => ({
  WISH: 'status-wish',
  READING: 'status-reading',
  COMPLETED: 'status-completed',
}[status] ?? 'status-wish');

const statusLabel = (status) => ({
  WISH: '읽고 싶어요',
  READING: '읽는 중',
  COMPLETED: '다 읽었어요',
}[status] ?? status ?? '');

/*
 * 서재 상태 탭의 활성 밑줄도 카드 진행바와 같은 색 체계를 사용한다.
 * 전체 탭은 특정 독서 상태가 아니므로 기본 primary 색을 유지한다.
 */
const tabClass = (status) => ({
  '': 'status-all',
  WISH: 'status-wish',
  READING: 'status-reading',
  COMPLETED: 'status-completed',
}[status] ?? 'status-all');

const ratingText = (rating) => {
  if (!rating) return '';
  return `${(rating / 2).toFixed(1)}`;
};

/*
 * 백엔드의 1~10 별점 스케일을 5개의 별 모양으로 변환한다.
 * 절반 단위는 half class로 표시하고, 점수 텍스트는 별 오른쪽에 따로 둬 별끼리 겹치지 않게 한다.
 */
const starClass = (rating, starIndex) => {
  const value = rating ?? 0;
  const fullThreshold = starIndex * 2;
  const halfThreshold = fullThreshold - 1;

  if (value >= fullThreshold) return 'star full';
  if (value >= halfThreshold) return 'star half';
  return 'star empty';
};

/*
 * [내서재 고도화 7단계 - 완성 코드: 내서재 표시 제목 계산]
 * 역할: 카드와 이미지 대체 텍스트에서 사용자별 표시 제목을 공용 제목보다 우선 사용한다.
 */
const displayBookTitle = (item) => item.customTitle || item.title;

const load = async () => {
  const params = { sort: sort.value };
  if (filter.value) params.status = filter.value;
  const { data } = await api.get('/library', { params });
  books.value = data;
  if (filter.value) {
    const { data: allData } = await api.get('/library', { params: { sort: sort.value } });
    allBooks.value = allData;
  } else {
    allBooks.value = data;
  }
};

const setFilter = (value) => {
  filter.value = value;
  load();
};

const removeBook = async (userBookId) => {
  deleteLoading.value = true;
  deleteError.value = '';
  try {
    await removeLibraryBook(userBookId);
    showDeleteConfirm.value = null;
    await load();
  } catch (err) {
    deleteError.value = err.response?.data?.message || '삭제에 실패했습니다. 다시 시도해 주세요.';
  } finally {
    deleteLoading.value = false;
  }
};

/*
 * 읽는 중 카드에서 현재 페이지 수정 버튼을 누르면 모달을 열고 기존 currentPage를 입력값으로 채운다.
 */
const openProgressEditModal = (item) => {
  selectedProgressBook.value = item;
  currentPageInput.value = String(item.currentPage ?? 0);
  currentPageError.value = '';
  showProgressEditModal.value = true;
};

const closeProgressEditModal = () => {
  showProgressEditModal.value = false;
  selectedProgressBook.value = null;
  currentPageInput.value = '';
  currentPageError.value = '';
};

/*
 * 현재 페이지 입력값은 0 이상의 정수만 허용한다.
 * effectiveTotalPages가 1 이상이면 현재 페이지가 유효 전체 페이지 수를 넘지 않도록 프론트에서도 1차 검증한다.
 * 저장 성공 후 목록을 다시 불러오면 백엔드 progressRate가 반영된 진행률을 볼 수 있다.
 */
const submitCurrentPage = async () => {
  const item = selectedProgressBook.value;
  if (!item) return;

  const parsed = Number(currentPageInput.value);
  const effectiveTotalPages = item.effectiveTotalPages ?? item.totalPages ?? 0;

  if (!Number.isInteger(parsed) || parsed < 0) {
    currentPageError.value = '현재 페이지는 0 이상의 정수만 입력할 수 있습니다.';
    return;
  }
  if (effectiveTotalPages > 0 && parsed > effectiveTotalPages) {
    currentPageError.value = `현재 페이지는 전체 페이지 수(${effectiveTotalPages}쪽)를 초과할 수 없습니다.`;
    return;
  }

  await updateLibraryBook(item.userBookId, { currentPage: parsed });
  closeProgressEditModal();
  await load();
};

onMounted(load);
</script>

<style scoped>
/* ── 툴바 ────────────────────────────────────────────────────────── */
.library-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

/* ── 도서 그리드 ─────────────────────────────────────────────────── */
.library-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, 160px);
  gap: var(--space-md);
  margin-top: var(--space-md);
}

/* ── 도서 카드 ───────────────────────────────────────────────────── */
.library-card {
  position: relative;
  cursor: pointer;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  transition: box-shadow 0.2s ease, transform 0.2s ease;
  width: 160px;
  display: flex;
  flex-direction: column;
}

.library-card:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.14);
  transform: translateY(-3px);
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.library-card:hover .log-count-overlay {
  opacity: 1;
  transform: translateY(0);
}

.library-card:hover .card-hover-overlay {
  opacity: 1;
}

.status-tab-bar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: var(--space-lg);
}

.status-tab {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 36px;
  padding: 8px 2px;
  border-radius: 0;
  font-size: 13px;
  font-weight: 500;
  border: none;
  background: transparent;
  color: var(--color-text-sub);
  cursor: pointer;
  transition: color 0.15s;
}

.status-tab::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 1px;
  height: 2px;
  border-radius: 2px;
  background: transparent;
  transition: background 0.15s;
}

.status-tab:hover {
  color: var(--color-primary);
}

.status-tab.active {
  color: var(--color-primary);
}

.status-tab.active::after {
  background: var(--color-primary);
}

.status-tab.status-wish.active,
.status-tab.status-wish:hover {
  color: #71717A;
}

.status-tab.status-wish.active::after {
  background: #71717A;
}

.status-tab.status-completed.active,
.status-tab.status-completed:hover {
  color: var(--color-success);
}

.status-tab.status-completed.active::after {
  background: var(--color-success);
}

.status-tab-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.status-tab-icon :deep(svg) {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.tab-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 6px;
  border-radius: 10px;
  background: color-mix(in srgb, currentColor 12%, transparent);
  color: inherit;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}

.tab-item.status-wish.active::after {
  background: #A1A1AA;
}

.tab-item.status-all.active::after {
  background: var(--color-text-main);
}

.tab-item.status-reading.active::after {
  background: var(--color-primary);
}

.tab-item.status-completed.active::after {
  background: var(--color-success);
}

/* ── 커버 ────────────────────────────────────────────────────────── */
.cover-wrap {
  position: relative;
  overflow: hidden;
}

.book-cover {
  display: block;
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  background: var(--color-muted);
}

.status-badge {
  position: absolute;
  top: var(--space-sm);
  left: var(--space-sm);
  z-index: 2;
  display: inline-flex;
  align-items: center;
  max-width: calc(100% - var(--space-md));
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--color-text-main);
  font-size: 11px;
  font-weight: 700;
  line-height: 1.2;
  box-shadow: 0 3px 10px rgba(0,0,0,0.14);
  white-space: nowrap;
}

.status-badge.status-wish {
  color: #52525B;
}

.status-badge.status-reading {
  color: var(--color-primary-dark, var(--color-primary));
}

.status-badge.status-completed {
  color: var(--color-success);
}

.card-hover-overlay {
  position: absolute;
  inset: 0;
  z-index: 3;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.15s;
  background: rgba(0, 0, 0, 0.38);
}

.overlay-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  border: 1px solid rgba(255,255,255,0.32);
  background: rgba(255,255,255,0.92);
  color: var(--color-primary);
  cursor: pointer;
  transition: transform 0.15s, background 0.15s, color 0.15s;
}

.overlay-btn:hover {
  transform: translateY(-1px);
  background: #fff;
}

.overlay-btn.danger {
  color: var(--color-danger, #DC2626);
}

.overlay-btn svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.overlay-btn svg polygon {
  fill: currentColor;
  stroke: none;
}

.log-count-overlay {
  position: absolute;
  left: var(--space-sm);
  right: var(--space-sm);
  bottom: var(--space-sm);
  opacity: 0;
  transform: translateY(4px);
  transition: opacity 0.15s, transform 0.15s;
  border-radius: var(--radius-sm);
  background: rgba(24, 24, 27, 0.72);
  color: #fff;
  padding: 7px 8px;
  font-size: 12px;
  font-weight: 600;
  text-align: center;
  pointer-events: none;
}

/* ── 진행률 행 ───────────────────────────────────────────────────── */
.progress-row {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px var(--space-sm) 4px;
}

.progress-bar-track {
  flex: 1;
  height: 3px;
  background: var(--color-muted);
  border-radius: 2px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s;
}

.progress-bar-fill.status-wish {
  background: #A1A1AA;
}

.progress-bar-fill.status-reading {
  background: var(--color-primary);
}

.progress-bar-fill.status-completed {
  background: var(--color-success);
}

.progress-pct {
  font-size: 11px;
  color: var(--color-text-sub);
  white-space: nowrap;
  min-width: 28px;
  text-align: right;
}

/* ── 카드 정보 ───────────────────────────────────────────────────── */
.card-info {
  padding: 4px var(--space-sm) var(--space-sm);
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}

.card-title {
  font-size: 13px;
  line-height: 1.4;
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-author {
  margin: 0;
  font-size: 11px;
}

.card-rating {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: auto;
  padding-top: 4px;
}

.rating-stars {
  display: inline-flex;
  align-items: center;
  gap: 1px;
  min-width: 70px;
  line-height: 1;
  font-size: 13px;
  letter-spacing: 0;
}

.star {
  color: #d1d5db;
}

.star.full {
  color: #f5b301;
}

.star.half {
  color: #f5b301;
  opacity: 0.55;
}

.rating-value {
  color: var(--color-text-sub);
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
}


/* ── 삭제 확인 모달 ──────────────────────────────────────────────── */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.35);
  display: grid;
  place-items: center;
  z-index: 200;
}
.modal-overlay--delete {
  z-index: 500;
}

.modal {
  width: min(320px, calc(100% - 32px));
}

.modal-msg {
  margin: 0 0 var(--space-md);
  font-weight: 600;
  font-size: 15px;
}

.modal-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: flex-end;
}

@media (max-width: 480px) {
  .library-toolbar {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-sm);
  }
}
.library-title-wrap {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.library-eyebrow {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
}

.library-heading {
  letter-spacing: -0.01em;
}
</style>
