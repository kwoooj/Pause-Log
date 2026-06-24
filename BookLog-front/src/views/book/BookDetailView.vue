<template>
  <section class="page">
    <p v-if="loading" class="muted">도서 정보를 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <template v-if="book">
      <!-- ① 도서 정보 -->
      <div class="book-detail-header">
        <div class="book-cover-wrap">
          <img
            v-if="book.coverUrl"
            :src="book.coverUrl"
            :alt="displayTitle"
            class="book-cover-lg"
          />
          <div v-else class="book-cover-lg book-cover-empty" />
        </div>

        <div class="book-info">
          <!--
            [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 편집]
            역할: 내 서재에 등록된 도서는 사용자별 표시 제목을 우선 보여주고, 공용 books.title은 수정하지 않는다.
          -->
          <div class="book-title-row">
            <template v-if="editingTitle">
              <input
                v-model="titleInput"
                class="input title-input"
                type="text"
                maxlength="100"
                placeholder="표시 제목"
              />
              <button class="btn primary" :disabled="titleSaving" @click="saveCustomTitle">
                저장
              </button>
              <button class="btn outline" :disabled="titleSaving" @click="cancelTitleEdit">
                취소
              </button>
            </template>
            <template v-else>
              <h1 class="book-title">{{ displayTitle }}</h1>
              <button
                v-if="userBook"
                class="btn outline title-edit-btn"
                @click="startTitleEdit"
              >
                제목 수정
              </button>
            </template>
          </div>
          <p class="book-author muted">{{ book.author }}</p>
          <!--
            [내서재 고도화 2단계 - 완성 코드: 책 상세 진행률 제거]
            역할: 책 상세에서는 진행률 퍼센트만 숨기고,
            전체 페이지 수 정보와 현재 페이지 수정 흐름은 유지한다.
          -->
          <p class="book-total-pages muted">
            전체 페이지:
            {{ ((userBook?.effectiveTotalPages ?? book.totalPages ?? 0) > 0)
              ? `${userBook?.effectiveTotalPages ?? book.totalPages}쪽`
              : '미확인' }}
          </p>
          <button
            v-if="userBook"
            class="btn outline"
            @click="openEditTotalPagesModal"
          >
            전체 페이지 수 수정
          </button>

          <!--
            [내서재 고도화 2단계 - 완성 코드: 현재 페이지 수정 유지]
            역할: 책 상세에서 현재 페이지는 확인하고 수정할 수 있게 유지하되,
            진행률 퍼센트는 표시하지 않는다.
          -->
          <div v-if="userBook?.status === 'READING'" class="detail-current-page-box">
            <p class="muted">
              현재 페이지:
              {{ userBook.currentPage ?? 0 }} /
              {{ (userBook.effectiveTotalPages ?? userBook.totalPages ?? book.totalPages ?? 0) > 0
                ? userBook.effectiveTotalPages ?? userBook.totalPages ?? book.totalPages
                : '-' }}쪽
            </p>
            <button class="btn outline" @click="openEditCurrentPageModal">
              현재 페이지 수정
            </button>
          </div>

          <p class="book-publisher muted">{{ book.publisher }}</p>

          <!--
            [내서재 고도화 6단계 - 완성 코드: 책 상세 별점 선택]
            역할: 사용자별 별점을 0.5점 단위로 선택하고, 미등록 도서는 먼저 내 서재에 등록한 뒤 별점을 저장한다.
          -->
          <div class="book-rating-control">
            <span class="rating-label">내 별점</span>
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
            <span class="rating-score">{{ ratingText(userBook?.rating) }}</span>
          </div>

          <!-- ② 독서 상태 토글 -->
          <div class="status-toggle">
            <button
              v-for="s in statuses"
              :key="s.value"
              :class="['btn-pill', { active: userBook?.status === s.value }]"
              :disabled="statusSaving"
              @click="setStatus(s.value)"
            >
              {{ s.label }}
            </button>
          </div>

          <!-- ③ 액션 버튼 -->
          <div class="book-actions">
            <router-link :to="`/logs/new?isbn=${isbn}`" class="btn primary">✏️ 로그 작성</router-link>
            <router-link
              v-if="userBook?.status === 'COMPLETED'"
              :to="`/reports/${isbn}`"
              class="btn outline"
            >📋 내 독서 리포트</router-link>
          </div>
        </div>
      </div>

      <!-- ② AI 책소개 + 키워드 태그 -->
      <div v-if="book.shortSummary || book.keyword" class="book-summary-section">
        <p v-if="book.shortSummary" class="book-short-summary">{{ book.shortSummary }}</p>
        <div v-if="book.keyword" class="book-tags">
          <span
            v-for="tag in book.keyword.split(',')"
            :key="tag"
            class="tag-chip"
          ># {{ tag.trim() }}</span>
        </div>
      </div>

      <!--
        [내서재 고도화 1단계 - 완성 코드: 책 소개 표시]
        역할: 백엔드 도서 상세 응답의 description을 일반 텍스트로 보여주고,
        소개가 비어 있으면 사용자에게 대체 문구를 표시한다.
      -->
      <section class="book-description">
        <h2>책 소개</h2>
        <p>{{ bookDescription }}</p>
      </section>

      <!--
        전체 페이지 수가 누락된 도서에서 READING/COMPLETED 상태 변경을 시도하면
        사용자에게 customTotalPages를 입력받는 모달을 이 위치에 추가한다.
        모달은 showTotalPagesModal 상태로 제어하고, 저장 시 pendingStatus를 기준으로
        기존 상태 변경 흐름을 customTotalPages 포함 payload로 재시도한다.
      -->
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

      <!--
        [내서재 고도화 2단계 - 완성 코드: 현재 페이지 수정 모달 유지]
        역할: 책 상세에서 현재 페이지를 수정할 수 있도록 입력 모달을 유지하고,
        저장 시 현재 페이지 값만 부분 수정 API로 전송한다.
      -->
      <div v-if="showCurrentPageModal" class="modal-overlay" @click.self="closeEditCurrentPageModal">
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
            <button class="btn outline" @click="closeEditCurrentPageModal">취소</button>
            <button class="btn primary" @click="submitCurrentPage">저장</button>
          </div>
        </div>
      </div>

      <!-- ④ 탭 바 -->
      <div class="tab-bar">
        <button
          :class="['tab-item', { active: activeTab === 'myLogs' }]"
          @click="setActiveTab('myLogs')"
        >
          나의 기록
        </button>
        <button
          :class="['tab-item', { active: activeTab === 'topLogs' }]"
          @click="setActiveTab('topLogs')"
        >
          인기 로그 TOP 5
        </button>
      </div>

      <!-- ⑤ 나의 기록 탭 -->
      <div v-if="activeTab === 'myLogs'">
        <!--
          [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 버튼 그룹]
          역할: 사용자가 한 가지 정렬 기준을 박스형 버튼으로 선택하면 1페이지부터 다시 조회한다.
        -->
        <div class="sort-box-group" role="radiogroup" aria-label="나의 기록 정렬">
          <button
            v-for="option in myLogSortOptions"
            :key="option.value"
            type="button"
            :class="['sort-box', { active: myLogsSort === option.value }]"
            role="radio"
            :aria-checked="myLogsSort === option.value"
            @click="setMyLogsSort(option.value)"
          >
            {{ option.label }}
          </button>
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
          @click="router.push(`/pauselog/${log.logId}`)"
        >
          <div class="log-card-meta">
            <span>p.{{ log.pageNum }}</span>
            <!--
              [내서재 고도화 4단계 - 완성 코드: 정렬 기준 날짜 표시]
              역할: 나의 기록 정렬 기준인 logDate를 우선 표시하고, 값이 없으면 createdAt으로 대체한다.
            -->
            <span>{{ formatDate(log.logDate || log.createdAt) }}</span>
            <span class="spacer" />
            <!--
              [오류 교정 7번 - 완성 코드: 백엔드 DTO 필드명 적용]
              역할: PauseLogDto.Response의 likes, commentsCount 이름에 맞춰 카운트를 표시한다.
            -->
            <span>♥ {{ log.likes ?? 0 }}</span>
            <span>✉ {{ log.commentsCount ?? 0 }}</span>
          </div>
          <p class="log-card-quote">{{ log.quotedText }}</p>
          <p class="log-card-comment muted">{{ log.comment }}</p>
        </article>
        <!--
          [오류 교정 7번 - 완성 코드: 나의 기록 페이지 버튼]
          역할: 전체 로그 배열을 누적하지 않고, 선택한 페이지의 목록으로 교체 조회한다.
        -->
        <div v-if="logsTotalPages > 1" class="pagination">
          <button
            v-for="pageNumber in logPageNumbers"
            :key="pageNumber"
            :class="['btn', 'outline', { active: logsPage === pageNumber }]"
            :disabled="logsLoading || logsPage === pageNumber"
            @click="loadLogs(pageNumber)"
          >
            {{ pageNumber }}
          </button>
        </div>
      </div>

      <!-- ⑥ 인기 로그 TOP5 탭 -->
      <div v-else-if="activeTab === 'topLogs'">
        <div v-if="topLogs.length === 0" class="empty-state">
          <p>아직 인기 로그가 없습니다.</p>
        </div>
        <article
          v-for="(log, i) in topLogs"
          :key="log.logId"
          class="log-card top-log"
          @click="router.push(`/pauselog/${log.logId}`)"
        >
          <div class="log-card-meta">
            <span class="top-log-number">{{ String(i + 1).padStart(2, '0') }}</span>
            <span>@{{ log.nickname }}</span>
            <span class="spacer" />
            <!--
              [오류 교정 7번 - 완성 코드: 공개 로그 좋아요 필드 호환]
              역할: 백엔드 DTO의 likes를 우선 사용하고, 기존 데이터가 남아 있어도 likeCount로 표시가 가능하게 한다.
            -->
            <!--
              [작업 실행 순서 6.3 - 완성 코드: 공개 인기 로그 표시 필드명 정리]
              역할: PauseLogDto.Response의 좋아요 수 기준 필드가 likes로 확정되었으므로
              공개 인기 로그 화면도 임시 호환 필드 likeCount 없이 likes만 읽고,
              나의 기록 탭과 동일하게 commentsCount로 댓글 수도 함께 표시한다.
              적용 코드:
              <span>♥ {{ log.likes ?? 0 }}</span>
              <span>✉ {{ log.commentsCount ?? 0 }}</span>
            -->
            <span>♥ {{ log.likes ?? 0 }}</span>
            <span>✉ {{ log.commentsCount ?? 0 }}</span>
          </div>
          <p class="log-card-quote">{{ log.quotedText }}</p>
          <p class="log-card-comment muted">{{ log.comment }}</p>
        </article>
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

