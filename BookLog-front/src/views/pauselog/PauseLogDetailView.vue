<template>
  <section class="page detail-page">
    <p v-if="loading" class="muted">기록을 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <template v-if="log">
      <div class="detail-layout">

        <!-- ── 왼쪽: 책 사이드바 (sticky) ─────────────────────────── -->
        <aside class="book-sidebar">
          <button type="button" class="book-card" @click="goBookDetail">
            <span class="book-label">기록한 책</span>
            <img
              v-if="book?.coverUrl"
              :src="book.coverUrl"
              alt=""
              class="book-cover"
            />
            <div v-else class="book-cover empty-cover">표지</div>
            <strong class="book-title-text">{{ book?.title ?? log.bookTitle ?? '제목 정보 없음' }}</strong>
            <span class="muted book-meta-text">{{ book?.author ?? log.author ?? '저자 정보 없음' }}</span>
            <span v-if="book?.publisher" class="muted book-meta-text">{{ book.publisher }}</span>
          </button>
          <button type="button" class="btn primary write-btn" @click="writeAnotherLog">
            <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 20h9"/>
              <path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/>
            </svg>
            새 로그 작성
          </button>
        </aside>

        <!-- ── 오른쪽: 로그 + 독자 섹션 ──────────────────────────── -->
        <div class="right-col" :style="{ '--match-head-sticky-top': `${matchHeadStickyTop}px` }">

          <!-- 로그 카드 (sticky) -->
          <div ref="logMainCardRef" class="log-main-card">

            <!-- 헤더: 메타 + ··· 메뉴 (보기 모드에서만) -->
            <div v-if="!editingLog" class="log-main-head">
              <div class="log-meta">
                <span class="log-nickname">{{ log.nickname ?? log.userId }}</span>
                <div class="log-meta-sub">
                  <span class="muted">p.{{ log.pageNum }}</span>
                  <span class="meta-sep">·</span>
                  <span class="muted">{{ formatDate(log.logDate ?? log.createdAt) }}</span>
                </div>
              </div>
              <div v-if="isOwner" ref="settingsRef" class="settings-wrap">
                <button class="settings-btn" @click="settingsOpen = !settingsOpen">···</button>
                <div v-if="settingsOpen" class="settings-menu">
                  <button class="settings-item" @click="startEditAndClose">수정</button>
                  <button class="settings-item danger" :disabled="deletingLog" @click="deleteAndClose">삭제</button>
                </div>
              </div>
            </div>

            <!-- 로그 표시 모드 -->
            <div v-if="!editingLog" class="log-display">
              <blockquote class="log-quote">"{{ log.quotedText }}"</blockquote>
              <p class="log-comment">{{ log.comment }}</p>
            </div>

            <!-- 로그 편집 폼 -->
            <form v-else class="log-edit-form" @submit.prevent="saveLog">
              <!-- 페이지 · 날짜: 메타 행과 동일한 톤으로 -->
              <div class="edit-meta-row">
                <span class="edit-meta-label">p.</span>
                <input v-model.number="editForm.pageNum" class="edit-meta-input" type="number" min="1" placeholder="페이지" />
                <span class="meta-sep">·</span>
                <input v-model="editForm.logDate" class="edit-meta-input edit-meta-date" type="date" />
              </div>
              <!-- 인용구: 보기 모드 blockquote 스타일 유지 -->
              <textarea
                v-model="editForm.quotedText"
                class="edit-quote-textarea"
                rows="4"
                placeholder="멈춘 구절을 입력하세요"
              />
              <!-- 감상: 보기 모드 log-comment 스타일 유지 -->
              <textarea
                v-model="editForm.comment"
                class="edit-comment-textarea"
                rows="4"
                placeholder="나의 감상을 남겨보세요"
              />
              <p v-if="logEditError" class="error">{{ logEditError }}</p>
              <div class="edit-actions">
                <button class="btn outline small" type="button" @click="cancelEditLog">취소</button>
                <button class="btn primary small" type="submit" :disabled="savingLog">
                  {{ savingLog ? '저장 중...' : '저장' }}
                </button>
              </div>
            </form>

            <!-- 푸터: 좋아요 + 댓글 -->
            <div v-if="!editingLog" class="log-card-footer">
              <button :class="['icon-btn like-btn', { liked: isLiked }]" :disabled="liking" @click="likeLog">
                <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" :fill="isLiked ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
                <span>{{ likeCount }}</span>
              </button>
              <button
                type="button"
                :class="['icon-btn comment-btn', { active: commentsOpen }]"
                @click="commentsOpen = !commentsOpen"
              >
                <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                </svg>
                <span>{{ commentCount }}</span>
              </button>
            </div>

            <!-- 댓글 섹션 -->
            <template v-if="!editingLog && commentsOpen">
              <hr class="comment-divider" />
              <div class="comments-section">
                <h3 class="comments-title">댓글 {{ commentCount }}</h3>
              <div v-if="comments.length === 0" class="empty-state" style="padding: var(--space-md) 0">
                <p>아직 댓글이 없습니다.</p>
              </div>
              <div v-for="item in comments" :key="item.commentId" class="comment-item">
                <div class="comment-header">
                  <strong class="comment-author">{{ item.nickname ?? item.userId }}</strong>
                  <span class="muted comment-date">{{ formatDate(item.createdAt) }}</span>
                  <div
                    v-if="isMyComment(item) && editingCommentId !== item.commentId"
                    class="comment-menu-wrap"
                  >
                    <button
                      class="comment-menu-btn"
                      type="button"
                      aria-label="댓글 메뉴"
                      @click.stop="toggleCommentMenu(item.commentId)"
                    >···</button>
                    <div v-if="openCommentMenuId === item.commentId" class="comment-menu">
                      <button class="comment-menu-item" type="button" @click="startEditCommentFromMenu(item)">수정</button>
                      <button class="comment-menu-item danger" type="button" @click="removeCommentFromMenu(item.commentId)">삭제</button>
                    </div>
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
                    >저장</button>
                  </div>
                </div>
                <p v-else class="comment-content">{{ item.content }}</p>
              </div>
                <form class="comment-form" @submit.prevent="submitComment">
                  <input v-model="newComment" class="comment-input" placeholder="댓글을 입력하세요..." />
                  <button class="btn primary" type="submit">등록</button>
                </form>
              </div>
            </template>
          </div>

          <!-- 스크롤 영역: 독자 생각 -->
          <div class="right-scroll">

            <!-- 같은 문장을 읽은 독자들의 생각 -->
            <MatchedLogsSection
              v-if="isOwner"
              :matches="matches"
              :loading="matchesLoading"
              :error="matchesError"
              :refreshing="matchesRefreshing"
              @retry="loadMatches"
              @refresh="refreshMatches"
              @select="(matchedLogId) => router.push(`/pauselog/${matchedLogId}`)"
            />

          </div><!-- /right-scroll -->
        </div><!-- /right-col -->
      </div><!-- /detail-layout -->
    </template>
  </section>
