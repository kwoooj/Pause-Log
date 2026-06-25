<template>
  <section class="page">
    <p v-if="loading" class="muted">도서 정보를 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <template v-if="book">
      <div class="detail-layout">

        <!-- ── 왼쪽 사이드바 (sticky) ───────────────────────────── -->
        <aside class="book-sidebar">

          <!-- 책 카드 -->
          <div class="book-card">
            <div class="book-cover-wrap">
              <img
                v-if="book.coverUrl"
                :src="book.coverUrl"
                :alt="displayTitle"
                class="book-cover-lg"
              />
              <div v-else class="book-cover-lg book-cover-empty" />
            </div>

            <!-- 제목 + 정보 수정 버튼 -->
            <div class="book-title-row">
              <h1 class="book-title">{{ displayTitle }}</h1>
              <button
                v-if="userBook"
                class="info-edit-btn"
                title="책 정보 수정"
                @click="openInfoEditModal"
                aria-label="책 정보 수정"
              >
                <svg width="15" height="15" viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="12" cy="12" r="3" />
                  <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z" />
                </svg>
              </button>
            </div>

            <p class="book-author muted">{{ book.author }}</p>
            <p class="book-publisher muted">{{ book.publisher }}</p>

            <!-- 별점: 내 별점 기준으로 별을 채우고, 오른쪽에 내 별점/평균 별점(참여자 수)을 함께 표시한다. -->
            <div class="book-rating-control">
              <div
                class="rating-picker"
                role="slider"
                tabindex="0"
                :aria-valuemin="0"
                :aria-valuemax="10"
                :aria-valuenow="userBook?.rating ?? 0"
                :aria-valuetext="ratingText(userBook?.rating)"
                @click="handleRatingClick"
                @keydown.left.prevent="adjustRating(-1)"
                @keydown.right.prevent="adjustRating(1)"
                @keydown.down.prevent="adjustRating(-1)"
                @keydown.up.prevent="adjustRating(1)"
              >
                <span class="stars-base">★★★★★</span>
                <span class="stars-fill" :style="{ width: `${ratingFillWidth(userBook?.rating)}%` }">
                  ★★★★★
                </span>
              </div>
              <span class="rating-score">{{ combinedRatingText }}</span>
            </div>

            <div v-if="userBook?.effectiveTotalPages > 0" class="progress-wrap">
              <div class="progress-bar" aria-hidden="true">
                <div
                  class="progress-fill"
                  :style="{ width: `${progressPercent}%` }"
                />
              </div>
              <span class="progress-label muted">
                {{ progressPercent }}% 읽음 · {{ userBook?.currentPage ?? 0 }} / {{ userBook.effectiveTotalPages }}p
              </span>
            </div>
          </div>

          <!-- 상태 변경 버튼 -->
          <div class="status-toggle">
            <button
              v-for="s in statuses"
              :key="s.value"
              :class="['status-btn', statusClass(s.value), { active: userBook?.status === s.value }]"
              :disabled="statusSaving"
              @click="setStatus(s.value)"
            >
              {{ s.label }}
            </button>
          </div>

          <!-- 액션 버튼 -->
          <div class="book-actions">
            <router-link :to="`/logs/new?isbn=${isbn}`" class="btn primary action-btn log-write-btn">
              <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>
              로그 작성
            </router-link>
            <router-link
              v-if="userBook?.status === 'COMPLETED'"
              :to="`/reports/${isbn}`"
              class="btn outline action-btn"
            >
              <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/><polyline points="10 9 9 9 8 9"/></svg>
              독서 리포트
            </router-link>
          </div>
        </aside>

        <!-- ── 오른쪽 메인 콘텐츠 ────────────────────────────────── -->
        <div class="book-main">
          <div class="book-main-sticky">

          <!-- 책소개 + 태그 -->
          <div
            v-if="aiSummaryLoading || hasAiSummary || aiSummaryError"
            class="ai-summary-panel"
          >
            <div v-if="aiSummaryLoading" class="ai-summary-loading" aria-label="AI 소개 생성 중">
              <span class="loading-spinner" aria-hidden="true"></span>
            </div>
            <p v-else-if="book.description" class="book-short-summary">{{ book.description }}</p>
            <p v-else-if="aiSummaryError" class="book-short-summary ai-summary-error">{{ aiSummaryError }}</p>
            <div v-if="!aiSummaryLoading && summaryTags.length" class="book-tags">
              <span
                v-for="tag in summaryTags"
                :key="tag"
                class="tag-chip"
              ># {{ tag }}</span>
            </div>
          </div>

          <div class="log-section-head">
            <span class="log-section-eyebrow">Reading Notes</span>

            <!-- 탭 + 정렬 드롭다운 -->
            <div class="tab-filter-row">
              <div class="tab-bar-inline">
                <button
                  :class="['tab-item', { active: activeTab === 'myLogs' }]"
                  @click="setActiveTab('myLogs')"
                >
                  나의 기록
                  <span class="tab-badge">{{ logsTotalCount }}</span>
                </button>
                <button
                  :class="['tab-item', { active: activeTab === 'topLogs' }]"
                  @click="setActiveTab('topLogs')"
                >인기 로그 TOP 5</button>
              </div>

              <!-- 정렬 드롭다운 (나의 기록 탭만) -->
              <div
                v-if="activeTab === 'myLogs'"
                ref="filterDropdownRef"
                class="filter-dropdown"
              >
                <button class="filter-toggle-btn" @click="filterOpen = !filterOpen">
                  ≡ {{ currentSortLabel }}
                  <span :class="['filter-arrow', { open: filterOpen }]">▾</span>
                </button>
                <div v-if="filterOpen" class="filter-menu">
                  <button
                    v-for="option in myLogSortOptions"
                    :key="option.value"
                    :class="['filter-menu-item', { active: myLogsSort === option.value }]"
                    @click="selectSort(option.value)"
                  >{{ option.label }}</button>
                </div>
              </div>
            </div>
          </div>
          </div>

          <!-- 로그 섹션 -->
          <div class="log-section">
            <!-- 나의 기록 -->
            <div v-if="activeTab === 'myLogs'">
              <p v-if="logsLoading && logs.length === 0" class="muted">기록을 불러오는 중입니다...</p>
              <div v-else-if="logs.length === 0" class="empty-state">
                <p>아직 작성한 기록이 없습니다.</p>
                <router-link :to="`/logs/new?isbn=${isbn}`" class="btn primary">첫 로그 작성하기</router-link>
              </div>
              <article
                v-for="log in logs"
                :key="log.logId"
                class="log-card"
                @click="openLogDetail(log.logId)"
              >
                <div class="log-card-header">
                  <span class="log-page-badge">p.{{ log.pageNum }}</span>
                  <span class="muted log-date">{{ formatDate(log.logDate || log.createdAt) }}</span>
                </div>
                <blockquote class="log-card-quote">"{{ log.quotedText }}"</blockquote>
                <p class="log-card-comment muted">{{ log.comment }}</p>
                <div class="log-card-footer">
                  <span class="log-stat">
                    <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                    </svg>
                    {{ log.likes ?? 0 }}
                  </span>
                  <span class="log-stat">
                    <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                    </svg>
                    {{ log.commentsCount ?? 0 }}
                  </span>
                </div>
              </article>
              <div v-if="logsTotalPages > 1" class="pagination">
                <button
                  class="page-nav"
                  :disabled="logsLoading || logsPage <= 1"
                  @click="loadLogs(logsPage - 1)"
                  aria-label="이전"
                >
                  <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                    <polyline points="15 18 9 12 15 6" />
                  </svg>
                </button>
                <button
                  v-for="page in visibleLogPages"
                  :key="page"
                  :class="['page-btn', { active: page === logsPage }]"
                  :disabled="logsLoading"
                  @click="loadLogs(page)"
                >{{ page }}</button>
                <button
                  class="page-nav"
                  :disabled="logsLoading || logsPage >= logsTotalPages"
                  @click="loadLogs(logsPage + 1)"
                  aria-label="다음"
                >
                  <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                    <polyline points="9 18 15 12 9 6" />
                  </svg>
                </button>
              </div>
            </div>

            <!-- 인기 로그 TOP5 -->
            <div v-else-if="activeTab === 'topLogs'">
              <div v-if="topLogs.length === 0" class="empty-state">
                <p>아직 인기 로그가 없습니다.</p>
              </div>
              <article
                v-for="(log, i) in topLogs"
                :key="log.logId"
                class="log-card top-log"
                @click="openLogDetail(log.logId)"
              >
                <div class="log-card-header">
                  <span class="top-log-number">{{ String(i + 1).padStart(2, '0') }}</span>
                  <span v-if="log.pageNum" class="log-page-badge">p.{{ log.pageNum }}</span>
                  <span>@{{ log.nickname }}</span>
                </div>
                <blockquote class="log-card-quote">"{{ log.quotedText }}"</blockquote>
                <p class="log-card-comment muted">{{ log.comment }}</p>
                <div class="log-card-footer">
                  <span class="log-stat">
                    <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                    </svg>
                    {{ log.likes ?? 0 }}
                  </span>
                  <span class="log-stat">
                    <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                    </svg>
                    {{ log.commentsCount ?? 0 }}
                  </span>
                </div>
              </article>
            </div>

          </div><!-- /log-section -->
        </div><!-- /book-main -->
      </div><!-- /detail-layout -->

      <!-- ── 모달: 책 정보 수정 (제목 + 전체 페이지 수) ─────────── -->
      <div v-if="showInfoEditModal" class="modal-overlay" @click.self="closeInfoEditModal">
        <div class="modal card card-pad">
          <p class="modal-msg">책 정보 수정</p>
          <div class="form-field">
            <label class="modal-label">표시 제목</label>
            <input
              v-model="infoTitleInput"
              class="input"
              type="text"
              maxlength="100"
              placeholder="표시 제목"
            />
          </div>
          <div class="form-field">
            <label class="modal-label">전체 페이지 수</label>
            <input
              v-model="infoTotalPagesInput"
              class="input"
              type="number"
              min="1"
              placeholder="예: 350"
            />
          </div>
          <p v-if="infoEditError" class="error">{{ infoEditError }}</p>
          <div class="modal-actions">
            <button class="btn outline" @click="closeInfoEditModal">취소</button>
            <button class="btn primary" :disabled="infoSaving" @click="submitInfoEdit">저장</button>
          </div>
        </div>
      </div>

      <!-- ── 모달: 상태 변경 시 전체 페이지 수 입력 ──────────────── -->
      <div v-if="showTotalPagesModal" class="modal-overlay" @click.self="showTotalPagesModal = false">
        <div class="modal card card-pad">
          <p class="modal-msg">전체 페이지 수를 입력해 주세요.</p>
          <input
            v-model="customTotalPagesInput"
            type="number"
            min="1"
            class="input"
            placeholder="예: 350"
          />
          <p v-if="customTotalPagesError" class="error">{{ customTotalPagesError }}</p>
          <div class="modal-actions">
            <button class="btn outline" @click="showTotalPagesModal = false">취소</button>
            <button class="btn primary" :disabled="statusSaving" @click="submitCustomTotalPages">저장</button>
          </div>
        </div>
      </div>

    </template>
  </section>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getBookDetail, generateBookSummary, addBookToLibrary, updateLibraryBook } from '../../api/book';