/*
 * [내서재 고도화 3단계 - 완성 코드: 탭 query 허용값]
 * 역할: URL query로 복원 가능한 탭 값을 myLogs와 topLogs로 제한하고, 잘못된 값은 나의 기록 탭으로 보정한다.
 */
const allowedTabs = ['myLogs', 'topLogs'];
const normalizeTab = (tab) => (
  typeof tab === 'string' && allowedTabs.includes(tab) ? tab : 'myLogs'
);
const activeTab = ref(normalizeTab(route.query.tab));
const logs = ref([]);
const topLogs = ref([]);
/*
 * [오류 교정 7번 - 완성 코드: 책 상세 나의 기록 페이지 상태]
 * 역할: 백엔드 PageResponse의 page, totalPages를 화면 상태로 보관해 페이지 버튼을 만든다.
 */
const logsPage = ref(1);
const logsTotalPages = ref(0);
const logsLoading = ref(false);
const logsPageSize = 10;
/*
 * [통합 검증 - 완성 코드: 나의 기록 최신 요청 보호]
 * 역할: 정렬 변경과 페이지 조회가 빠르게 겹쳐도 마지막 요청 결과만 화면에 반영한다.
 */
const logsRequestSeq = ref(0);

/*
 * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 상태]
 * 역할: 프런트와 백엔드가 공유하는 정렬 값을 제한하고, query sort 값이 잘못되면 최신순으로 보정한다.
 */
