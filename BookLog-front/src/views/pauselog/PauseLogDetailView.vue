<template>
  <section class="page detail-page">
    <p v-if="loading" class="muted">기록을 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <template v-if="log">
      <!-- 로그 상세 화면에서 현재 기록이 속한 책 정보를 항상 같은 형식으로 보여준다. -->
      <section class="book-summary-section">
        <button type="button" class="book-summary-card" @click="goBookDetail">
          <img
            v-if="book?.coverUrl"
            :src="book.coverUrl"
            alt=""
            class="book-summary-cover"
          />
          <div v-else class="book-summary-cover empty-cover">
            표지
          </div>
          <div class="book-summary-info">
            <span class="editable-label">기록한 책</span>
            <strong>{{ book?.title ?? log.bookTitle ?? '제목 정보 없음' }}</strong>
            <span class="muted">{{ book?.author ?? log.author ?? '저자 정보 없음' }}</span>
            <span v-if="book?.publisher" class="muted">{{ book.publisher }}</span>
          </div>
        </button>
      </section>

      <!-- ① 메인 로그 카드 -->
      <div class="log-main-card">
        <div class="log-main-head">
          <div class="log-meta">
            <span class="log-nickname">{{ log.nickname ?? log.userId }}</span>
            <span class="meta-sep">·</span>
            <span class="muted">p.{{ log.pageNum }}</span>
            <span class="meta-sep">·</span>
            <span class="muted">{{ formatDate(log.logDate ?? log.createdAt) }}</span>
          </div>
          <button
            :class="['btn-like', { liked: isLiked }]"
            :disabled="liking"
            @click="likeLog"
          >
            {{ isLiked ? '♥' : '♡' }} {{ likeCount }}
          </button>
          <!-- 삭제 버튼 추가 -->
          <button
            v-if="isOwner && !editingLog"
            class="btn outline small"
            type="button"
            @click="startEditLog"
          >
            수정
          </button>
          <button
            v-if="isOwner"
            class="btn outline small danger"
            type="button"
            :disabled="deletingLog"
            @click="deleteCurrentLog"
          >
            삭제
          </button>
          
        </div>

        <div v-if="!editingLog" class="log-display">
          <div class="editable-section">
            <span class="editable-label">인용구</span>
            <blockquote class="log-quote">{{ log.quotedText }}</blockquote>
          </div>

          <div class="editable-section">
            <span class="editable-label">코멘트</span>
            <p class="log-comment">{{ log.comment }}</p>
          </div>
        </div>

        <form v-else class="edit-box log-edit-form" @submit.prevent="saveLog">
          <div class="edit-grid">
            <label class="edit-field">
              <span class="editable-label">페이지</span>
              <input
                v-model.number="editForm.pageNum"
                class="input"
                type="number"
                min="1"
              />
            </label>
            <label class="edit-field">
              <span class="editable-label">날짜</span>
              <input
                v-model="editForm.logDate"
                class="input"
                type="date"
              />
            </label>
          </div>

          <label class="edit-field">
            <span class="editable-label">인용구</span>
            <textarea v-model="editForm.quotedText" class="input edit-textarea" rows="4" />
          </label>

          <label class="edit-field">
            <span class="editable-label">코멘트</span>
            <textarea v-model="editForm.comment" class="input edit-textarea" rows="5" />
          </label>

          <p v-if="logEditError" class="error">{{ logEditError }}</p>
          <div class="edit-actions">
            <button class="btn outline small" type="button" @click="cancelEditLog">취소</button>
            <button
              class="btn primary small"
              type="submit"
              :disabled="savingLog"
            >
              {{ savingLog ? '저장 중...' : '저장' }}
            </button>
          </div>
        </form>
      </div>

      <div class="new-log-actions">
        <button type="button" class="btn primary" @click="writeAnotherLog">
          새 로그 작성
        </button>
      </div>

      <!-- ② 댓글 토글 버튼 -->
      <div class="comment-toggle-wrap">
        <button class="btn outline" @click="showComments = !showComments">
          💬 댓글 {{ commentCount }}개 {{ showComments ? '접기' : '보기' }}
        </button>
      </div>

      <!-- ③ 댓글 섹션 -->
      <div v-show="showComments" class="comment-section">
        <form class="comment-form" @submit.prevent="submitComment">
          <input
            v-model="newComment"
            class="input"
            placeholder="댓글을 입력하세요"
          />
          <button class="btn primary" type="submit">등록</button>
        </form>

        <div v-if="comments.length === 0" class="empty-state" style="padding:var(--space-md) 0">
          <p>아직 댓글이 없습니다.</p>
        </div>
        <div
          v-for="item in comments"
          :key="item.commentId"
          class="comment-item"
        >
 
          <!--
            [작업 실행 순서 6.5 - 완성 코드: 내 댓글 수정/삭제 UI]
            역할: 댓글 작성자 본인에게만 수정, 삭제 버튼을 보여주고 댓글 ID 기준으로 편집 입력창을 연다.
            기능: 수정 중인 댓글은 textarea와 저장/취소 버튼으로 바꾸고, 저장 중에는 중복 클릭을 막는다.
            적용 코드:
          -->
          <div class="comment-header">
            <strong class="comment-author">{{ item.nickname ?? item.userId }}</strong>
            <span class="muted comment-date">{{ formatDate(item.createdAt) }}</span>
            <div v-if="isMyComment(item)" class="comment-actions">
              <button
                v-if="editingCommentId !== item.commentId"
                class="btn outline small"
                type="button"
                @click="startEditCommentItem(item)"
              >
                수정
              </button>
              <button
                class="btn outline small danger"
                type="button"
                @click="removeComment(item.commentId)"
              >
                삭제
              </button>
            </div>
          </div>
          <div v-if="editingCommentId === item.commentId" class="edit-box comment-edit-box">
            <textarea v-model="editedCommentContent" class="input edit-textarea" rows="3" />
            <div class="edit-actions">
              <button class="btn outline small" type="button" @click="cancelEditCommentItem">취소</button>
              <button
                class="btn primary small"
                type="button"
                :disabled="savingCommentId === item.commentId"
                @click="saveEditedComment(item.commentId)"
              >
                저장
              </button>
            </div>
          </div>
          <p v-else class="comment-content">{{ item.content }}</p>
        </div>
      </div>

      <!-- 기존 ai-section을 제거하고 다음 컴포넌트 호출로 교체한다. -->
      <!-- ④ 유사 로그 기록 섹션 -->
      <MatchedLogsSection
        v-if="isOwner"
        :matches="matches"
        :loading="matchesLoading"
        :error="matchesError"
        @retry="loadMatches"
        @select="(matchedLogId) => router.push(`/pauselog/${matchedLogId}`)"
      />

    </template>
  </section>
