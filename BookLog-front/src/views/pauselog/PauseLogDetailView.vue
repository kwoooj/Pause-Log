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
        </div>

        <blockquote class="log-quote">{{ log.quotedText }}</blockquote>

        <p class="log-comment">{{ log.comment }}</p>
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
import { useRoute } from 'vue-router';
import { addComment, fetchAiMatches, fetchComments, fetchLogDetail, toggleLogLike } from '../../api/pauselog';

const route = useRoute();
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

const commentCount = computed(() => comments.value.length);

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