</template>

<script setup>
import { computed, nextTick, onMounted, onBeforeUnmount, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getBookDetail } from '../../api/book';
import {
  addComment,
  deleteComment as deleteCommentApi,
  deleteLog,
  fetchAiMatches,
  fetchComments,
  fetchLogDetail,
  refreshAiMatches,
  toggleLogLike,
  updateComment,
  updateLog,
} from '../../api/pauselog';
import { useAuthStore } from '../../stores/auth';
import MatchedLogsSection from '../../components/pauselog/MatchedLogsSection.vue';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const logId = () => route.params.logId;

const log = ref(null);
const comments = ref([]);
const matches = ref([]);
const book = ref(null);

const matchesLoading = ref(false);
const matchesError = ref('');
const matchesRefreshing = ref(false);

const newComment = ref('');
const editingCommentId = ref(null);
const editedCommentContent = ref('');
const savingCommentId = ref(null);
const openCommentMenuId = ref(null);
const commentsOpen = ref(false);
const logMainCardRef = ref(null);
const matchHeadStickyTop = ref(62);
let logCardResizeObserver = null;

const likeCount = ref(0);
const isLiked = ref(false);
const liking = ref(false);
const loading = ref(false);
const error = ref('');
const deletingLog = ref(false);

const editingLog = ref(false);
const savingLog = ref(false);
const logEditError = ref('');
const editForm = reactive({
  quotedText: '',
  comment: '',
  pageNum: null,
  logDate: '',
});

/* ── ··· 설정 드롭다운 ── */
const settingsOpen = ref(false);
const settingsRef = ref(null);

const startEditAndClose = () => {
  settingsOpen.value = false;
  startEditLog();
};