</template>

<script setup>
// import에서 onMounted를 제거하고 watch를 추가한다.
import { computed, reactive, ref, watch } from 'vue';

import { useRoute, useRouter } from 'vue-router';

import { getBookDetail } from '../../api/book';
import { addComment, deleteComment as deleteCommentApi, deleteLog, fetchAiMatches, fetchComments, fetchLogDetail, toggleLogLike, updateComment, updateLog } from '../../api/pauselog';
/*
 * [작업 실행 순서 6.5 - 완성 코드: 댓글 수정/삭제 API import]
 * 역할: 로그 상세 화면에서 댓글 수정 PUT API와 기존 댓글 삭제 DELETE API를 사용할 수 있게 가져온다.
 * 기능: deleteLog와 이름이 겹치지 않도록 댓글 삭제 함수는 deleteCommentApi 별칭으로 구분한다.
 * 적용 코드:
 * import {
 *   addComment,
 *   deleteComment as deleteCommentApi,
 *   deleteLog,
 *   fetchAiMatches,
 *   fetchComments,
 *   fetchLogDetail,
 *   toggleLogLike,
 *   updateComment,
 *   updateLog,
 * } from '../../api/pauselog';
 */

import { useAuthStore } from '../../stores/auth';

// 실제 적용 시 매칭 렌더링 책임을 분리하기 위해 아래 import를 추가한다.
import MatchedLogsSection from '../../components/pauselog/MatchedLogsSection.vue';

const route = useRoute();

const router = useRouter();

const authStore = useAuthStore();

const logId = () => route.params.logId;

const log = ref(null);
const comments = ref([]);
const matches = ref([]);
const book = ref(null);