import { fetchBookLogs, fetchMyBookLogs } from '../../api/pauselog';
import api from '../../api/index';
import { useAuthStore } from '../../stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const isbn = computed(() => route.params.isbn);
const book = ref(null);
const userBook = ref(null);
const loading = ref(false);
const error = ref('');
const aiSummaryLoading = ref(false);
const aiSummaryError = ref('');

const allowedTabs = ['myLogs', 'topLogs'];
const normalizeTab = (tab) => (
  typeof tab === 'string' && allowedTabs.includes(tab) ? tab : 'myLogs'
);
const activeTab = ref(normalizeTab(route.query.tab));
const logs = ref([]);
const topLogs = ref([]);
const logsPage = ref(1);
const logsTotalCount = ref(0);
const logsTotalPages = ref(0);
const logsLoading = ref(false);
const logsPageSize = 10;
const logsRequestSeq = ref(0);

const myLogSortOptions = [
  { value: 'date_desc', label: '최신순' },
  { value: 'date_asc', label: '오래된순' },
  { value: 'page_asc', label: '페이지 낮은순' },
  { value: 'page_desc', label: '페이지 높은순' },
  { value: 'likes', label: '좋아요순' },
  { value: 'comments', label: '댓글순' },
];
const allowedMyLogSorts = myLogSortOptions.map((o) => o.value);
const normalizeMyLogsSort = (sort) => (
  typeof sort === 'string' && allowedMyLogSorts.includes(sort) ? sort : 'date_desc'
);
const myLogsSort = ref(normalizeMyLogsSort(route.query.sort));