const myLogSortOptions = [
  { value: 'date_desc', label: '최신순' },
  { value: 'date_asc', label: '오래된순' },
  { value: 'page_asc', label: '페이지 낮은순' },
  { value: 'page_desc', label: '페이지 높은순' },
  { value: 'likes', label: '좋아요순' },
  { value: 'comments', label: '댓글순' },
];
const allowedMyLogSorts = myLogSortOptions.map((option) => option.value);
const normalizeMyLogsSort = (sort) => (
  typeof sort === 'string' && allowedMyLogSorts.includes(sort) ? sort : 'date_desc'
);
const myLogsSort = ref(normalizeMyLogsSort(route.query.sort));

/*
 * 페이지 수 누락 입력 모달을 위한 상태값을 추가한다.
 */
const showTotalPagesModal = ref(false);
const pendingStatus = ref(null);
const customTotalPagesInput = ref('');
const customTotalPagesError = ref('');

/*
 * 같은 모달을 "상태 변경 중 페이지 수 최초 입력"과 "등록 도서의 전체 페이지 수 재수정"에 함께 쓰려면
 * 모달 모드를 구분하는 상태값을 추가한다.
 */
const totalPagesModalMode = ref('status'); // 'status' | 'edit'

/*
 * [내서재 고도화 2단계 - 완성 코드: 현재 페이지 수정 상태 유지]
 * 역할: 책 상세에서 현재 페이지 수정 모달의 열림 상태, 입력값, 검증 메시지를 관리한다.
 */