// 기존 matches 목록은 유지하고 매칭 전용 로딩·오류 상태를 추가한다.
const matchesLoading = ref(false);
const matchesError = ref('');

const newComment = ref('');
/*
 * [작업 실행 순서 6.5 - 완성 코드: 댓글 수정 상태]
 * 역할: 로그 본문 코멘트 수정 상태와 분리해, 댓글 ID 기준으로 현재 수정 중인 댓글을 관리한다.
 * 기능: editedCommentContent는 입력값, savingCommentId는 저장 중인 댓글 ID를 담아 중복 저장을 막는다.
 */
const editingCommentId = ref(null);
const editedCommentContent = ref('');
const savingCommentId = ref(null);

const likeCount = ref(0);
const isLiked = ref(false);
/*
 * 좋아요 요청 진행 여부를 저장해 같은 버튼을 빠르게 여러 번 눌러도 중복 요청이 나가지 않게 한다.
 */
const liking = ref(false);
const loading = ref(false);
const error = ref('');
const showComments = ref(false);

const deletingLog = ref(false);

/*
 * 인용구, 코멘트, 페이지, 날짜를 한 번에 수정하기 위한 통합 편집 상태다.
 */
const editingLog = ref(false);
const savingLog = ref(false);
const logEditError = ref('');
const editForm = reactive({
  quotedText: '',
  comment: '',
  pageNum: null,
  logDate: '',
});

// 로그 상세 요청 경쟁 방지
let detailRequestId = 0;
let matchesRequestId = 0;
let bookRequestId = 0;

const isCurrentLog = (requestedLogId) =>
  String(route.params.logId) === String(requestedLogId);

/*
 * 백엔드 boolean isLiked 필드는 JSON 변환 방식에 따라 isLiked 또는 liked로 내려올 수 있어 둘 다 읽는다.
 */
const resolveLikedState = (source, fallback = false) =>
  source?.isLiked ?? source?.liked ?? fallback;

/*
 * 유사 기록 상태를 비워 타인의 로그나 다른 로그로 이동할 때 이전 매칭 결과가 남지 않게 한다.
 */
const resetMatchesState = () => {
  matchesRequestId += 1;
  matches.value = [];
  matchesLoading.value = false;
  matchesError.value = '';
};

const resetRouteUiState = () => {
  newComment.value = '';
  showComments.value = false;
  book.value = null;
  bookRequestId += 1;
  /*
   * 다른 로그로 이동할 때 이전 로그의 좋아요 요청 상태가 버튼에 남지 않도록 초기화한다.
   */
  liking.value = false;

  /*
   * [작업 실행 순서 6.5 - 완성 코드: 라우트 변경 시 댓글 수정 상태 초기화]
   * 역할: 다른 로그 상세로 이동했을 때 이전 댓글의 편집 상태가 남지 않도록 비운다.
   * 기능: 수정 대상 댓글 ID, 입력값, 저장 중 상태를 모두 초기화한다.
   */
  editingCommentId.value = null;
  editedCommentContent.value = '';
  savingCommentId.value = null;
  
  editingLog.value = false;
  savingLog.value = false;
  logEditError.value = '';
  editForm.quotedText = '';
  editForm.comment = '';
  editForm.pageNum = null;
  editForm.logDate = '';

  resetMatchesState();
};

const commentCount = computed(() => comments.value.length);
/*
 * 작성자 본인일 경우에만 수정 버튼 노룰을 위한 확인
 */
const isOwner = computed(() => log.value?.userId === authStore.user?.userId);
/*
 * [작업 실행 순서 6.5 - 완성 코드: 내 댓글 판별]
 * 역할: 댓글 작성자 본인에게만 수정, 삭제 버튼을 노출하기 위한 기준 함수다.
 * 기능: 댓글 응답의 userId와 로그인 사용자 ID가 같을 때 true를 반환한다.
 */
const isMyComment = (comment) =>
  comment.userId === authStore.user?.userId;

const formatDate = (dateStr) => {
  if (!dateStr) return '';
  // "2026-06-05" 형태(LocalDate)는 UTC로 파싱되면 시간대 차이로 날짜가 밀릴 수 있어 로컬 시간으로 강제
  const d = String(dateStr).includes('T')
    ? new Date(dateStr)
    : new Date(dateStr + 'T00:00:00');
  return d.toLocaleDateString('ko-KR', { year: 'numeric', month: '2-digit', day: '2-digit' });
};