/* ── 정렬 드롭다운 ── */
const filterOpen = ref(false);
const filterDropdownRef = ref(null);
const currentSortLabel = computed(
  () => myLogSortOptions.find((o) => o.value === myLogsSort.value)?.label ?? '최신순'
);
const selectSort = (sort) => {
  setMyLogsSort(sort);
  filterOpen.value = false;
};

/* ── 책 정보 수정 모달 (제목 + 페이지) ── */
const showInfoEditModal = ref(false);
const infoTitleInput = ref('');
const infoTotalPagesInput = ref('');
const infoEditError = ref('');
const infoSaving = ref(false);

const openInfoEditModal = () => {
  infoTitleInput.value = displayTitle.value;
  infoTotalPagesInput.value = String(
    userBook.value?.customTotalPages
      ?? userBook.value?.effectiveTotalPages
      ?? book.value?.totalPages
      ?? ''
  );
  infoEditError.value = '';
  showInfoEditModal.value = true;
};

const closeInfoEditModal = () => {
  showInfoEditModal.value = false;
  infoEditError.value = '';
};

const submitInfoEdit = async () => {
  if (infoSaving.value || !userBook.value) return;

  const customTitle = infoTitleInput.value.trim();
  const pagesRaw = Number(infoTotalPagesInput.value);

  if (!customTitle) {
    infoEditError.value = '표시 제목은 비워둘 수 없습니다.';
    return;
  }
  if (infoTotalPagesInput.value !== '' && (!Number.isInteger(pagesRaw) || pagesRaw < 1)) {
    infoEditError.value = '전체 페이지 수는 1 이상의 정수를 입력해 주세요.';
    return;
  }

  infoSaving.value = true;
  try {
    const payload = { customTitle };
    if (infoTotalPagesInput.value !== '') payload.customTotalPages = pagesRaw;
    await updateLibraryBook(userBook.value.userBookId, payload);
    closeInfoEditModal();
    await loadUserBook();
  } catch (err) {
    infoEditError.value = err.response?.data?.message || '저장에 실패했습니다.';
  } finally {
    infoSaving.value = false;
  }
};