const deleteAndClose = () => {
  settingsOpen.value = false;
  deleteCurrentLog();
};

const handleClickOutsideSettings = (e) => {
  if (settingsRef.value && !settingsRef.value.contains(e.target)) {
    settingsOpen.value = false;
  }
  if (!e.target.closest?.('.comment-menu-wrap')) {
    openCommentMenuId.value = null;
  }
};

let detailRequestId = 0;
let matchesRequestId = 0;
let bookRequestId = 0;

const isCurrentLog = (requestedLogId) =>
  String(route.params.logId) === String(requestedLogId);

const resolveLikedState = (source, fallback = false) =>
  source?.isLiked ?? source?.liked ?? fallback;

const resetMatchesState = () => {
  matchesRequestId += 1;
  matches.value = [];
  matchesLoading.value = false;
  matchesError.value = '';
  matchesRefreshing.value = false;
};

const resetRouteUiState = () => {
  newComment.value = '';
  book.value = null;
  bookRequestId += 1;
  liking.value = false;
  editingCommentId.value = null;
  openCommentMenuId.value = null;
  commentsOpen.value = false;
  editedCommentContent.value = '';
  savingCommentId.value = null;
  editingLog.value = false;
  savingLog.value = false;
  logEditError.value = '';
  editForm.quotedText = '';
  editForm.comment = '';
  editForm.pageNum = null;
  editForm.logDate = '';
  settingsOpen.value = false;
  resetMatchesState();
};

const commentCount = computed(() => comments.value.length);
const isOwner = computed(() => log.value?.userId === authStore.user?.userId);
const isMyComment = (comment) => comment.userId === authStore.user?.userId;

const updateMatchHeadStickyTop = () => {
  const stickyTop = 62;
  const cardHeight = logMainCardRef.value?.offsetHeight ?? 0;
  matchHeadStickyTop.value = stickyTop + cardHeight + 16;
};

const formatDate = (dateStr) => {
  if (!dateStr) return '';
  const d = String(dateStr).includes('T')
    ? new Date(dateStr)
    : new Date(dateStr + 'T00:00:00');
  return d.toLocaleDateString('ko-KR', { year: 'numeric', month: '2-digit', day: '2-digit' });
};

const toDateInputValue = (dateStr) => {
  if (!dateStr) return '';
  return String(dateStr).split('T')[0];
};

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

  if (requestId !== detailRequestId || !isCurrentLog(requestedLogId)) return;

  if (logRes.status === 'fulfilled') {
    log.value = logRes.value.data;
    likeCount.value = log.value.likes ?? 0;
    isLiked.value = resolveLikedState(log.value, false);
    loadBook(log.value.isbn, requestedLogId);
  } else {
    error.value = logRes.reason?.response?.data?.message || '기록을 불러오지 못했습니다.';
  }

  if (commentsRes.status === 'fulfilled') {
    comments.value = Array.isArray(commentsRes.value.data)
      ? commentsRes.value.data
      : (commentsRes.value.data?.content ?? []);
  }

  loading.value = false;
};

const loadMatches = async (requestedLogId = logId()) => {
  if (!isOwner.value) { resetMatchesState(); return; }

  const requestId = ++matchesRequestId;
  matchesLoading.value = true;
  matchesError.value = '';

  try {
    const { data } = await fetchAiMatches(requestedLogId);
    if (requestId !== matchesRequestId || !isCurrentLog(requestedLogId)) return;
    matches.value = Array.isArray(data) ? data : [];
  } catch (requestError) {
    if (requestId !== matchesRequestId || !isCurrentLog(requestedLogId)) return;
    matches.value = [];
    matchesError.value = requestError.response?.data?.message || '연결된 기록을 불러오지 못했습니다.';
  } finally {
    if (requestId === matchesRequestId && isCurrentLog(requestedLogId)) {
      matchesLoading.value = false;
    }
  }
};

const refreshMatches = async () => {
  if (!isOwner.value || matchesRefreshing.value) return;

  const targetLogId = logId();
  matchesRefreshing.value = true;
  matchesError.value = '';

  try {
    const { data } = await refreshAiMatches(targetLogId);
    if (!isCurrentLog(targetLogId)) return;
    matches.value = Array.isArray(data) ? data : [];
  } catch (requestError) {
    if (!isCurrentLog(targetLogId)) return;
    matchesError.value = requestError.response?.data?.message || '매칭을 갱신하지 못했습니다.';
  } finally {
    if (isCurrentLog(targetLogId)) {
      matchesRefreshing.value = false;
    }
  }
};