const showCurrentPageModal = ref(false);
const currentPageInput = ref('');
const currentPageError = ref('');

/*
 * [내서재 고도화 5단계 - 완성 코드: 상태 변경 중복 클릭 방지]
 * 역할: 상태 변경 API가 진행 중일 때 상태 버튼과 상태 변경 모달 저장 버튼의 중복 실행을 막는다.
 */
const statusSaving = ref(false);
/*
 * [내서재 고도화 6단계 - 완성 코드: 별점 저장 상태]
 * 역할: 별점 저장 API가 진행 중일 때 중복 클릭을 막는다.
 */
const ratingSaving = ref(false);
/*
 * [내서재 고도화 7단계 - 완성 코드: 표시 제목 편집 상태]
 * 역할: 사용자별 표시 제목 입력값과 저장 중 상태를 관리한다.
 */
const editingTitle = ref(false);
const titleInput = ref('');
const titleSaving = ref(false);

const statuses = [
  { value: 'WISH',      label: '읽고 싶어요' },
  { value: 'READING',   label: '읽는 중' },
  { value: 'COMPLETED', label: '다 읽었어요' },
];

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

/*
 * [오류 교정 7번 - 완성 코드: 나의 기록 전용 조회]
 * 역할: 공개 로그 API가 아니라 내 책별 로그 API를 호출하고,
 * 기존 배열 뒤에 붙이지 않고 현재 페이지 목록으로 교체한다.
 */
const loadLogs = async (page = 1) => {
  const requestSeq = logsRequestSeq.value + 1;
  logsRequestSeq.value = requestSeq;

  logsLoading.value = true;
  try {
    const { data } = await fetchMyBookLogs(
      isbn.value,
      page,
      logsPageSize,
      myLogsSort.value
    );

    if (requestSeq !== logsRequestSeq.value) return;

    logs.value = data?.items ?? [];
    logsPage.value = data?.page ?? page;
    logsTotalPages.value = data?.totalPages ?? 0;
  } catch {
    if (requestSeq !== logsRequestSeq.value) return;

    logs.value = [];
    logsPage.value = 1;
    logsTotalPages.value = 0;
  } finally {
    if (requestSeq === logsRequestSeq.value) {
      logsLoading.value = false;
    }
  }
};

/*
 * [오류 교정 7번 - 완성 코드: 페이지 번호 목록]
 * 역할: totalPages만큼 1부터 시작하는 페이지 번호 배열을 만들어 버튼 렌더링에 사용한다.
 */
const logPageNumbers = computed(() =>
  Array.from({ length: logsTotalPages.value }, (_, index) => index + 1)
);

/*
 * [내서재 고도화 3단계 - 완성 코드: 탭 query 동기화]
 * 역할: 탭 버튼 클릭 시 URL query의 tab 값을 갱신해 로그 상세 이동 후 뒤로가기에서도 기존 탭을 복원한다.
 */
const setActiveTab = (tab) => {
  const nextTab = normalizeTab(tab);

  activeTab.value = nextTab;
  if (route.query.tab === nextTab) return;

  router.replace({
    query: {
      ...route.query,
      tab: nextTab,
    },
  });
};

/*
 * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 변경]
 * 역할: 정렬 버튼 클릭 시 선택 값을 query에 저장하고, 나의 기록 목록을 1페이지부터 다시 조회한다.
 */
const setMyLogsSort = (sort) => {
  const nextSort = normalizeMyLogsSort(sort);

  if (myLogsSort.value === nextSort && route.query.sort === nextSort) return;

  myLogsSort.value = nextSort;
  router.replace({
    query: {
      ...route.query,
      sort: nextSort,
    },
  });
  loadLogs(1);
};

/*
 * [내서재 고도화 1단계 - 완성 코드: 책 소개 표시 문구 계산]
 * 역할: description 앞뒤 공백을 정리하고, 값이 없을 때 책 상세 화면의 대체 문구를 반환한다.
 */