/* ── 상태 변경 전체 페이지 수 모달 ── */
const showTotalPagesModal = ref(false);
const pendingStatus = ref(null);
const customTotalPagesInput = ref('');
const customTotalPagesError = ref('');
const totalPagesModalMode = ref('status');

const statusSaving = ref(false);
const ratingSaving = ref(false);

const statuses = [
  { value: 'WISH',      label: '읽고 싶어요' },
  { value: 'READING',   label: '읽는 중' },
  { value: 'COMPLETED', label: '다 읽었어요' },
];

/*
 * 상태 버튼과 진행률 색상을 같은 기준으로 맞추기 위한 class 계산 함수다.
 */
const statusClass = (status) => ({
  WISH: 'status-wish',
  READING: 'status-reading',
  COMPLETED: 'status-completed',
}[status] ?? 'status-wish');

const formatDate = (dateStr) => {
  if (!dateStr) return '';
  return new Date(dateStr).toLocaleDateString('ko-KR', {
    year: 'numeric', month: '2-digit', day: '2-digit',
  });
};

const loadBook = async () => {
  loading.value = true;
  error.value = '';
  try {
    const { data } = await getBookDetail(isbn.value);
    book.value = data;
  } catch (err) {
    error.value = err.response?.data?.message || '도서 정보를 불러오지 못했습니다.';
  } finally {
    loading.value = false;
  }
};

const loadAiSummary = async () => {
  if (!book.value || hasAiSummary.value || aiSummaryLoading.value) return;

  aiSummaryLoading.value = true;
  aiSummaryError.value = '';
  try {
    const { data } = await generateBookSummary(isbn.value);
    book.value = data;
    if (!hasAiSummary.value) {
      aiSummaryError.value = 'AI 소개를 생성할 수 없습니다.';
    }
  } catch (err) {
    aiSummaryError.value = err.response?.data?.message || 'AI 소개를 생성할 수 없습니다.';
  } finally {
    aiSummaryLoading.value = false;
  }
};

const loadUserBook = async () => {
  if (!authStore.isLoggedIn) return;
  try {
    const { data } = await api.get('/library');
    const found = Array.isArray(data) ? data.find((b) => b.isbn === isbn.value) : null;
    userBook.value = found ?? null;
  } catch {
    // 서재에 없거나 비로그인
  }
};

const visibleLogPages = computed(() => {
  const total = logsTotalPages.value;
  if (total <= 0) return [];
  if (total <= 5) return Array.from({ length: total }, (_, i) => i + 1);

  const maxVisible = 5;
  const half = Math.floor(maxVisible / 2);
  const start = Math.max(1, Math.min(logsPage.value - half, total - maxVisible + 1));
  const end = Math.min(total, start + maxVisible - 1);
  return Array.from({ length: end - start + 1 }, (_, i) => start + i);
});

const loadLogs = async (page = 1) => {
  if (logsLoading.value) return;
  const requestSeq = logsRequestSeq.value + 1;
  logsRequestSeq.value = requestSeq;
  logsLoading.value = true;
  try {
    const { data } = await fetchMyBookLogs(isbn.value, page, logsPageSize, myLogsSort.value);
    if (requestSeq !== logsRequestSeq.value) return;
    const nextLogs = data?.items ?? [];
    logs.value = nextLogs;
    logsPage.value = data?.page ?? page;
    logsTotalCount.value = data?.totalCount ?? logs.value.length;
    logsTotalPages.value = data?.totalPages ?? 0;
  } catch {
    if (requestSeq !== logsRequestSeq.value) return;
    logs.value = [];
    logsPage.value = 1;
    logsTotalCount.value = 0;
    logsTotalPages.value = 0;
  } finally {
    if (requestSeq === logsRequestSeq.value) logsLoading.value = false;
  }
};

