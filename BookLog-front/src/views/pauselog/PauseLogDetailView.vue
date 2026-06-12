<template>
  <section class="page detail-page">
    <p v-if="loading" class="muted">기록을 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <template v-if="log">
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
            @click="likeLog"
          >
            {{ isLiked ? '♥' : '♡' }} {{ likeCount }}
          </button>
          <!-- 삭제 버튼 추가 -->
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

        <!--
          교체는 작성자만 가능하도록.
          한 번 수정할 때 하나의 영역만 수정 가능하게 - 인용구 수정
        -->
        <div class="editable-section">
          <div class="editable-head">
            <span class="editable-label">인용구</span>
            <button
              v-if="isOwner && !editingQuotedText"
              class="btn outline small"
              type="button"
              @click="startEditQuotedText"
            >
              인용구 수정
            </button>
          </div>

          <blockquote v-if="!editingQuotedText" class="log-quote">{{ log.quotedText }}</blockquote>
          <div v-else class="edit-box">
            <textarea v-model="editedQuotedText" class="input edit-textarea" rows="4" />
            <p v-if="quotedTextError" class="error">{{ quotedTextError }}</p>
            <div class="edit-actions">
              <button class="btn outline small" type="button" @click="cancelEditQuotedText">취소</button>
              <button
                class="btn primary small"
                type="button"
                :disabled="savingQuotedText"
                @click="saveQuotedText"
              >
                저장
              </button>
            </div>
          </div>
        </div>
        
        <!--
          교체는 작성자만 가능하도록.
          한 번 수정할 때 하나의 영역만 수정 가능하게 - 코멘트 수정
        -->
        <div class="editable-section">
          <div class="editable-head">
            <span class="editable-label">코멘트</span>
            <button
              v-if="isOwner && !editingComment"
              class="btn outline small"
              type="button"
              @click="startEditComment"
            >
              코멘트 수정
            </button>
          </div>

          <p v-if="!editingComment" class="log-comment">{{ log.comment }}</p>
          <div v-else class="edit-box">
            <textarea v-model="editedComment" class="input edit-textarea" rows="5" />
            <p v-if="commentError" class="error">{{ commentError }}</p>
            <div class="edit-actions">
              <button class="btn outline small" type="button" @click="cancelEditComment">취소</button>
              <button
                class="btn primary small"
                type="button"
                :disabled="savingComment"
                @click="saveComment"
              >
                저장
              </button>
            </div>
          </div>
        </div>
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
          <div class="comment-header">
            <strong class="comment-author">{{ item.nickname ?? item.userId }}</strong>
            <span class="muted comment-date">{{ formatDate(item.createdAt) }}</span>
          </div>
          <p class="comment-content">{{ item.content }}</p>
        </div>
      </div>

      <!-- ④ AI 유사기록 섹션 -->
      <div class="ai-section">
        <h2 class="ai-section-title">같은 문장을 읽은 독자들의 생각</h2>

        <div v-if="matches.length === 0" class="empty-state">
          <p>아직 연결된 기록이 없습니다.</p>
        </div>
        <div
          v-for="match in matches"
          :key="match.matchId"
          class="match-card"
        >
          <div class="match-head">
            <span class="match-nickname">{{ match.matchedNickname }}</span>
            <span class="badge badge-soft">{{ Math.round(match.similarityScore * 100) }}% 유사</span>
          </div>
          <blockquote class="match-quote">{{ match.matchedQuotedText }}</blockquote>
          <p class="match-reason muted">{{ match.matchedReason }}</p>
        </div>
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';

import { useRoute, useRouter } from 'vue-router';

import { addComment, deleteLog, fetchAiMatches, fetchComments, fetchLogDetail, toggleLogLike, updateLog } from '../../api/pauselog';

import { useAuthStore } from '../../stores/auth';

const route = useRoute();

const router = useRouter();

const authStore = useAuthStore();

const logId = () => route.params.logId;

const log = ref(null);
const comments = ref([]);
const matches = ref([]);
const newComment = ref('');
const likeCount = ref(0);
const isLiked = ref(false);
const loading = ref(false);
const error = ref('');
const showComments = ref(false);

const deletingLog = ref(false);

/*
 * 인용구 및 코멘트 편집 용
 */
const editingQuotedText = ref(false);
const editingComment = ref(false);
const editedQuotedText = ref('');
const editedComment = ref('');
const savingQuotedText = ref(false);
const savingComment = ref(false);
const quotedTextError = ref('');
const commentError = ref('');

const commentCount = computed(() => comments.value.length);
/*
 * 작성자 본인일 경우에만 수정 버튼 노룰을 위한 확인
 */
const isOwner = computed(() => log.value?.userId === authStore.user?.userId);

const formatDate = (dateStr) => {
  if (!dateStr) return '';
  // "2026-06-05" 형태(LocalDate)는 UTC로 파싱되면 시간대 차이로 날짜가 밀릴 수 있어 로컬 시간으로 강제
  const d = String(dateStr).includes('T')
    ? new Date(dateStr)
    : new Date(dateStr + 'T00:00:00');
  return d.toLocaleDateString('ko-KR', { year: 'numeric', month: '2-digit', day: '2-digit' });
};