const bookDescription = computed(() => {
  const description = book.value?.description?.trim();
  return description || '등록된 책 소개가 없습니다.';
});

/*
 * [내서재 고도화 7단계 - 완성 코드: 표시 제목 우선순위]
 * 역할: 사용자별 customTitle이 있으면 공용 도서 제목보다 우선 보여준다.
 */
const displayTitle = computed(() => userBook.value?.customTitle || book.value?.title || '');

/*
 * [내서재 고도화 7단계 - 완성 코드: 표시 제목 저장]
 * 역할: 내 서재에 등록된 도서의 customTitle만 부분 수정하고, 저장 후 서버 값을 다시 반영한다.
 */
const startTitleEdit = () => {
  if (!userBook.value) return;
  titleInput.value = displayTitle.value;
  editingTitle.value = true;
};

const cancelTitleEdit = () => {
  editingTitle.value = false;
  titleInput.value = '';
};

const saveCustomTitle = async () => {
  if (!userBook.value || titleSaving.value) return;

  const customTitle = titleInput.value.trim();
  if (!customTitle) {
    alert('표시 제목은 빈 값으로 저장할 수 없습니다.');
    return;
  }

  titleSaving.value = true;
  try {
    await updateLibraryBook(userBook.value.userBookId, { customTitle });
    editingTitle.value = false;
    titleInput.value = '';
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || '표시 제목을 저장하지 못했습니다.');
  } finally {
    titleSaving.value = false;
  }
};

/*
 * [내서재 고도화 6단계 - 완성 코드: 별점 표시 계산]
 * 역할: 백엔드의 1~10 정수 별점 값을 화면용 0.5~5.0 텍스트와 별 채움 너비로 변환한다.
 */
const ratingFillWidth = (rating) => (rating ?? 0) * 10;

const ratingText = (rating) => {
  if (!rating) return '미평가';
  return `${(rating / 2).toFixed(1)}점`;
};

/*
 * [내서재 고도화 6단계 - 완성 코드: 별점 저장]
 * 역할: 미등록 도서는 먼저 WISH 상태로 내 서재에 등록하고, 확보한 userBookId로 별점만 부분 수정한다.
 */
const saveRating = async (rating) => {
  if (ratingSaving.value) return;

  ratingSaving.value = true;
  try {
    if (!userBook.value) {
      await addBookToLibrary(isbn.value, 'WISH');
      await loadUserBook();
    }

    if (!userBook.value) {
      throw new Error('내 서재 등록 후 별점을 저장할 수 없습니다.');
    }

    await updateLibraryBook(userBook.value.userBookId, { rating });
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || err.message || '별점을 저장하지 못했습니다.');
  } finally {
    ratingSaving.value = false;
  }
};

/*
 * [내서재 고도화 6단계 - 완성 코드: 0.5 단위 별점 선택]
 * 역할: 별 5개 영역을 10개 구간으로 나누어 클릭 위치를 1~10 정수 별점으로 변환한다.
 */
const handleRatingClick = (event) => {
  const rect = event.currentTarget.getBoundingClientRect();
  const ratio = Math.min(Math.max((event.clientX - rect.left) / rect.width, 0), 1);
  const rating = Math.min(Math.max(Math.ceil(ratio * 10), 1), 10);
  saveRating(rating);
};

const adjustRating = (step) => {
  const currentRating = userBook.value?.rating ?? 0;
  const nextRating = Math.min(Math.max(currentRating + step, 1), 10);
  saveRating(nextRating);
};

const loadTopLogs = async () => {
  try {
    // /logs/top 엔드포인트 없음 → 전체 로그 가져와서 좋아요 순 상위 5개
    const { data } = await fetchBookLogs(isbn.value, 1, 100);
    const all = Array.isArray(data) ? data : (data?.content ?? []);
    /*
     * [작업 실행 순서 6.3 - 완성 코드: 공개 인기 로그 정렬 필드명 정리]
     * 역할: 공개 로그 조회 응답의 좋아요 수 기준 필드가 likes로 확정되었으므로
     * 인기 로그 정렬도 임시 호환 필드 likeCount 없이 likes만 기준으로 계산한다.
     * 적용 코드:
     * topLogs.value = [...all]
     *   .sort((a, b) => (b.likes ?? 0) - (a.likes ?? 0))
     *   .slice(0, 5);
     */
    topLogs.value = [...all]
      .sort((a, b) => (b.likes ?? 0) - (a.likes ?? 0))
      .slice(0, 5);
  } catch {
    topLogs.value = [];
  }
};