const setActiveTab = (tab) => {
  const nextTab = normalizeTab(tab);
  activeTab.value = nextTab;
  if (route.query.tab === nextTab) return;
  router.replace({ query: { ...route.query, tab: nextTab } });
};

const setMyLogsSort = (sort) => {
  const nextSort = normalizeMyLogsSort(sort);
  if (myLogsSort.value === nextSort && route.query.sort === nextSort) return;
  myLogsSort.value = nextSort;
  router.replace({ query: { ...route.query, sort: nextSort } });
  loadLogs(1);
};

const bookDescription = computed(() => {
  const description = book.value?.description?.trim();
  return description || '등록된 책 소개가 없습니다.';
});

const summaryTags = computed(() => (
  book.value?.keyword
    ?.split(',')
    .map((tag) => tag.trim())
    .filter(Boolean) ?? []
));

const hasAiSummary = computed(() => (
  Boolean(book.value?.description?.trim()) && summaryTags.value.length > 0
));

const displayTitle = computed(() => userBook.value?.customTitle || book.value?.title || '');

const progressPercent = computed(() => {
  if (!userBook.value?.effectiveTotalPages) return 0;
  const current = userBook.value.currentPage ?? 0;
  return Math.min(100, Math.max(0, Math.round((current / userBook.value.effectiveTotalPages) * 100)));
});

const ratingFillWidth = (rating) => (rating ?? 0) * 10;

const ratingText = (rating) => {
  if (!rating) return '미평가';
  return `${(rating / 2).toFixed(1)}`;
};

const averageRatingValueText = computed(() => {
  const count = book.value?.ratingCount ?? 0;
  const average = book.value?.averageRating;
  if (!count || average == null) return '아직 없음';
  return `${Number(average).toFixed(1)}(${count})`;
});

/*
 * 별 오른쪽에는 내 별점/평균 별점(평가 인원) 형식으로 요약한다.
 * 예: 4.5/4.5(1)
 */
const combinedRatingText = computed(() => {
  const myRating = userBook.value?.rating ? ratingText(userBook.value.rating) : '미평가';
  return `${myRating}/${averageRatingValueText.value}`;
});

/*
 * 로그 상세에서 뒤로가기를 눌렀을 때 현재 탭, 정렬, 페이지 상태로 돌아올 수 있도록 query를 함께 남긴다.
 */
const openLogDetail = (logId) => {
  router.push({
    name: 'pauseLogDetail',
    params: { logId },
    query: {
      from: 'book',
      tab: activeTab.value,
      sort: myLogsSort.value,
      page: String(logsPage.value),
    },
  });
};

const saveRating = async (rating) => {
  if (ratingSaving.value) return;
  ratingSaving.value = true;
  try {
    if (!userBook.value) {
      await addBookToLibrary(isbn.value, 'WISH');
      await loadUserBook();
    }
    if (!userBook.value) throw new Error('내 서재 등록 후 별점을 저장할 수 없습니다.');
    await updateLibraryBook(userBook.value.userBookId, { rating });
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || err.message || '별점을 저장하지 못했습니다.');
  } finally {
    ratingSaving.value = false;
  }
};

const handleRatingClick = (event) => {
  const rect = event.currentTarget.getBoundingClientRect();
  const ratio = Math.min(Math.max((event.clientX - rect.left) / rect.width, 0), 1);
  const rating = Math.min(Math.max(Math.ceil(ratio * 10), 1), 10);
  saveRating(rating);
};

const adjustRating = (step) => {
  const currentRating = userBook.value?.rating ?? 0;
  saveRating(Math.min(Math.max(currentRating + step, 1), 10));
};

const loadTopLogs = async () => {
  try {
    const { data } = await fetchBookLogs(isbn.value, 1, 100);
    const all = Array.isArray(data) ? data : (data?.content ?? []);
    topLogs.value = [...all].sort((a, b) => (b.likes ?? 0) - (a.likes ?? 0)).slice(0, 5);
  } catch {
    topLogs.value = [];
  }
};

const hasMissingTotalPages = (target) => {
  const effective = target?.effectiveTotalPages ?? target?.totalPages ?? book.value?.totalPages ?? 0;
  return effective <= 0;
};

const validateCustomTotalPages = () => {
  const parsed = Number(customTotalPagesInput.value);
  if (!Number.isInteger(parsed) || parsed < 1) {
    customTotalPagesError.value = '전체 페이지 수는 1 이상의 정수만 입력할 수 있습니다.';
    return null;
  }
  customTotalPagesError.value = '';
  return parsed;
};