const loadAll = async () => {
  loading.value = true;
  error.value = '';
  const [logRes, commentsRes, matchesRes] = await Promise.allSettled([
    fetchLogDetail(logId()),
    fetchComments(logId()),
    fetchAiMatches(logId()),
  ]);
  loading.value = false;

  if (logRes.status === 'fulfilled') {
    log.value = logRes.value.data;
    likeCount.value = log.value.likes ?? 0;
    isLiked.value = log.value.isLiked ?? false;
  } else {
    error.value = logRes.reason?.response?.data?.message || '기록을 불러오지 못했습니다.';
  }
  if (commentsRes.status === 'fulfilled') {
    comments.value = Array.isArray(commentsRes.value.data)
      ? commentsRes.value.data
      : (commentsRes.value.data?.content ?? []);
  }
  if (matchesRes.status === 'fulfilled') {
    matches.value = Array.isArray(matchesRes.value.data) ? matchesRes.value.data : [];
  }
};

const submitComment = async () => {
  if (!newComment.value.trim()) return;
  try {
    const { data } = await addComment(logId(), newComment.value.trim());
    comments.value.push(data);
    newComment.value = '';
  } catch (err) {
    alert(err.response?.data?.message || '댓글 등록에 실패했습니다.');
  }
};

/*
 * 인용구 수정 핸들러
 */
const startEditQuotedText = () => {
  editedQuotedText.value = log.value?.quotedText ?? '';
  quotedTextError.value = '';
  editingQuotedText.value = true;
  editingComment.value = false;
  commentError.value = '';
};

const cancelEditQuotedText = () => {
  editedQuotedText.value = '';
  quotedTextError.value = '';
  editingQuotedText.value = false;
};

const saveQuotedText = async () => {
  const nextQuotedText = editedQuotedText.value.trim();
  if (!nextQuotedText) {
    quotedTextError.value = '인용구는 빈 값으로 수정할 수 없습니다.';
    return;
  }

  savingQuotedText.value = true;
  try {
    await updateLog(logId(), { quotedText: nextQuotedText });
    log.value.quotedText = nextQuotedText;
    cancelEditQuotedText();
  } catch (err) {
    quotedTextError.value = err.response?.data?.message || '인용구 수정에 실패했습니다.';
  } finally {
    savingQuotedText.value = false;
  }
};


/*
 * 코멘트 수정 핸들러.
 */
const startEditComment = () => {
  editedComment.value = log.value?.comment ?? '';
  commentError.value = '';
  editingComment.value = true;
  editingQuotedText.value = false;
  quotedTextError.value = '';
};

const cancelEditComment = () => {
  editedComment.value = '';
  commentError.value = '';
  editingComment.value = false;
};

const saveComment = async () => {
  const nextComment = editedComment.value.trim();
  if (!nextComment) {
    commentError.value = '코멘트는 빈 값으로 수정할 수 없습니다.';
    return;
  }

  savingComment.value = true;
  try {
    await updateLog(logId(), { comment: nextComment });
    log.value.comment = nextComment;
    cancelEditComment();
  } catch (err) {
    commentError.value = err.response?.data?.message || '코멘트 수정에 실패했습니다.';
  } finally {
    savingComment.value = false;
  }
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

const likeLog = async () => {
  try {
    const { data } = await toggleLogLike(logId());
    likeCount.value = data.totalCount ?? likeCount.value;
    isLiked.value = !isLiked.value;
  } catch (err) {
    alert(err.response?.data?.message || '좋아요 처리에 실패했습니다.');
  }
};

onMounted(loadAll);
</script>

<style scoped>
.detail-page {
  max-width: 720px;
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

.btn-like:hover,
.btn-like.liked {
  color: #E84C88;
  border-color: #E84C88;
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

/* ── ④ AI 유사기록 섹션 ────────────────────────────────────────────── */
.ai-section {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-lg) var(--space-xl);
}

.ai-section-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 var(--space-lg);
  color: var(--color-text-main);
}

.match-card {
  padding: var(--space-md) 0;
  border-top: 1px solid var(--color-border);
}

.match-card:first-of-type {
  border-top: none;
}

.match-head {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: var(--space-sm);
}

.match-nickname {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-main);
}

.match-quote {
  margin: 0 0 var(--space-sm);
  padding-left: var(--space-md);
  border-left: 2px solid var(--color-primary);
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-main);
}

.match-reason {
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

/* ── 반응형 ──────────────────────────────────────────────────────── */
@media (max-width: 480px) {
  .log-main-card,
  .comment-section,
  .ai-section {
    padding: var(--space-lg);
  }

  .comment-form {
    grid-template-columns: 1fr;
  }

  .log-main-head {
    align-items: flex-start;
    gap: var(--space-sm);
  }
}
</style>