const toDateInputValue = (dateStr) => {
  if (!dateStr) return '';
  return String(dateStr).split('T')[0];
};

/*
 * 작성 완료 화면의 책 정보 카드는 로그 ISBN으로 상세 정보를 조회하되 실패 시 로그 응답의 책 제목/저자를 그대로 사용한다.
 */
const loadBook = async (isbn, requestedLogId) => {
  if (!isbn) return;

  const requestId = ++bookRequestId;

  try {
    const { data } = await getBookDetail(isbn);
    if (requestId !== bookRequestId || !isCurrentLog(requestedLogId)) return;
    book.value = data;
  } catch {
    if (requestId !== bookRequestId || !isCurrentLog(requestedLogId)) return;
    book.value = null;
  }
};

// [3단계 적용 위치: 기존 loadAll 함수 전체]
// 실제 적용 시 기존 loadAll에서 fetchAiMatches와 matchesRes 처리를 제거하고 아래 코드로 교체한다.
const loadAll = async (requestedLogId) => {
  const requestId = ++detailRequestId;

  loading.value = true;
  error.value = '';
  log.value = null;
  comments.value = [];

  const [logRes, commentsRes] = await Promise.allSettled([
    fetchLogDetail(requestedLogId),
    fetchComments(requestedLogId),
  ]);

  if (requestId !== detailRequestId || !isCurrentLog(requestedLogId)) {
    return;
  }

  if (logRes.status === 'fulfilled') {
    log.value = logRes.value.data;
    likeCount.value = log.value.likes ?? 0;
    isLiked.value = resolveLikedState(log.value, false);
    loadBook(log.value.isbn, requestedLogId);
  } else {
    error.value =
      logRes.reason?.response?.data?.message ||
      '기록을 불러오지 못했습니다.';
  }

  if (commentsRes.status === 'fulfilled') {
    comments.value = Array.isArray(commentsRes.value.data)
      ? commentsRes.value.data
      : (commentsRes.value.data?.content ?? []);
  }

  loading.value = false;
};

const loadMatches = async (requestedLogId = logId()) => {
  /*
   * [오류 교정 6번 - 수정 완료 후 재사용할 기존 함수]
   * 역할: 백엔드에서 재계산 및 저장이 끝난 최신 매칭 목록을 조회한다.
   * 이 함수의 현재 실행 코드는 변경하지 않고, 인용구/페이지 수정 성공 후 다시 호출할 예정이다.
   */
  if (!isOwner.value) {
    /*
     * 본인 로그가 아닌 경우 매칭 API를 호출하지 않고 섹션 상태만 비워 403 오류 노출을 피한다.
     */
    resetMatchesState();
    return;
  }

  const requestId = ++matchesRequestId;

  matchesLoading.value = true;
  matchesError.value = '';

  try {
    const { data } = await fetchAiMatches(requestedLogId);

    if (
      requestId !== matchesRequestId ||
      !isCurrentLog(requestedLogId)
    ) {
      return;
    }

    matches.value = Array.isArray(data) ? data : [];
  } catch (requestError) {
    if (
      requestId !== matchesRequestId ||
      !isCurrentLog(requestedLogId)
    ) {
      return;
    }

    matches.value = [];
    matchesError.value =
      requestError.response?.data?.message ||
      '연결된 기록을 불러오지 못했습니다.';
  } finally {
    if (
      requestId === matchesRequestId &&
      isCurrentLog(requestedLogId)
    ) {
      matchesLoading.value = false;
    }
  }
};

// 댓글 등록 (중간에 로그를 옮겨도 수행 중이던 작업이 기존에 요청한 부분으로 넘어가도록)
const submitComment = async () => {
  const content = newComment.value.trim();
  if (!content) return;

  const targetLogId = logId();

  try {
    const { data } = await addComment(targetLogId, content);

    if (!isCurrentLog(targetLogId)) return;

    comments.value.push(data);

    // 요청 이후 사용자가 새 내용을 입력했다면 지우지 않는다.
    if (newComment.value.trim() === content) {
      newComment.value = '';
    }
  } catch (error) {
    if (!isCurrentLog(targetLogId)) return;

    alert(
      error.response?.data?.message ||
      '댓글 등록에 실패했습니다.',
    );
  }
};