/*
 * 전체 페이지 수 누락 여부를 함수로 분리한다.
 * 판단 기준은 백엔드 응답의 effectiveTotalPages를 우선 사용하고,
 * 없으면 totalPages, 마지막으로 book.totalPages를 사용한다.
 */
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

/*
 * 내 서재에 등록된 도서에서 전체 페이지 수 수정 버튼을 누르면 기존 값을 입력창에 채우고 모달을 연다.
 * 상태 변경 흐름과 충돌하지 않도록 pendingStatus는 비운다.
 */
const openEditTotalPagesModal = () => {
  if (!userBook.value) return;
  totalPagesModalMode.value = 'edit';
  pendingStatus.value = null;
  customTotalPagesInput.value = String(
    userBook.value.customTotalPages
      ?? userBook.value.effectiveTotalPages
      ?? book.value?.totalPages
      ?? ''
  );
  customTotalPagesError.value = '';
  showTotalPagesModal.value = true;
};

/*
 * [내서재 고도화 2단계 - 완성 코드: 현재 페이지 수정 모달 열기]
 * 역할: 책 상세의 현재 페이지 수정 버튼을 누르면 기존 currentPage를 입력값으로 채운 뒤 모달을 연다.
 */
const openEditCurrentPageModal = () => {
  if (!userBook.value) return;
  currentPageInput.value = String(userBook.value.currentPage ?? 0);
  currentPageError.value = '';
  showCurrentPageModal.value = true;
};

const closeEditCurrentPageModal = () => {
  showCurrentPageModal.value = false;
  currentPageInput.value = '';
  currentPageError.value = '';
};

/*
 * [내서재 고도화 2단계 - 완성 코드: 현재 페이지 저장]
 * 역할: 현재 페이지 입력값을 검증한 뒤 백엔드 부분 수정 API에 { currentPage }만 전송하고,
 * 저장 성공 후 서버 기준 userBook 정보를 다시 불러온다.
 */
const submitCurrentPage = async () => {
  if (!userBook.value) return;

  const parsed = Number(currentPageInput.value);
  const effectiveTotalPages =
    userBook.value.effectiveTotalPages
    ?? userBook.value.totalPages
    ?? book.value?.totalPages
    ?? 0;

  if (!Number.isInteger(parsed) || parsed < 0) {
    currentPageError.value = '현재 페이지는 0 이상의 정수만 입력할 수 있습니다.';
    return;
  }
  if (effectiveTotalPages > 0 && parsed > effectiveTotalPages) {
    currentPageError.value = `현재 페이지는 전체 페이지 수(${effectiveTotalPages}쪽)를 초과할 수 없습니다.`;
    return;
  }

  await updateLibraryBook(userBook.value.userBookId, { currentPage: parsed });
  closeEditCurrentPageModal();
  await loadUserBook();
};

/*
 * [내서재 고도화 5단계 - 완성 코드: 상태만 부분 수정]
 * 역할: 등록 도서는 { status }만 전송해 기존 currentPage 때문에 완독 해제가 다시 COMPLETED로 덮이는 문제를 막고,
 * 미등록 도서는 먼저 내 서재에 등록한 뒤 서버 상태를 다시 조회한다.
 */