const submitComment = async () => {
  const content = newComment.value.trim();
  if (!content) return;
  const targetLogId = logId();
  try {
    const { data } = await addComment(targetLogId, content);
    if (!isCurrentLog(targetLogId)) return;
    comments.value.push(data);
    commentsOpen.value = true;
    if (newComment.value.trim() === content) newComment.value = '';
  } catch (err) {
    if (!isCurrentLog(targetLogId)) return;
    alert(err.response?.data?.message || '댓글 등록에 실패했습니다.');
  }
};

const startEditCommentItem = (comment) => {
  openCommentMenuId.value = null;
  editingCommentId.value = comment.commentId;
  editedCommentContent.value = comment.content ?? '';
};

const cancelEditCommentItem = () => {
  editingCommentId.value = null;
  editedCommentContent.value = '';
};

/*
 * 본인 댓글의 수정/삭제 액션은 항상 노출하지 않고 ··· 메뉴로 접는다.
 * 하나의 댓글 메뉴만 열리도록 commentId를 저장하고, 액션 실행 시 즉시 닫는다.
 */
const toggleCommentMenu = (commentId) => {
  openCommentMenuId.value = openCommentMenuId.value === commentId ? null : commentId;
};

const startEditCommentFromMenu = (comment) => {
  openCommentMenuId.value = null;
  startEditCommentItem(comment);
};

const removeCommentFromMenu = (commentId) => {
  openCommentMenuId.value = null;
  removeComment(commentId);
};

const saveEditedComment = async (commentId) => {
  const content = editedCommentContent.value.trim();
  if (!content) { alert('댓글 내용은 비워둘 수 없습니다.'); return; }
  const targetLogId = logId();
  savingCommentId.value = commentId;
  try {
    const { data } = await updateComment(targetLogId, commentId, content);
    if (!isCurrentLog(targetLogId)) return;
    comments.value = comments.value.map((item) =>
      item.commentId === data.commentId ? data : item
    );
    cancelEditCommentItem();
  } catch (err) {
    if (!isCurrentLog(targetLogId)) return;
    alert(err.response?.data?.message || '댓글 수정에 실패했습니다.');
  } finally {
    if (isCurrentLog(targetLogId)) savingCommentId.value = null;
  }
};

const removeComment = async (commentId) => {
  if (!window.confirm('이 댓글을 삭제할까요?')) return;
  const targetLogId = logId();
  try {
    await deleteCommentApi(targetLogId, commentId);
    if (!isCurrentLog(targetLogId)) return;
    comments.value = comments.value.filter((item) => item.commentId !== commentId);
    if (editingCommentId.value === commentId) cancelEditCommentItem();
  } catch (err) {
    if (!isCurrentLog(targetLogId)) return;
    alert(err.response?.data?.message || '댓글 삭제에 실패했습니다.');
  }
};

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

const saveLog = async () => {
  if (savingLog.value) return;

  const nextQuotedText = editForm.quotedText.trim();
  const nextComment = editForm.comment.trim();
  const nextPageNum = Number(editForm.pageNum);
  const nextLogDate = editForm.logDate;

  if (!nextQuotedText) { logEditError.value = '구절은 비울 수 없습니다.'; return; }
  if (!nextComment) { logEditError.value = '감상은 비울 수 없습니다.'; return; }
  if (!Number.isInteger(nextPageNum) || nextPageNum < 1) { logEditError.value = '페이지 번호는 1 이상이어야 합니다.'; return; }
  if (!nextLogDate) { logEditError.value = '날짜를 선택해주세요.'; return; }

  const targetLogId = logId();
  const shouldRefreshMatches =
    nextQuotedText !== (log.value?.quotedText ?? '') || nextPageNum !== log.value?.pageNum;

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
    if (shouldRefreshMatches && isOwner.value) await loadMatches(targetLogId);
    editingLog.value = false;
  } catch (err) {
    if (!isCurrentLog(targetLogId)) return;
    logEditError.value = err.response?.data?.message || '로그 수정에 실패했습니다.';
  } finally {
    if (isCurrentLog(targetLogId)) savingLog.value = false;
  }
};