const setStatus = async (status) => {
  if (statusSaving.value) return;
  try {
    if ((status === 'READING' || status === 'COMPLETED') && hasMissingTotalPages(userBook.value ?? book.value)) {
      pendingStatus.value = status;
      totalPagesModalMode.value = 'status';
      customTotalPagesInput.value = '';
      customTotalPagesError.value = '';
      showTotalPagesModal.value = true;
      return;
    }
    statusSaving.value = true;
    if (userBook.value) {
      await updateLibraryBook(userBook.value.userBookId, { status });
    } else {
      await addBookToLibrary(isbn.value, status);
    }
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || '상태를 변경하지 못했습니다.');
  } finally {
    statusSaving.value = false;
  }
};

const submitCustomTotalPages = async () => {
  if (statusSaving.value) return;
  const customTotalPages = validateCustomTotalPages();
  if (customTotalPages == null) return;
  statusSaving.value = true;
  try {
    const status = pendingStatus.value;
    if (userBook.value) {
      await updateLibraryBook(userBook.value.userBookId, { status, customTotalPages });
    } else {
      await addBookToLibrary(isbn.value, 'WISH');
      await loadUserBook();
      if (userBook.value) {
        await updateLibraryBook(userBook.value.userBookId, { status, customTotalPages });
      }
    }
    showTotalPagesModal.value = false;
    pendingStatus.value = null;
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || '상태를 변경하지 못했습니다.');
  } finally {
    statusSaving.value = false;
  }
};

const refreshLogCounts = () =>
  Promise.allSettled([loadLogs(1), loadTopLogs()]);

watch(activeTab, () => { refreshLogCounts(); });

watch(() => route.query.tab, (tab) => {
  const nextTab = normalizeTab(tab);
  if (activeTab.value !== nextTab) activeTab.value = nextTab;
});

watch(() => route.query.sort, (sort) => {
  const nextSort = normalizeMyLogsSort(sort);
  if (myLogsSort.value === nextSort) return;
  myLogsSort.value = nextSort;
  if (activeTab.value === 'myLogs') loadLogs(1);
});

const handleWindowFocus = () => { refreshLogCounts(); };

const handleClickOutside = (e) => {
  if (filterDropdownRef.value && !filterDropdownRef.value.contains(e.target)) {
    filterOpen.value = false;
  }
};

onMounted(async () => {
  await loadBook();
  loadAiSummary();
  await Promise.allSettled([loadUserBook(), refreshLogCounts()]);
  window.addEventListener('focus', handleWindowFocus);
  document.addEventListener('click', handleClickOutside);
});

onBeforeUnmount(() => {
  window.removeEventListener('focus', handleWindowFocus);
  document.removeEventListener('click', handleClickOutside);
});
</script>

<style scoped>
/* ── 2단 레이아웃 ──────────────────────────────────────────────── */
.detail-layout {
  display: grid;
  grid-template-columns: minmax(220px, 280px) minmax(0, 1fr);
  gap: var(--space-xl);
  align-items: start;
}

/* ── 왼쪽 사이드바 (sticky) ────────────────────────────────────── */
.book-sidebar {
  position: sticky;
  top: 62px;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  width: 100%;
  max-width: 260px;
  overflow: visible;
}

/* ── 책 카드 ─────────────────────────────────────────────────────  */
.book-card {
  background: transparent;
  border: none;
  border-radius: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.book-cover-wrap {
  width: 100%;
  margin-bottom: 6px;
}

.book-cover-lg {
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-md);
  background: var(--color-muted);
  display: block;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
}

.book-cover-empty {
  width: 100%;
  aspect-ratio: 2 / 3;
  border-radius: var(--radius-md);
  background: var(--color-muted);
}

/* ── 제목 행 ─────────────────────────────────────────────────────  */
.book-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 6px;
}

.book-title {
  font-size: 18px;
  font-weight: 700;
  line-height: 1.3;
  margin: 0;
  flex: 1;
  letter-spacing: -0.01em;
}

.info-edit-btn {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: var(--color-text-disabled);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: color 0.18s ease, background 0.18s ease;
  margin-top: 2px;
}

.info-edit-btn:hover {
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 8%, transparent);
}

.info-edit-btn svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.book-author {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-primary);
}

.book-publisher {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-disabled);
}