/*
 * [작업 실행 순서 6.5 - 완성 코드: 댓글 수정/삭제 핸들러]
 * 역할: 내 댓글을 수정 모드로 전환하고, 저장 성공 시 해당 댓글만 응답 데이터로 교체한다.
 * 기능: 댓글 수정은 comments 배열 길이를 바꾸지 않고 content만 갱신하며, 삭제는 배열에서 제거해 commentCount computed가 즉시 줄어들게 한다.
 */
const startEditCommentItem = (comment) => {
  editingCommentId.value = comment.commentId;
  editedCommentContent.value = comment.content ?? '';
};

const cancelEditCommentItem = () => {
  editingCommentId.value = null;
  editedCommentContent.value = '';
};

const saveEditedComment = async (commentId) => {
  const content = editedCommentContent.value.trim();
  if (!content) {
    alert('댓글 내용은 비워둘 수 없습니다.');
    return;
  }

  const targetLogId = logId();
  savingCommentId.value = commentId;

  try {
    const { data } = await updateComment(targetLogId, commentId, content);

    if (!isCurrentLog(targetLogId)) return;

    comments.value = comments.value.map((item) =>
      item.commentId === data.commentId ? data : item
    );
    cancelEditCommentItem();
  } catch (error) {
    if (!isCurrentLog(targetLogId)) return;

    alert(
      error.response?.data?.message ||
      '댓글 수정에 실패했습니다.',
    );
  } finally {
    if (isCurrentLog(targetLogId)) {
      savingCommentId.value = null;
    }
  }
};

const removeComment = async (commentId) => {
  const confirmed = window.confirm('이 댓글을 삭제할까요?');
  if (!confirmed) return;

  const targetLogId = logId();

  try {
    await deleteCommentApi(targetLogId, commentId);

    if (!isCurrentLog(targetLogId)) return;

    comments.value = comments.value.filter((item) => item.commentId !== commentId);
    if (editingCommentId.value === commentId) {
      cancelEditCommentItem();
    }
  } catch (error) {
    if (!isCurrentLog(targetLogId)) return;

    alert(
      error.response?.data?.message ||
      '댓글 삭제에 실패했습니다.',
    );
  }
};

/*
 * 통합 수정 시작 시 현재 로그 값을 편집 폼에 복사한다.
 */
const startEditLog = () => {
  editForm.quotedText = log.value?.quotedText ?? '';
  editForm.comment = log.value?.comment ?? '';
  editForm.pageNum = log.value?.pageNum ?? null;
  editForm.logDate = toDateInputValue(log.value?.logDate ?? log.value?.createdAt);
  logEditError.value = '';
  editingLog.value = true;
};

const cancelEditLog = () => {
  editingLog.value = false;
  savingLog.value = false;
  logEditError.value = '';
};

/*
 * 인용구·코멘트·페이지·날짜를 한 번의 PUT 요청으로 저장하고 서버의 최종 상태를 다시 조회한다.
 */
const saveLog = async () => {
  if (savingLog.value) return;

  const nextQuotedText = editForm.quotedText.trim();
  const nextComment = editForm.comment.trim();
  const nextPageNum = Number(editForm.pageNum);
  const nextLogDate = editForm.logDate;

  if (!nextQuotedText) {
    logEditError.value = '인용구는 빈 값으로 수정할 수 없습니다.';
    return;
  }
  if (!nextComment) {
    logEditError.value = '코멘트는 빈 값으로 수정할 수 없습니다.';
    return;
  }
  if (!Number.isInteger(nextPageNum) || nextPageNum < 1) {
    logEditError.value = '페이지 번호는 1 이상이어야 합니다.';
    return;
  }
  if (!nextLogDate) {
    logEditError.value = '날짜를 선택해주세요.';
    return;
  }

  const targetLogId = logId();
  const shouldRefreshMatches =
    nextQuotedText !== (log.value?.quotedText ?? '') ||
    nextPageNum !== log.value?.pageNum;

  savingLog.value = true;
  logEditError.value = '';

  try {
    await updateLog(targetLogId, {
      quotedText: nextQuotedText,
      comment: nextComment,
      pageNum: nextPageNum,
      logDate: nextLogDate,
    });

    if (!isCurrentLog(targetLogId)) return;

    await loadAll(targetLogId);
    if (shouldRefreshMatches && isOwner.value) {
      await loadMatches(targetLogId);
    }

    editingLog.value = false;
  } catch (error) {
    if (!isCurrentLog(targetLogId)) return;

    logEditError.value =
      error.response?.data?.message ||
      '로그 수정에 실패했습니다.';
  } finally {
    if (isCurrentLog(targetLogId)) {
      savingLog.value = false;
    }
  }
};