const goBookDetail = () => {
  if (!log.value?.isbn) return;
  router.push({ path: `/book/${log.value.isbn}` });
};

const writeAnotherLog = () => {
  if (!log.value?.isbn) return;
  router.push({ path: '/logs/new', query: { isbn: log.value.isbn } });
};

const deleteCurrentLog = async () => {
  if (!isOwner.value || deletingLog.value) return;
  if (!window.confirm('이 로그를 삭제할까요? 삭제 후 목록에서 보이지 않습니다.')) return;
  const deletedLogIsbn = log.value?.isbn;
  deletingLog.value = true;
  try {
    await deleteLog(logId());
    /*
     * 삭제된 로그가 있던 도서 상세의 나의 기록 탭으로 복귀해, 사용자가 삭제 결과를 바로 확인할 수 있게 한다.
     */
    if (deletedLogIsbn) {
      router.push({ name: 'bookDetail', params: { isbn: deletedLogIsbn }, query: { tab: 'myLogs' } });
    } else {
      router.push({ name: 'bookMain' });
    }
  } catch (err) {
    alert(err.response?.data?.message || '로그 삭제에 실패했습니다.');
  } finally {
    deletingLog.value = false;
  }
};

const likeLog = async () => {
  if (liking.value) return;
  const targetLogId = logId();
  liking.value = true;
  try {
    const { data } = await toggleLogLike(targetLogId);
    if (!isCurrentLog(targetLogId)) return;
    likeCount.value = data.totalCount ?? likeCount.value;
    isLiked.value = resolveLikedState(data, isLiked.value);
  } catch (err) {
    if (!isCurrentLog(targetLogId)) return;
    alert(err.response?.data?.message || '좋아요 처리에 실패했습니다.');
  } finally {
    if (isCurrentLog(targetLogId)) liking.value = false;
  }
};

watch(
  () => route.params.logId,
  async (requestedLogId) => {
    resetRouteUiState();
    await loadAll(requestedLogId);
    if (!isCurrentLog(requestedLogId)) return;
    if (isOwner.value) await loadMatches(requestedLogId);
    else resetMatchesState();
  },
  { immediate: true },
);

watch(
  logMainCardRef,
  (nextEl, prevEl) => {
    if (logCardResizeObserver && prevEl) logCardResizeObserver.unobserve(prevEl);
    if (logCardResizeObserver && nextEl) logCardResizeObserver.observe(nextEl);
    nextTick(updateMatchHeadStickyTop);
  },
  { flush: 'post' },
);

watch([commentsOpen, editingLog, log], () => {
  nextTick(updateMatchHeadStickyTop);
});

onMounted(() => {
  document.addEventListener('click', handleClickOutsideSettings);
  logCardResizeObserver = new ResizeObserver(updateMatchHeadStickyTop);
  if (logMainCardRef.value) logCardResizeObserver.observe(logMainCardRef.value);
  nextTick(updateMatchHeadStickyTop);
});

onBeforeUnmount(() => {
  document.removeEventListener('click', handleClickOutsideSettings);
  logCardResizeObserver?.disconnect();
});
</script>

<style scoped>
.detail-page {
  /* 전체 너비 사용 */
}

/* ── 2단 레이아웃 ──────────────────────────────────────────────── */
.detail-layout {
  display: grid;
  grid-template-columns: 260px 1fr;
  gap: var(--space-xl);
  align-items: start;
}

/* ── 왼쪽 사이드바 (sticky) ────────────────────────────────────── */
.book-sidebar {
  position: sticky;
  top: 62px;
  z-index: 35;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

.book-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  padding: 0;
  border: none;
  border-radius: 0;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.book-card:hover .book-cover {
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.22);
  transform: translateY(-2px);
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.book-label {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
  margin-bottom: 4px;
}

.book-cover {
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-md);
  background: var(--color-primary-soft);
  display: block;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.empty-cover {
  width: 100%;
  aspect-ratio: 2 / 3;
  border-radius: var(--radius-md);
  background: var(--color-muted);
  display: grid;
  place-items: center;
  color: var(--color-text-sub);
  font-size: 12px;
}

.book-title-text {
  font-size: 15px;
  letter-spacing: -0.01em;
  font-weight: 700;
  line-height: 1.3;
  margin-top: 6px;
  overflow-wrap: anywhere;
}

.book-meta-text {
  font-size: 12px;
  overflow-wrap: anywhere;
}

.write-btn {
  width: 100%;
  justify-content: center;
}

/* ── 오른쪽 컬럼 ───────────────────────────────────────────────── */
.right-col {
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

/* ── 로그 메인 카드 ─────────────────────────────────────────────── */
.log-main-card {
  position: sticky;
  top: 62px;
  z-index: 40;
  flex-shrink: 0;
  overflow: visible;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-lg) var(--space-xl);
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  isolation: isolate;
}

.log-main-card::after {
  content: '';
  position: absolute;
  left: -1px;
  right: -1px;
  bottom: -16px;
  height: 16px;
  background: var(--color-background);
  pointer-events: none;
}

/* ── 로그 헤더 ──────────────────────────────────────────────────── */
.log-main-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-sm);
  margin-bottom: 4px;
}