/* ── 별점 ─────────────────────────────────────────────────────── */
.book-rating-control {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.rating-picker {
  position: relative;
  display: inline-block;
  line-height: 1;
  font-size: 18px;
  letter-spacing: 0;
  cursor: pointer;
  user-select: none;
}

.rating-picker:focus-visible {
  outline: 2px solid var(--color-primary);
  outline-offset: 3px;
}

.stars-base { color: #d1d5db; }

.stars-fill {
  position: absolute;
  inset: 0 auto 0 0;
  overflow: hidden;
  white-space: nowrap;
  color: #f5b301;
  pointer-events: none;
}

.rating-score {
  font-size: 13px;
  color: var(--color-text-sub);
}

/* ── 페이지 진행률 ─────────────────────────────────────────────── */
.progress-wrap {
  margin: var(--space-sm) 0 0;
}

.progress-bar {
  height: 6px;
  background: var(--color-muted);
  border-radius: 3px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: var(--color-primary);
  border-radius: 3px;
  transition: width 0.3s ease;
}

.progress-label {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.4;
}

/* ── 상태 버튼 ───────────────────────────────────────────────────  */
.status-toggle {
  display: flex;
  flex-direction: row;
  gap: 4px;
  background: var(--color-muted);
  border-radius: var(--radius-pill);
  padding: 3px;
  margin-top: 4px;
}

.status-btn {
  flex: 1;
  padding: 7px 4px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-text-sub);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: background var(--transition-base, 0.18s ease), color var(--transition-base, 0.18s ease);
  text-align: center;
  white-space: nowrap;
}

.status-btn:hover:not(.active):not(:disabled) {
  background: var(--color-surface);
  color: var(--color-text-main);
}

.status-btn.status-wish:hover:not(.active):not(:disabled) {
  color: var(--color-text-sub);
}

.status-btn.status-reading:hover:not(.active):not(:disabled) {
  color: var(--color-primary);
}

.status-btn.status-completed:hover:not(.active):not(:disabled) {
  color: var(--color-text-main);
}

.status-btn.active {
  color: #fff;
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(0,0,0,0.15);
}

.status-btn.status-wish.active {
  background: var(--color-text-sub);
}

.status-btn.status-reading.active {
  background: var(--color-primary);
}

.status-btn.status-completed.active {
  background: var(--color-text-main);
}

.status-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

/* ── 액션 버튼 ───────────────────────────────────────────────────  */
.book-actions {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 2px;
}

.action-btn {
  width: 100%;
  justify-content: center;
  font-size: 14px;
  gap: 6px;
  border: none;
}

.log-write-btn {
  letter-spacing: 0.02em;
}

.action-btn.btn.outline {
  background: color-mix(in srgb, var(--color-primary) 11%, transparent);
  color: var(--color-primary);
}

.action-btn.btn.outline:hover {
  background: color-mix(in srgb, var(--color-primary) 17%, transparent);
}

/* ── 오른쪽 메인 ─────────────────────────────────────────────────  */
.book-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.book-main-sticky {
  position: sticky;
  top: 62px;
  flex: 0 0 auto;
  z-index: 40;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  padding-bottom: var(--space-md);
  background: var(--color-background);
  isolation: isolate;
}

.book-main-sticky::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -14px;
  height: 14px;
  background: var(--color-background);
  pointer-events: none;
}

.log-section-head {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

/* ── AI 요약 ─────────────────────────────────────────────────────  */
.ai-summary-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
  padding: var(--space-md) 0;
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.book-short-summary {
  font-size: 14px;
  line-height: 1.85;
  color: var(--color-text-sub);
  margin: 0;
}

.ai-summary-error {
  color: var(--color-text-disabled);
}

.ai-summary-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 52px;
  color: var(--color-primary);
}

.loading-spinner {
  width: 22px;
  height: 22px;
  border: 2px solid color-mix(in srgb, currentColor 22%, transparent);
  border-top-color: currentColor;
  border-radius: 50%;
  animation: ai-summary-spin 0.8s linear infinite;
}

@keyframes ai-summary-spin {
  to {
    transform: rotate(360deg);
  }
}

.book-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tag-chip {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
  font-size: 12px;
  font-weight: 600;
  border: 1px solid color-mix(in srgb, var(--color-primary) 30%, var(--color-border));
  transition: background var(--transition-base, 0.18s ease), border-color var(--transition-base, 0.18s ease), color var(--transition-base, 0.18s ease);
}

.tag-chip:hover {
  background: color-mix(in srgb, var(--color-primary) 18%, #fff);
  color: var(--color-primary-dark);
  border-color: color-mix(in srgb, var(--color-primary) 55%, var(--color-border));
}

/* ── 로그 섹션 ───────────────────────────────────────────────────  */
.log-section {
  position: relative;
  z-index: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  flex: 1;
  min-height: 0;
  padding: 6px 2px 0 0;
}

/* ── 탭 + 필터 행 ────────────────────────────────────────────────  */
.tab-filter-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--color-border);
  padding-bottom: 0;
  gap: var(--space-md);
}

.tab-bar-inline {
  display: flex;
  gap: var(--space-xl);
}

.tab-item {
  padding: var(--space-sm) 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-sub);
  background: none;
  border: none;
  position: relative;
  cursor: pointer;
  transition: color 0.15s;
  white-space: nowrap;
}

