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
              >✎</button>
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
            <router-link :to="`/logs/new?isbn=${isbn}`" class="btn primary action-btn">
              ✏️ 로그 작성
            </router-link>
            <router-link
              v-if="userBook?.status === 'COMPLETED'"
              :to="`/reports/${isbn}`"
              class="btn outline action-btn"
            >
              📋 내 독서 리포트
            </router-link>
          </div>
        </aside>

        <!-- ── 오른쪽 메인 콘텐츠 ────────────────────────────────── -->
        <div class="book-main">

          <!-- AI 책소개 -->
          <div
            v-if="book.shortSummary || book.keyword"
            class="ai-summary-panel"
          >
            <p v-if="book.shortSummary" class="book-short-summary">{{ book.shortSummary }}</p>
            <div v-if="book.keyword" class="book-tags">
              <span
                v-for="tag in book.keyword.split(',')"
                :key="tag"
                class="tag-chip"
              ># {{ tag.trim() }}</span>
            </div>
          </div>

          <!-- 로그 섹션 -->
          <div class="log-section">

            <!-- 탭 + 정렬 드롭다운 -->
            <div class="tab-filter-row">
              <div class="tab-bar-inline">
                <button
                  :class="['tab-item', { active: activeTab === 'myLogs' }]"
                  @click="setActiveTab('myLogs')"
                >나의 기록</button>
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

            <!-- 나의 기록 -->
            <div v-if="activeTab === 'myLogs'">
              <div class="my-log-count-row">
                <strong>나의 기록 {{ logsTotalCount }}개</strong>
              </div>
              <p v-if="logsLoading" class="muted">기록을 불러오는 중입니다...</p>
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
                <div class="log-card-meta">
                  <span>p.{{ log.pageNum }}</span>
                  <span>{{ formatDate(log.logDate || log.createdAt) }}</span>
                  <span class="spacer" />
                  <span>♥ {{ log.likes ?? 0 }}</span>
                  <span>✉ {{ log.commentsCount ?? 0 }}</span>
                </div>
                <div class="log-card-body">
                  <p class="log-card-quote">{{ log.quotedText }}</p>
                  <p class="log-card-comment muted">{{ log.comment }}</p>
                </div>
              </article>
              <div v-if="logsTotalPages > 1" class="pagination">
                <button
                  class="btn outline"
                  :disabled="logsLoading || logsPage <= 1"
                  @click="loadLogs(logsPage - 1)"
                >이전</button>
                <span class="page-indicator">{{ logsPage }} / {{ logsTotalPages }}</span>
                <button
                  class="btn outline"
                  :disabled="logsLoading || logsPage >= logsTotalPages"
                  @click="loadLogs(logsPage + 1)"
                >다음</button>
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
                <div class="log-card-meta">
                  <span class="top-log-number">{{ String(i + 1).padStart(2, '0') }}</span>
                  <span>@{{ log.nickname }}</span>
                  <span class="spacer" />
                  <span>♥ {{ log.likes ?? 0 }}</span>
                  <span>✉ {{ log.commentsCount ?? 0 }}</span>
                </div>
                <div class="log-card-body">
                  <p class="log-card-quote">{{ log.quotedText }}</p>
                  <p class="log-card-comment muted">{{ log.comment }}</p>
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
import { getBookDetail, addBookToLibrary, updateLibraryBook } from '../../api/book';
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

const allowedTabs = ['myLogs', 'topLogs'];
const normalizeTab = (tab) => (
  typeof tab === 'string' && allowedTabs.includes(tab) ? tab : 'myLogs'
);
const activeTab = ref(normalizeTab(route.query.tab));
const logs = ref([]);
const topLogs = ref([]);
const initialLogsPage = Number(route.query.page);
const logsPage = ref(Number.isInteger(initialLogsPage) && initialLogsPage > 0 ? initialLogsPage : 1);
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