/*
 * 작성 완료 화면에서 책 상세로 이동하거나 같은 ISBN으로 새 로그 작성을 이어간다.
 */
const goBookDetail = () => {
  if (!log.value?.isbn) return;
  router.push({ path: `/book/${log.value.isbn}` });
};

const writeAnotherLog = () => {
  if (!log.value?.isbn) return;
  router.push({ path: '/logs/new', query: { isbn: log.value.isbn } });
};

/*
 * 로그 삭제 핸들러
 */
const deleteCurrentLog = async () => {
  if (!isOwner.value || deletingLog.value) return;

  const confirmed = window.confirm('이 로그를 삭제할까요? 삭제 후 목록에서 보이지 않습니다.');
  if (!confirmed) return;

  deletingLog.value = true;
  try {
    await deleteLog(logId());
    router.push('/pauselog');
  } catch (err) {
    alert(err.response?.data?.message || '로그 삭제에 실패했습니다.');
  } finally {
    deletingLog.value = false;
  }
};

// 좋아요 부분 (중간에 로그를 옮겨도 수행 중이던 작업이 기존에 요청한 부분으로 넘어가도록)
const likeLog = async () => {
  if (liking.value) return;

  const targetLogId = logId();
  liking.value = true;

  try {
    const { data } = await toggleLogLike(targetLogId);

    if (!isCurrentLog(targetLogId)) return;

    likeCount.value =
      data.totalCount ?? likeCount.value;

    // 단순 반전 대신 백엔드가 반환한 최종 상태를 사용한다.
    isLiked.value =
      resolveLikedState(data, isLiked.value);
  } catch (error) {
    if (!isCurrentLog(targetLogId)) return;

    alert(
      error.response?.data?.message ||
      '좋아요 처리에 실패했습니다.',
    );
  } finally {
    if (isCurrentLog(targetLogId)) {
      liking.value = false;
    }
  }
};

// watch를 활성화하고 기존 onMounted(loadAll)은 제거
watch(
  () => route.params.logId,
  async (requestedLogId) => {
    resetRouteUiState();
    await loadAll(requestedLogId);

    if (!isCurrentLog(requestedLogId)) return;

    /*
     * 로그 상세 조회로 작성자 여부가 확정된 뒤, 내 로그일 때만 유사 기록을 조회한다.
     */
    if (isOwner.value) {
      await loadMatches(requestedLogId);
    } else {
      resetMatchesState();
    }
  },
  { immediate: true },
);

</script>

<style scoped>
.detail-page {
  max-width: 720px;
}

.book-summary-section {
  display: grid;
  gap: var(--space-sm);
  margin-bottom: var(--space-md);
}

.book-summary-card {
  display: grid;
  grid-template-columns: 72px 1fr;
  gap: var(--space-md);
  width: 100%;
  padding: var(--space-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  color: inherit;
  text-align: left;
  cursor: pointer;
  box-shadow: var(--shadow-card);
}

.book-summary-card:hover {
  border-color: var(--color-primary);
}

.book-summary-cover {
  width: 72px;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-sm);
  background: var(--color-primary-soft);
}

.empty-cover {
  display: grid;
  place-items: center;
  color: var(--color-text-sub);
  font-size: 12px;
}

.book-summary-info {
  display: grid;
  align-content: center;
  gap: 4px;
  min-width: 0;
}

.book-summary-info strong,
.book-summary-info span {
  min-width: 0;
  overflow-wrap: anywhere;
}

.new-log-actions {
  display: flex;
  justify-content: flex-end;
  margin: calc(var(--space-md) * -0.25) 0 var(--space-md);
}

/* ── ① 메인 로그 카드 ──────────────────────────────────────────────── */
.log-main-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-xl);
  margin-bottom: var(--space-md);
}