.log-meta {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
  font-size: 14px;
}

.log-meta-sub {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  font-size: 13px;
}

.log-nickname {
  font-weight: 600;
  color: var(--color-primary);
}

.meta-sep {
  color: var(--color-text-disabled);
}

/* ── ··· 설정 드롭다운 ──────────────────────────────────────────── */
.settings-wrap {
  position: relative;
  flex-shrink: 0;
}

.settings-btn {
  width: 32px;
  height: 32px;
  border: none;
  background: transparent;
  color: var(--color-text-sub);
  font-size: 18px;
  cursor: pointer;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
  letter-spacing: 2px;
}

.settings-btn:hover {
  background: var(--color-muted);
}

.settings-menu {
  position: absolute;
  right: 0;
  top: calc(100% + 4px);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  z-index: 50;
  min-width: 96px;
  overflow: hidden;
}

.settings-item {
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

.settings-item:hover {
  background: var(--color-muted);
}

.settings-item.danger {
  color: var(--color-danger);
}

/* ── 로그 표시 ──────────────────────────────────────────────────── */
.log-display {
  display: flex;
  flex-direction: column;
  gap: var(--space-lg);
}

.editable-section {
  display: grid;
  gap: var(--space-sm);
}

.editable-label {
  font-size: 12px;
  font-weight: 700;
  color: var(--color-text-sub);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.log-quote {
  margin: 0;
  padding: var(--space-md) var(--space-lg);
  border-left: 3px solid var(--color-primary);
  background: var(--color-primary-soft);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  font-size: 16px;
  font-style: italic;
  font-weight: 600;
  line-height: 1.75;
  color: var(--color-text-main);
}

.log-comment {
  font-size: 14px;
  line-height: 1.8;
  color: var(--color-text-main);
  margin: 0;
  white-space: pre-wrap;
}

/* ── 편집 폼 ────────────────────────────────────────────────────── */
.edit-box {
  display: grid;
  gap: var(--space-sm);
}

.log-edit-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

/* 인용구 텍스트에리어: blockquote 스타일 */
.edit-quote-textarea {
  width: 100%;
  min-height: 100px;
  resize: vertical;
  padding: var(--space-md) var(--space-lg);
  border: none;
  border-left: 3px solid var(--color-primary);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  background: var(--color-primary-soft);
  font-size: 16px;
  font-style: italic;
  font-weight: 600;
  line-height: 1.75;
  color: var(--color-text-main);
  outline: none;
  box-sizing: border-box;
  transition: border-color 0.15s;
}

.edit-quote-textarea:focus {
  border-left-color: var(--color-primary-dark);
}

/* 코멘트 텍스트에리어: log-comment 스타일 */
.edit-comment-textarea {
  width: 100%;
  min-height: 100px;
  resize: vertical;
  padding: 0;
  border: none;
  border-bottom: 1px solid var(--color-border);
  border-radius: 0;
  background: transparent;
  font: inherit;
  font-size: 14px;
  line-height: 1.8;
  color: var(--color-text-main);
  outline: none;
  box-sizing: border-box;
}

.edit-comment-textarea:focus {
  border-bottom-color: var(--color-primary);
}

/* 페이지·날짜 메타 행 */
.edit-meta-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--color-text-sub);
  padding-top: var(--space-xs);
}

.edit-meta-label {
  font-size: 14px;
  color: var(--color-text-sub);
}