const loadLogs = async (page = 1) => {
  const requestSeq = logsRequestSeq.value + 1;
  logsRequestSeq.value = requestSeq;
  logsLoading.value = true;
  try {
    const { data } = await fetchMyBookLogs(isbn.value, page, logsPageSize, myLogsSort.value);
    if (requestSeq !== logsRequestSeq.value) return;
    logs.value = data?.items ?? [];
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

const displayTitle = computed(() => userBook.value?.customTitle || book.value?.title || '');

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
  Promise.allSettled([loadLogs(logsPage.value), loadTopLogs()]);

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
  grid-template-columns: 240px 1fr;
  gap: var(--space-xl);
  align-items: start;
  min-height: calc(100vh - 140px);
}

/* ── 왼쪽 사이드바 (sticky) ────────────────────────────────────── */
.book-sidebar {
  position: sticky;
  top: 88px;
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
  max-height: calc(100vh - 108px);
  overflow-y: auto;
}

/* ── 책 카드 ─────────────────────────────────────────────────────  */
.book-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-md);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.book-cover-wrap {
  width: 100%;
  margin-bottom: 4px;
}

.book-cover-lg {
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-md);
  background: var(--color-muted);
  display: block;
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
}

.info-edit-btn {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-sub);
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
  margin-top: 2px;
}

.info-edit-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.book-author,
.book-publisher {
  margin: 0;
  font-size: 13px;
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

/* ── 상태 버튼 ───────────────────────────────────────────────────  */
.status-toggle {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.status-btn {
  width: 100%;
  padding: 10px;
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-text-main);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s, color 0.15s;
  text-align: center;
}

.status-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.status-btn.active {
  color: #fff;
  font-weight: 600;
}

.status-btn.status-wish.active {
  border-color: #71717A;
  background: #71717A;
}

.status-btn.status-reading.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
}

.status-btn.status-completed.active {
  border-color: var(--color-success);
  background: var(--color-success);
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
}

.action-btn {
  width: 100%;
  justify-content: center;
}

/* ── 오른쪽 메인 ─────────────────────────────────────────────────  */
.book-main {
  display: flex;
  flex-direction: column;
  gap: var(--space-lg);
  min-width: 0;
  overflow: visible;
}

/* ── AI 요약 ─────────────────────────────────────────────────────  */
.ai-summary-panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: var(--space-lg);
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

.book-short-summary {
  font-size: 15px;
  line-height: 1.8;
  color: var(--color-text-main);
  margin: 0;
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
  background: var(--color-primary-soft, #eef2ff);
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 500;
}

/* ── 로그 섹션 ───────────────────────────────────────────────────  */
.log-section {
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  max-height: calc(100vh - 260px);
  min-height: 360px;
  overflow-y: auto;
  padding-right: 2px;
}

.my-log-count-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-sm);
  color: var(--color-text-main);
  font-size: 14px;
}

/* ── 탭 + 필터 행 ────────────────────────────────────────────────  */
.tab-filter-row {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--color-border);
  padding-bottom: 0;
  gap: var(--space-md);
  background: var(--color-background);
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
  padding: var(--space-lg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  cursor: pointer;
  margin-bottom: var(--space-sm);
  transition: box-shadow 0.15s;
}

.log-card:hover {
  box-shadow: var(--shadow-card);
}

.log-card-meta {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  font-size: 13px;
  color: var(--color-text-sub);
  padding-bottom: var(--space-sm);
  border-bottom: 1px solid var(--color-border);
  margin-bottom: var(--space-sm);
}

.spacer { flex: 1; }

.log-card-body {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-lg);
}

.log-card-quote {
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-text-main);
  margin: 0;
}

.log-card-comment {
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
}

/* ── TOP5 번호 ───────────────────────────────────────────────────  */
.top-log-number {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-disabled);
  min-width: 32px;
  flex-shrink: 0;
}

/* ── 페이지네이션 ────────────────────────────────────────────────  */
.pagination {
  display: flex;
  gap: var(--space-sm);
  justify-content: center;
  align-items: center;
  margin-top: var(--space-lg);
  flex-wrap: wrap;
}

.page-indicator {
  min-width: 56px;
  color: var(--color-text-sub);
  font-size: 13px;
  font-weight: 600;
  text-align: center;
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
  font-weight: 600;
  font-size: 15px;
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
  }

  .book-sidebar {
    position: static;
    max-height: none;
    overflow: visible;
  }

  .log-card-body {
    grid-template-columns: 1fr;
  }

  .log-section {
    max-height: none;
    min-height: 0;
    overflow: visible;
  }
}
</style>