.log-main-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-sm);
  flex-wrap: wrap;
  margin-bottom: var(--space-lg);
}

.log-meta {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  flex-wrap: wrap;
  font-size: 14px;
}

.log-nickname {
  font-weight: 600;
  color: var(--color-text-main);
}

.meta-sep {
  color: var(--color-text-disabled);
}

.btn-like {
  background: none;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-pill);
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  color: var(--color-text-sub);
  transition: color 0.15s, border-color 0.15s;
  white-space: nowrap;
}

.btn-like:hover {
  color: #E53935;
  border-color: #E53935;
}

/*
 * 내가 좋아요를 누른 상태는 빨간 배경으로 채워 한눈에 구분되게 한다.
 */
.btn-like.liked {
  color: #FFFFFF;
  border-color: #E53935;
  background: #E53935;
}

/*
 * 좋아요 요청 중에는 버튼이 잠긴 상태임을 시각적으로 보여준다.
 */
.btn-like:disabled {
  cursor: wait;
  opacity: 0.65;
}

/*
 * 삭제 버튼
 */

.danger {
  color: #C62828;
  border-color: #F0B8B8;
}

.danger:hover:not(:disabled) {
  color: #9F1D1D;
  border-color: #C62828;
  background: #FFF3F3;
}

.log-quote {
  margin: 0 0 var(--space-lg);
  padding: var(--space-md) var(--space-lg);
  border-left: 3px solid var(--color-primary);
  background: var(--color-primary-soft);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.7;
  color: var(--color-text-main);
}

.log-comment {
  font-size: 15px;
  line-height: 1.8;
  color: var(--color-text-main);
  margin: 0;
  white-space: pre-wrap;
}

/*
 * PauseLog 업데이트 편집기
 */
.editable-section {
  display: grid;
  gap: var(--space-sm);
  margin-bottom: var(--space-lg);
}

.editable-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}

.editable-label {
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-sub);
}

.edit-box {
  display: grid;
  gap: var(--space-sm);
}

.log-edit-form {
  gap: var(--space-md);
}

.edit-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-sm);
}

.edit-field {
  display: grid;
  gap: var(--space-xs);
}

.edit-textarea {
  width: 100%;
  min-height: 120px;
  resize: vertical;
  line-height: 1.6;
}

.edit-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-sm);
}

/* ── ② 댓글 토글 버튼 ─────────────────────────────────────────────── */
.comment-toggle-wrap {
  margin-bottom: var(--space-md);
}

/* ── ③ 댓글 섹션 ──────────────────────────────────────────────────── */
.comment-section {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-lg) var(--space-xl);
  margin-bottom: var(--space-lg);
}

.comment-form {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: var(--space-sm);
  margin-bottom: var(--space-lg);
}

.comment-item {
  padding: var(--space-md) 0;
  border-top: 1px solid var(--color-border);
}

.comment-header {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: 4px;
}

.comment-author {
  font-size: 14px;
  font-weight: 600;
}

.comment-date {
  font-size: 12px;
}

.comment-content {
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
  color: var(--color-text-main);
}

/*
 * [3단계 적용 위치: 기존 AI 유사기록 전용 스타일]
 * 실제 적용 시 아래 .ai-section, .ai-section-title, .match-* 스타일을 신규 MatchedLogsSection으로 이동한다.
 * 현재 단계에서는 기존 실행 스타일을 유지하기 위해 삭제하지 않는다.
 * 정적 로직 검사 결과: 신규 컴포넌트의 scoped 스타일이 매칭 UI 책임을 독립적으로 담당한다.
 */

/* ── 반응형 ──────────────────────────────────────────────────────── */
@media (max-width: 480px) {
  .book-summary-card {
    grid-template-columns: 56px 1fr;
  }

  .book-summary-cover {
    width: 56px;
  }

  .new-log-actions .btn {
    width: 100%;
    justify-content: center;
  }

  .log-main-card,
  .comment-section {
    padding: var(--space-lg);
  }

  .comment-form {
    grid-template-columns: 1fr;
  }

  .edit-grid {
    grid-template-columns: 1fr;
  }

  .log-main-head {
    align-items: flex-start;
    gap: var(--space-sm);
  }
}
</style>