.edit-meta-input {
  border: none;
  border-bottom: 1px solid var(--color-border);
  border-radius: 0;
  background: transparent;
  font: inherit;
  font-size: 14px;
  color: var(--color-text-sub);
  outline: none;
  padding: 2px 4px;
  width: 60px;
  transition: border-color 0.15s;
}

.edit-meta-input:focus {
  border-bottom-color: var(--color-primary);
  color: var(--color-text-main);
}

.edit-meta-date {
  width: 130px;
}

.edit-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-sm);
}

/* ── 로그 카드 푸터 ─────────────────────────────────────────────── */
.log-card-footer {
  display: flex;
  align-items: center;
  gap: var(--space-md);
  padding-top: var(--space-sm);
  margin-top: auto;
}

.icon-btn {
  display: flex;
  align-items: center;
  gap: 5px;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  color: var(--color-text-disabled);
  font-size: 13px;
  transition: color 0.15s;
}

.icon-btn span {
  line-height: 1;
}

.like-btn:hover { color: #E53935; }
.like-btn.liked { color: #E53935; }
.like-btn:disabled { cursor: wait; opacity: 0.55; }

.comment-btn {
  cursor: pointer;
}

.comment-btn:hover,
.comment-btn.active {
  color: var(--color-primary);
}

.comment-btn.active svg {
  fill: currentColor;
}

/* ── 스크롤 영역 ─────────────────────────────────────────────────── */
.right-scroll {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

.comment-divider {
  border: none;
  border-top: 1px solid var(--color-border);
  margin: var(--space-sm) 0 0;
}

/* ── 댓글 섹션 ──────────────────────────────────────────────────── */
.comments-section {
  padding-top: var(--space-sm);
}

.comments-title {
  font-size: 14px;
  font-weight: 600;
  margin: 0 0 var(--space-md);
  color: var(--color-text-main);
}

.comment-form {
  display: flex;
  gap: var(--space-sm);
  margin-top: var(--space-md);
}

.comment-input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  color: var(--color-text-main);
  font-size: 13px;
  outline: none;
  transition: border-color 0.15s;
}

.comment-input:focus {
  border-color: var(--color-primary);
}

.comment-item {
  padding: var(--space-sm) 0;
  border-bottom: 1px solid var(--color-border);
}

.comment-item:last-of-type {
  border-bottom: none;
}

.comment-header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  align-items: start;
  gap: var(--space-sm);
  margin-bottom: 4px;
}

.comment-author {
  font-size: 13px;
  font-weight: 600;
  min-width: 0;
}

.comment-date {
  font-size: 11px;
  line-height: 1.4;
  white-space: nowrap;
}

.comment-menu-wrap {
  position: relative;
  flex-shrink: 0;
}

.comment-menu-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-sub);
  font-size: 16px;
  letter-spacing: 2px;
  display: grid;
  place-items: center;
}

.comment-menu-btn:hover {
  background: var(--color-muted);
}

.comment-menu {
  position: absolute;
  right: 0;
  top: calc(100% + 4px);
  z-index: 40;
  min-width: 88px;
  overflow: hidden;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.comment-menu-item {
  width: 100%;
  padding: 8px 12px;
  border: none;
  background: transparent;
  color: var(--color-text-main);
  font-size: 13px;
  text-align: left;
}

.comment-menu-item:hover {
  background: var(--color-muted);
}

.comment-menu-item.danger {
  color: var(--color-danger);
}

.comment-content {
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
  color: var(--color-text-main);
}

.comment-edit-box { margin-top: var(--space-sm); }

/* ── 공통 small 버튼 ────────────────────────────────────────────── */
.btn.small, .btn.outline.small {
  min-height: 30px;
  padding: 4px 10px;
  font-size: 12px;
}

.danger {
  color: var(--color-danger);
  border-color: rgba(239, 68, 68, 0.35);
}

.danger:hover:not(:disabled) {
  border-color: var(--color-danger);
}

/* ── 반응형 ──────────────────────────────────────────────────────── */
@media (max-width: 720px) {
  .detail-layout {
    grid-template-columns: 1fr;
  }

  .book-sidebar,
  .right-col {
    position: static;
    max-height: none;
    overflow: visible;
  }

  .log-main-card {
    position: static;
    max-height: none;
    overflow: visible;
  }

  .right-scroll {
    overflow: visible;
  }

  .edit-grid {
    grid-template-columns: 1fr;
  }
}
</style>