.tab-item.active {
  color: var(--color-text-main);
  font-weight: 600;
}

.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--color-primary);
  border-radius: 2px;
}

.tab-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: var(--color-primary);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  margin-left: 4px;
  vertical-align: middle;
}

/* ── 정렬 드롭다운 ───────────────────────────────────────────────  */
.filter-dropdown {
  position: relative;
  flex-shrink: 0;
  margin-bottom: 1px;
}

.filter-toggle-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-sub);
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
  white-space: nowrap;
}

.filter-toggle-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.filter-arrow {
  font-size: 10px;
  transition: transform 0.15s;
  display: inline-block;
}

.filter-arrow.open {
  transform: rotate(180deg);
}

.filter-menu {
  position: absolute;
  right: 0;
  top: calc(100% + 4px);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  z-index: 50;
  min-width: 130px;
  overflow: hidden;
}

.filter-menu-item {
  display: block;
  width: 100%;
  padding: 9px 14px;
  text-align: left;
  background: transparent;
  border: none;
  font-size: 13px;
  color: var(--color-text-main);
  cursor: pointer;
  transition: background 0.1s;
}

.filter-menu-item:hover {
  background: var(--color-muted);
}

.filter-menu-item.active {
  color: var(--color-primary);
  font-weight: 600;
}

/* ── 로그 카드 ───────────────────────────────────────────────────  */
.log-card {
  position: relative;
  z-index: 0;
  padding: var(--space-md) var(--space-lg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  cursor: pointer;
  margin-bottom: var(--space-sm);
  transition: box-shadow 0.15s, border-color 0.15s, transform var(--transition-base, 0.18s ease);
}

.log-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 4px 16px rgba(77, 182, 172, 0.12);
  transform: translateY(-1px);
}

.log-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.log-page-badge {
  display: inline-block;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  border-radius: 4px;
  padding: 2px 8px;
  font-size: 12px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.log-date {
  font-size: 12px;
}

.log-card-quote {
  font-size: 15px;
  font-style: italic;
  line-height: 1.7;
  color: var(--color-text-main);
  border-left: 3px solid var(--color-primary);
  padding-left: 12px;
  margin: var(--space-sm) 0;
  word-break: keep-all;
}

.log-card-comment {
  font-size: 13px;
  line-height: 1.7;
  margin: 0;
  color: var(--color-text-sub);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.log-card-footer {
  display: flex;
  gap: var(--space-md);
  margin-top: var(--space-sm);
}

.log-stat {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--color-text-sub);
}

.log-stat svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

/* ── TOP5 번호 ───────────────────────────────────────────────────  */
.top-log-number {
  font-size: 18px;
  font-weight: 700;
  color: var(--color-accent, #B5763A);
  min-width: 28px;
  flex-shrink: 0;
}

.pagination {
  display: flex;
  gap: var(--space-xs);
  justify-content: center;
  align-items: center;
  margin-top: var(--space-lg);
  flex-wrap: wrap;
}

.page-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 32px;
  height: 32px;
  padding: 0 8px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
  color: var(--color-text-sub);
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
}

.page-nav {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  padding: 0;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-sub);
  cursor: pointer;
  transition: color 0.15s, background 0.15s;
}

.page-nav svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2.5;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.page-btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.page-nav:hover:not(:disabled) {
  color: var(--color-primary);
  background: transparent;
}

.page-btn.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
  font-weight: 600;
}

.page-btn:disabled,
.page-nav:disabled {
  opacity: 0.35;
  cursor: default;
}

/* ── 모달 ────────────────────────────────────────────────────────  */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.35);
  display: grid;
  place-items: center;
  z-index: 200;
}

.modal {
  width: min(360px, calc(100% - 32px));
}

.modal-msg {
  margin: 0 0 var(--space-md);
  font-weight: 700;
  font-size: 16px;
  letter-spacing: -0.01em;
}

.modal-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
  color: var(--color-text-main);
}

.form-field {
  margin-bottom: var(--space-md);
}

.modal-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: flex-end;
  margin-top: var(--space-md);
}

/* ── 반응형 ──────────────────────────────────────────────────────  */
@media (max-width: 860px) {
  .detail-layout {
    grid-template-columns: 1fr;
    height: auto;
    min-height: 0;
  }

  .book-sidebar {
    position: static;
    max-width: none;
    max-height: none;
    overflow: visible;
  }

  .book-cover-wrap {
    max-width: none;
  }

  .book-main {
    position: static;
    height: auto;
    overflow: visible;
  }

  .book-main-sticky {
    position: static;
  }

  .log-section {
    min-height: 0;
    overflow: visible;
    padding-right: 0;
  }
}
.log-section-eyebrow {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
  margin-bottom: 2px;
}
</style>