const setStatus = async (status) => {
  if (statusSaving.value) return;

  try {
    /*
     * status가 READING 또는 COMPLETED이고 전체 페이지 수가 없으면 바로 API를 호출하지 않고
     * pendingStatus를 저장한 뒤 전체 페이지 수 입력 모달을 연다.
     */
    if ((status === 'READING' || status === 'COMPLETED') && hasMissingTotalPages(userBook.value ?? book.value)) {
      pendingStatus.value = status;
      /*
       * 상태 변경 때문에 모달을 여는 경우에는 totalPagesModalMode를 'status'로 설정한다.
       */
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

/*
 * 모달 저장 시 입력값을 검증하고 원래 시도했던 상태 변경을 customTotalPages 포함 payload로 재시도한다.
 * 미등록 도서는 먼저 POST /library로 등록한 뒤 loadUserBook으로 userBookId를 확보하고 PUT을 호출한다.
 */
const submitCustomTotalPages = async () => {
  if (statusSaving.value) return;

  const customTotalPages = validateCustomTotalPages();
  if (customTotalPages == null) return;

  statusSaving.value = true;
  try {
    /*
     * 모달 모드가 'edit'이면 상태 변경 없이 customTotalPages만 부분 수정한다.
     * 백엔드 5단계에서 부분 수정이 가능하므로 currentPage/status를 함께 보낼 필요가 없다.
     */
    if (totalPagesModalMode.value === 'edit') {
      await updateLibraryBook(userBook.value.userBookId, { customTotalPages });
      showTotalPagesModal.value = false;
      await loadUserBook();
      return;
    }

    const status = pendingStatus.value;
    if (userBook.value) {
      await updateLibraryBook(userBook.value.userBookId, {
        status,
        customTotalPages,
      });
    } else {
      await addBookToLibrary(isbn.value, 'WISH');
      await loadUserBook();
      if (userBook.value) {
        await updateLibraryBook(userBook.value.userBookId, {
          status,
          customTotalPages,
        });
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

/*
 * [작업 실행 순서 6.3 - 완성 코드: 로그 카운트 최신화]
 * 역할: 나의 기록과 인기 로그 TOP5의 좋아요 수·댓글 수는 백엔드 집계값을 다시 조회해야 최신화된다.
 * 로그 상세 화면에서 좋아요/댓글 작성·삭제 후 책 상세로 돌아오거나 브라우저 포커스가 복귀했을 때
 * 현재 페이지의 나의 기록과 TOP5 목록을 함께 새로 불러와 두 탭의 카운트를 최신 상태로 맞춘다.
 * 적용 코드:
 * import { onBeforeUnmount, onMounted, ref, computed, watch } from 'vue';
 */
const refreshLogCounts = () =>
  Promise.allSettled([
    loadLogs(logsPage.value),
    loadTopLogs(),
  ]);

watch(activeTab, () => {
  refreshLogCounts();
});

/*
 * [내서재 고도화 3단계 - 완성 코드: 뒤로가기 탭 복원]
 * 역할: 브라우저 뒤로가기나 직접 URL 진입으로 route.query.tab이 바뀌면 화면의 활성 탭도 같은 값으로 맞춘다.
 */
watch(
  () => route.query.tab,
  (tab) => {
    const nextTab = normalizeTab(tab);
    if (activeTab.value !== nextTab) {
      activeTab.value = nextTab;
    }
  }
);

/*
 * [내서재 고도화 4단계 - 완성 코드: 정렬 query 복원]
 * 역할: 브라우저 뒤로가기나 직접 URL 진입으로 sort query가 바뀌면 선택된 정렬과 목록을 함께 복원한다.
 */
watch(
  () => route.query.sort,
  (sort) => {
    const nextSort = normalizeMyLogsSort(sort);
    if (myLogsSort.value === nextSort) return;

    myLogsSort.value = nextSort;
    if (activeTab.value === 'myLogs') {
      loadLogs(1);
    }
  }
);

const handleWindowFocus = () => {
  refreshLogCounts();
};

onMounted(async () => {
  await loadBook();
  await Promise.allSettled([loadUserBook(), refreshLogCounts()]);
  window.addEventListener('focus', handleWindowFocus);
});

onBeforeUnmount(() => {
  window.removeEventListener('focus', handleWindowFocus);
});

</script>

<style scoped>
/* ── 도서 정보 헤더 ──────────────────────────────────────────────── */
.book-detail-header {
  display: grid;
  grid-template-columns: 180px 1fr;
  gap: var(--space-xl);
  margin-bottom: var(--space-xl);
}

.book-cover-lg {
  width: 180px;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-md);
  background: var(--color-muted);
  display: block;
}

.book-cover-empty {
  width: 180px;
  aspect-ratio: 2 / 3;
  border-radius: var(--radius-md);
  background: var(--color-muted);
}

.book-info {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

.book-title {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.3;
  margin: 0;
}

/*
 * [내서재 고도화 7단계 - 완성 코드: 표시 제목 편집 스타일]
 * 역할: 책 제목과 제목 수정 버튼, 입력 상태를 한 줄 안에서 자연스럽게 정렬한다.
 */
.book-title-row {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  flex-wrap: wrap;
}

.title-input {
  max-width: 420px;
}

.title-edit-btn {
  min-height: 32px;
  padding: 4px 10px;
  font-size: 13px;
}

.book-author,
.book-publisher {
  margin: 0;
  font-size: 15px;
}

/*
 * [내서재 고도화 1단계 - 완성 코드: 책 소개 영역 스타일]
 * 역할: 긴 책 소개도 읽기 좋은 폭과 줄 간격으로 표시하고, 텍스트 줄바꿈을 자연스럽게 유지한다.
 */
.book-description {
  margin-bottom: var(--space-xl);
  max-width: 760px;
}

.book-description h2 {
  margin: 0 0 var(--space-sm);
  font-size: 18px;
  font-weight: 700;
}

.book-description p {
  margin: 0;
  color: var(--color-text-main);
  font-size: 15px;
  line-height: 1.8;
  white-space: pre-line;
  overflow-wrap: anywhere;
}

/*
 * [내서재 고도화 2단계 - 완성 코드: 현재 페이지 수정 영역 스타일]
 * 역할: 책 상세에서 현재 페이지 확인과 수정 버튼을 묶어 보여주되, 진행률 퍼센트는 표시하지 않는다.
 */
.detail-current-page-box {
  display: grid;
  gap: 6px;
  margin-top: var(--space-sm);
}

.detail-current-page-box p {
  margin: 0;
  font-size: 14px;
}

/* ── AI 책소개 + 키워드 태그 ────────────────────────────────────── */
.book-summary-section {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
  padding: var(--space-lg);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  margin-bottom: var(--space-lg);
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
  gap: var(--space-xs, 6px);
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

/* ── 독서 상태 토글 ──────────────────────────────────────────────── */
.status-toggle {
  display: flex;
  gap: var(--space-sm);
  flex-wrap: wrap;
  margin-top: var(--space-sm);
}

/* ── 액션 버튼 ───────────────────────────────────────────────────── */
.book-actions {
  display: flex;
  gap: var(--space-sm);
  flex-wrap: wrap;
  margin-top: var(--space-sm);
}

/*
 * [내서재 고도화 6단계 - 완성 코드: 책 상세 별점 UI 스타일]
 * 역할: 회색 별 5개 위에 노란색 별 5개를 겹쳐 0.5점 단위 채움 상태를 보여준다.
 */
.book-rating-control {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  flex-wrap: wrap;
  margin-top: var(--space-sm);
}

.rating-label,
.rating-score {
  font-size: 14px;
  color: var(--color-text-sub);
}

.rating-picker {
  position: relative;
  display: inline-block;
  line-height: 1;
  font-size: 22px;
  letter-spacing: 0;
  cursor: pointer;
  user-select: none;
}

.rating-picker:focus-visible {
  outline: 2px solid var(--color-primary);
  outline-offset: 3px;
}

.stars-base {
  color: #d1d5db;
}

.stars-fill {
  position: absolute;
  inset: 0 auto 0 0;
  overflow: hidden;
  white-space: nowrap;
  color: #f5b301;
  pointer-events: none;
}

/*
 * [내서재 고도화 4단계 - 완성 코드: 나의 기록 정렬 버튼 스타일]
 * 역할: 정렬 방식을 박스형 버튼 그룹으로 보여주고, 선택된 기준만 활성 상태로 표시한다.
 */
.sort-box-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-sm);
  margin-bottom: var(--space-md);
}

.sort-box {
  min-height: 36px;
  padding: 0 var(--space-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
  color: var(--color-text-main);
  font-size: 14px;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s, color 0.15s;
}

.sort-box:hover,
.sort-box.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: white;
}

/* ── 로그 카드 (2열 레이아웃) ────────────────────────────────────── */
.log-card {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-lg);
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
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  font-size: 13px;
  color: var(--color-text-sub);
  padding-bottom: var(--space-sm);
  border-bottom: 1px solid var(--color-border);
}

.spacer {
  flex: 1;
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

/* ── TOP5 번호형 ─────────────────────────────────────────────────── */
.top-log-number {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-disabled);
  min-width: 32px;
  flex-shrink: 0;
}

/*
 * [오류 교정 7번 - 완성 코드: 나의 기록 페이지 버튼 스타일]
 * 역할: 백엔드 totalPages 기준으로 생성된 페이지 버튼을 가운데 정렬하고 현재 페이지를 표시한다.
 */
.pagination {
  display: flex;
  gap: var(--space-sm);
  justify-content: center;
  margin-top: var(--space-lg);
  flex-wrap: wrap;
}

.pagination .active {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 720px) {
  .book-detail-header {
    grid-template-columns: 1fr;
  }

  .book-cover-lg,
  .book-cover-empty {
    width: 140px;
  }

  .log-card {
    grid-template-columns: 1fr;
  }
}
</style>
