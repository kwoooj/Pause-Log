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
            :alt="book.title"
            class="book-cover-lg"
          />
          <div v-else class="book-cover-lg book-cover-empty" />
        </div>

        <div class="book-info">
          <h1 class="book-title">{{ book.title }}</h1>
          <p class="book-author muted">{{ book.author }}</p>
          <!--
            도서 상세 진입 시 제목/저자 아래에 전체 페이지 수를 우선 표시한다.
            사용자 보정값이 있으면 userBook.effectiveTotalPages를 우선 보여주고,
            없으면 알라딘 원본 book.totalPages를 보여준다.
            내 서재에 등록된 도서(userBook 존재)일 때만 전체 페이지 수 수정 버튼을 활성화한다.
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
            내 서재에 등록된 도서가 READING 상태이면 책 상세에서도 현재 페이지와 진행률을 보여주고
            현재 페이지 수정 버튼을 활성화한다.
            저장은 백엔드 5단계 부분 수정 API에 { currentPage }만 전송한다.
          -->
          <div v-if="userBook?.status === 'READING'" class="detail-progress-box">
            <p class="muted">
              현재 페이지:
              {{ userBook.currentPage ?? 0 }} /
              {{ (userBook.effectiveTotalPages ?? userBook.totalPages ?? book.totalPages ?? 0) > 0
                ? userBook.effectiveTotalPages ?? userBook.totalPages ?? book.totalPages
                : '-' }}쪽
            </p>
            <p v-if="(userBook.effectiveTotalPages ?? userBook.totalPages ?? book.totalPages ?? 0) > 0" class="muted">
              진행률: {{ userBook.progressRate ?? 0 }}%
            </p>
            <button class="btn outline" @click="openEditCurrentPageModal">
              현재 페이지 수정
            </button>
          </div>
                     
          <p class="book-publisher muted">{{ book.publisher }}</p>

          <!-- ② 독서 상태 토글 -->
          <div class="status-toggle">
            <button
              v-for="s in statuses"
              :key="s.value"
              :class="['btn-pill', { active: userBook?.status === s.value }]"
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
            <button class="btn primary" @click="submitCustomTotalPages">저장</button>
          </div>
        </div>
      </div>

      <!--
        책 상세에서 현재 페이지를 수정하는 모달을 추가한다.
        전체 페이지 수 수정 모달과 별개로 showCurrentPageModal을 사용한다.
        입력값은 0 이상의 정수만 허용하고, 유효 전체 페이지 수가 있으면 초과 입력을 막는다.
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
          @click="activeTab = 'myLogs'"
        >
          나의 기록
        </button>
        <button
          :class="['tab-item', { active: activeTab === 'topLogs' }]"
          @click="activeTab = 'topLogs'"
        >
          인기 로그 TOP 5
        </button>
      </div>

      <!-- ⑤ 나의 기록 탭 -->
      <div v-if="activeTab === 'myLogs'">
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
            <span>{{ formatDate(log.createdAt) }}</span>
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
const activeTab = ref('myLogs');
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
 * 책 상세에서 현재 페이지 수정 모달을 제어하기 위한 상태값을 추가한다.
 */
const showCurrentPageModal = ref(false);
const currentPageInput = ref('');
const currentPageError = ref('');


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
  if (logsLoading.value) return;

  logsLoading.value = true;
  try {
    const { data } = await fetchMyBookLogs(isbn.value, page, logsPageSize);

    logs.value = data?.items ?? [];
    logsPage.value = data?.page ?? page;
    logsTotalPages.value = data?.totalPages ?? 0;
  } catch {
    logs.value = [];
    logsPage.value = 1;
    logsTotalPages.value = 0;
  } finally {
    logsLoading.value = false;
  }
};

/*
 * [오류 교정 7번 - 완성 코드: 페이지 번호 목록]
 * 역할: totalPages만큼 1부터 시작하는 페이지 번호 배열을 만들어 버튼 렌더링에 사용한다.
 */
const logPageNumbers = computed(() =>
  Array.from({ length: logsTotalPages.value }, (_, index) => index + 1)
);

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
 * 책 상세의 현재 페이지 수정 버튼을 누르면 기존 currentPage를 입력값으로 채운 뒤 모달을 연다.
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
 * 현재 페이지 저장 시 백엔드 부분 수정 API에 { currentPage }만 전송한다.
 * 저장 성공 후 loadUserBook()을 다시 호출해 currentPage와 progressRate를 갱신한다.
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

const setStatus = async (status) => {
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
    
    if (userBook.value) {
      await updateLibraryBook(userBook.value.userBookId, {
        status,
        currentPage: userBook.value.currentPage ?? 0,
      });
    } else {
      await addBookToLibrary(isbn.value, status);
    }
    await loadUserBook();
  } catch (err) {
    alert(err.response?.data?.message || '상태를 변경하지 못했습니다.');
  }
};

/*
 * 모달 저장 시 입력값을 검증하고 원래 시도했던 상태 변경을 customTotalPages 포함 payload로 재시도한다.
 * 미등록 도서는 먼저 POST /library로 등록한 뒤 loadUserBook으로 userBookId를 확보하고 PUT을 호출한다.
 */
const submitCustomTotalPages = async () => {
  const customTotalPages = validateCustomTotalPages();
  if (customTotalPages == null) return;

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
      currentPage: userBook.value.currentPage ?? 0,
      customTotalPages,
    });
  } else {
    await addBookToLibrary(isbn.value, 'WISH');
    await loadUserBook();
    if (userBook.value) {
      await updateLibraryBook(userBook.value.userBookId, {
        status,
        currentPage: 0,
        customTotalPages,
      });
    }
  }

  showTotalPagesModal.value = false;
  pendingStatus.value = null;
  await loadUserBook();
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

.book-author,
.book-publisher {
  margin: 0;
  font-size: 15px;
}

/*
 * 책 상세의 현재 페이지/진행률 표시 영역 스타일을 추가한다.
 */
.detail-progress-box {
  display: grid;
  gap: 6px;
  margin-top: var(--space-sm);
}

.detail-progress-box p {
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
