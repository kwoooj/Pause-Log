<!-- 매칭 목록의 로딩, 오류, 빈 결과, 카드 상호작용 UI를 담당한다. -->
<template>
  <section class="match-section">
    <div class="match-section-head">
      <h2 class="match-section-title">
        <span class="match-tab-item active">
          같은 문장을 읽은 독자들의 생각
          <span class="match-tab-badge">{{ matches.length }}</span>
        </span>
      </h2>
      <button
        type="button"
        class="match-refresh-button"
        :disabled="loading || refreshing"
        :aria-label="refreshing ? '매칭 갱신 중' : '매칭 갱신'"
        :title="refreshing ? '매칭 갱신 중' : '매칭 갱신'"
        @click="emit('refresh')"
      >
        <svg
          :class="{ spinning: refreshing }"
          width="18"
          height="18"
          viewBox="0 0 24 24"
          aria-hidden="true"
        >
          <path d="M20 11a8.1 8.1 0 0 0-15.5-2.8"/>
          <path d="M4 4v4h4"/>
          <path d="M4 13a8.1 8.1 0 0 0 15.5 2.8"/>
          <path d="M20 20v-4h-4"/>
        </svg>
      </button>
    </div>

    <p v-if="loading" class="state-message">연결된 기록을 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error">
      <p>{{ error }}</p>
      <button type="button" class="btn outline" @click="emit('retry')">다시 시도</button>
    </div>
    <p v-else-if="matches.length === 0" class="state-message">
      아직 연결된 기록이 없습니다.
    </p>

    <div v-else class="match-list">
      <article
        v-for="match in matches"
        :key="match.matchId"
        class="match-card"
      >
        <div class="match-head">
          <div class="match-meta">
            <span class="match-nickname">{{ match.matchedNickname || '탈퇴한 사용자' }}</span>
            <div class="match-meta-sub">
              <span v-if="matchedPageNum(match)" class="muted">p.{{ matchedPageNum(match) }}</span>
              <span v-if="matchedPageNum(match) && matchedDate(match)" class="meta-sep">·</span>
              <span v-if="matchedDate(match)" class="muted">{{ formatDate(matchedDate(match)) }}</span>
            </div>
          </div>
          <span class="badge badge-soft">
            {{ Math.round((match.similarityScore ?? 0) * 100) }}% 유사
          </span>
        </div>

        <blockquote class="match-quote">
          "{{ match.matchedQuotedText || '기록된 문장이 없습니다.' }}"
        </blockquote>
        <p class="match-comment muted">
          {{ match.matchedComment || '작성된 감상이 없습니다.' }}
        </p>

        <div class="match-actions">
          <button
            type="button"
            :class="['match-stat-button', 'match-like-button', { liked: isMatchLiked(match) }]"
            :disabled="isLikeLoading(match)"
            @click="toggleMatchLike(match)"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
              <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
            </svg>
            {{ likeCountOf(match) }}
          </button>
          <button
            type="button"
            :class="['match-stat-button', 'match-comment-button', { active: isCommentsOpen(match) }]"
            :disabled="isCommentsLoading(match)"
            @click="toggleMatchComments(match)"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
            </svg>
            {{ commentCountOf(match) }}
          </button>
          <button
            type="button"
            class="match-detail-button"
            @click="emit('select', match.matchedLogId)"
          >
            상세 보기
          </button>
        </div>

        <div v-if="isCommentsOpen(match)" class="match-comments">
          <p v-if="commentErrors[match.matchedLogId]" class="error">
            {{ commentErrors[match.matchedLogId] }}
          </p>
          <p v-if="isCommentsLoading(match)" class="state-message">
            댓글을 불러오는 중입니다.
          </p>
          <p
            v-else-if="commentsOf(match).length === 0"
            class="state-message"
          >
            아직 댓글이 없습니다.
          </p>
          <div
            v-for="comment in commentsOf(match)"
            :key="comment.commentId"
            class="match-comment-item"
          >
            <div class="match-comment-meta">
              <strong>{{ comment.nickname ?? comment.userId }}</strong>
              <span class="muted">{{ formatDate(comment.createdAt) }}</span>
            </div>
            <p>{{ comment.content }}</p>
          </div>

          <form class="match-comment-form" @submit.prevent="submitMatchComment(match)">
            <input
              v-model="commentDrafts[match.matchedLogId]"
              class="match-comment-input"
              placeholder="댓글을 입력하세요..."
            />
            <button
              type="submit"
              class="btn primary"
              :disabled="isCommentSubmitting(match)"
            >
              {{ isCommentSubmitting(match) ? '등록 중...' : '등록' }}
            </button>
          </form>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { reactive, ref, watch } from 'vue';
import { addComment, fetchComments, fetchLogDetail, toggleLogLike } from '../../api/pauselog';

const props = defineProps({
  matches: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  refreshing: { type: Boolean, default: false },
});

const emit = defineEmits(['retry', 'select', 'refresh']);

/*
 * 매칭 카드 안에서 변경된 좋아요/댓글 수를 prop 변경 없이 로그 ID별 로컬 상태로 관리한다.
 */
const matchStats = reactive({});
const likeLoading = reactive({});
const openCommentLogIds = ref(new Set());
const commentsByLogId = reactive({});
const commentsLoaded = reactive({});
const commentsLoading = reactive({});
const commentErrors = reactive({});
const commentDrafts = reactive({});
const commentSubmitting = reactive({});
const matchDetails = reactive({});
const detailLoading = reactive({});

/*
 * 백엔드 boolean isLiked 필드는 JSON 변환 방식에 따라 isLiked 또는 liked로 내려올 수 있어 둘 다 읽는다.
 */
const resolveLikedState = (source, fallback = false) =>
  source?.isLiked ?? source?.liked ?? fallback;

const keyOf = (match) => String(match.matchedLogId);

const isMatchLiked = (match) => {
  const key = keyOf(match);
  return resolveLikedState(matchStats[key], resolveLikedState(match, false));
};

const likeCountOf = (match) => {
  const key = keyOf(match);
  return matchStats[key]?.likes ?? match.likes ?? 0;
};

const commentCountOf = (match) => {
  const key = keyOf(match);
  return matchStats[key]?.commentsCount ?? match.commentsCount ?? 0;
};

const isLikeLoading = (match) => Boolean(likeLoading[keyOf(match)]);
const isCommentsLoading = (match) => Boolean(commentsLoading[keyOf(match)]);
const isCommentSubmitting = (match) => Boolean(commentSubmitting[keyOf(match)]);
const isCommentsOpen = (match) => openCommentLogIds.value.has(keyOf(match));
const commentsOf = (match) => commentsByLogId[keyOf(match)] ?? [];
const detailOf = (match) => matchDetails[keyOf(match)] ?? {};

const matchedPageNum = (match) =>
  match.pageNum ?? match.matchedPageNum ?? detailOf(match).pageNum ?? null;

const matchedDate = (match) =>
  match.logDate ?? match.matchedLogDate ?? detailOf(match).logDate ?? detailOf(match).createdAt ?? '';

const formatDate = (dateStr) => {
  if (!dateStr) return '';
  const date = String(dateStr).includes('T')
    ? new Date(dateStr)
    : new Date(`${dateStr}T00:00:00`);
  return date.toLocaleDateString('ko-KR', { year: 'numeric', month: '2-digit', day: '2-digit' });
};

/*
 * 유사 기록 카드의 좋아요를 토글하고 서버가 반환한 최종 상태와 개수만 카드에 반영한다.
 */
const toggleMatchLike = async (match) => {
  const key = keyOf(match);
  if (likeLoading[key]) return;

  likeLoading[key] = true;

  try {
    const { data } = await toggleLogLike(match.matchedLogId);
    matchStats[key] = {
      ...matchStats[key],
      likes: data.totalCount ?? likeCountOf(match),
      isLiked: resolveLikedState(data, isMatchLiked(match)),
      commentsCount: commentCountOf(match),
    };
  } catch (error) {
    alert(error.response?.data?.message || '좋아요 처리에 실패했습니다.');
  } finally {
    likeLoading[key] = false;
  }
};

const loadMatchDetail = async (match) => {
  const key = keyOf(match);
  if (matchDetails[key] || detailLoading[key]) return;

  detailLoading[key] = true;
  try {
    const { data } = await fetchLogDetail(match.matchedLogId);
    matchDetails[key] = data ?? {};
  } catch {
    matchDetails[key] = {};
  } finally {
    detailLoading[key] = false;
  }
};

watch(
  () => props.matches,
  (nextMatches) => {
    nextMatches.forEach((match) => {
      if (!matchedPageNum(match) || !matchedDate(match)) loadMatchDetail(match);
    });
  },
  { immediate: true },
);

/*
 * 댓글 목록은 카드가 열릴 때 처음 한 번만 지연 조회해 불필요한 요청을 줄인다.
 */
const loadMatchComments = async (match) => {
  const key = keyOf(match);
  if (commentsLoaded[key] || commentsLoading[key]) return;

  commentsLoading[key] = true;
  commentErrors[key] = '';

  try {
    const { data } = await fetchComments(match.matchedLogId);
    const comments = Array.isArray(data) ? data : (data?.content ?? []);
    commentsByLogId[key] = comments;
    commentsLoaded[key] = true;
    matchStats[key] = {
      ...matchStats[key],
      likes: likeCountOf(match),
      isLiked: isMatchLiked(match),
      commentsCount: comments.length,
    };
  } catch (error) {
    commentErrors[key] =
      error.response?.data?.message || '댓글을 불러오지 못했습니다.';
  } finally {
    commentsLoading[key] = false;
  }
};

const toggleMatchComments = async (match) => {
  const key = keyOf(match);
  const nextOpenIds = new Set(openCommentLogIds.value);

  if (nextOpenIds.has(key)) {
    nextOpenIds.delete(key);
    openCommentLogIds.value = nextOpenIds;
    return;
  }

  nextOpenIds.add(key);
  openCommentLogIds.value = nextOpenIds;
  await loadMatchComments(match);
};

/*
 * 매칭 로그 댓글 작성 성공 시 현재 카드의 댓글 목록과 댓글 수를 즉시 갱신한다.
 */
const submitMatchComment = async (match) => {
  const key = keyOf(match);
  const content = (commentDrafts[key] ?? '').trim();
  if (!content || commentSubmitting[key]) return;

  commentSubmitting[key] = true;
  commentErrors[key] = '';

  try {
    const { data } = await addComment(match.matchedLogId, content);
    commentsByLogId[key] = [...commentsOf(match), data];
    commentsLoaded[key] = true;
    matchStats[key] = {
      ...matchStats[key],
      likes: likeCountOf(match),
      isLiked: isMatchLiked(match),
      commentsCount: commentCountOf(match) + 1,
    };

    if ((commentDrafts[key] ?? '').trim() === content) {
      commentDrafts[key] = '';
    }
  } catch (error) {
    commentErrors[key] =
      error.response?.data?.message || '댓글 등록에 실패했습니다.';
  } finally {
    commentSubmitting[key] = false;
  }
};
</script>

<style scoped>
.match-section {
  padding: 0;
  border: none;
  border-radius: 0;
  background: transparent;
  overflow: visible;
}

.match-section-head {
  position: sticky;
  top: var(--match-head-sticky-top, 62px);
  z-index: 25;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-md);
  margin-bottom: var(--space-lg);
  padding: 0;
  border-bottom: 1px solid var(--color-border);
  background: var(--color-background);
  isolation: isolate;
}

.match-section-head::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: calc(-1 * var(--space-lg));
  height: var(--space-lg);
  background: var(--color-background);
  pointer-events: none;
}

.match-section-title {
  margin: 0;
  min-width: 0;
}

.match-tab-item {
  position: relative;
  display: inline-flex;
  align-items: center;
  padding: var(--space-sm) 0;
  color: var(--color-text-sub);
  font-size: 14px;
  font-weight: 500;
  line-height: 1.4;
  white-space: nowrap;
}

.match-tab-item.active {
  color: var(--color-text-main);
  font-weight: 600;
}

.match-tab-item.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--color-primary);
  border-radius: 2px;
}

.match-tab-badge {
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

.match-refresh-button {
  display: inline-grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  padding: 0;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-main);
  cursor: pointer;
  transition: color 0.15s, background 0.15s, opacity 0.15s;
}

.match-refresh-button:hover:not(:disabled) {
  background: var(--color-muted);
  color: var(--color-primary);
}

.match-refresh-button:disabled {
  cursor: wait;
  opacity: 0.55;
}

.match-refresh-button svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.match-refresh-button .spinning {
  animation: refresh-spin 0.9s linear infinite;
}

@keyframes refresh-spin {
  to {
    transform: rotate(360deg);
  }
}

.state-message {
  margin: 0;
  padding: var(--space-md) 0;
  text-align: center;
}

.state-message.error {
  color: var(--color-danger);
}

.match-list {
  display: grid;
  gap: var(--space-md);
  overflow: visible;
}

.match-card {
  width: 100%;
  padding: var(--space-md) var(--space-lg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  cursor: pointer;
  transition: box-shadow 0.15s, border-color 0.15s, transform var(--transition-base, 0.18s ease);
}

.match-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 4px 16px rgba(77, 182, 172, 0.12);
  transform: translateY(-1px);
}

.match-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-sm);
  margin-bottom: var(--space-sm);
}

.match-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.match-meta-sub {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  font-size: 13px;
}

.meta-sep {
  color: var(--color-text-disabled);
}

.match-nickname {
  color: var(--color-text-main);
  font-size: 14px;
  font-weight: 600;
}

.match-quote {
  margin: var(--space-sm) 0;
  padding-left: 12px;
  border-left: 3px solid var(--color-primary);
  color: var(--color-text-main);
  font-size: 15px;
  font-style: italic;
  line-height: 1.7;
  word-break: keep-all;
}

.match-comment {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

.match-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-md);
  margin-top: var(--space-sm);
}

.match-stat-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: none;
  color: var(--color-text-sub);
  cursor: pointer;
  font-size: 13px;
  padding: 0;
  white-space: nowrap;
  transition: color 0.15s;
}

.match-stat-button svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.match-like-button:hover {
  color: #E53935;
}

.match-like-button.liked {
  color: #E53935;
}

.match-like-button.liked svg {
  fill: currentColor;
}

.match-comment-button.active {
  color: var(--color-primary);
}

.match-comment-button.active svg {
  fill: currentColor;
}

.match-like-button:disabled {
  cursor: wait;
  opacity: 0.65;
}

.match-detail-button {
  margin-left: auto;
  border: none;
  background: none;
  color: var(--color-primary);
  cursor: pointer;
  padding: 0;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
}

.match-detail-button:hover {
  text-decoration: underline;
}

.match-comments {
  display: grid;
  gap: var(--space-sm);
  margin-top: var(--space-md);
  padding-top: var(--space-md);
  border-top: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: transparent;
}

.match-comment-item {
  padding: var(--space-sm) 0;
  border-top: 1px solid var(--color-border);
}

.match-comment-item:first-of-type {
  border-top: 0;
}

.match-comment-meta {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: start;
  gap: var(--space-sm);
  margin-bottom: 4px;
}

.match-comment-meta strong {
  font-size: 13px;
  font-weight: 600;
  min-width: 0;
}

.match-comment-meta .muted {
  font-size: 11px;
  line-height: 1.4;
  white-space: nowrap;
}

.match-comment-item p {
  margin: 0;
  color: var(--color-text-main);
  font-size: 14px;
  line-height: 1.7;
}

.match-comment-form {
  display: flex;
  gap: var(--space-sm);
}

.match-comment-input {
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

.match-comment-input:focus {
  border-color: var(--color-primary);
}

@media (max-width: 480px) {
  .match-section {
    padding: var(--space-lg);
  }

  .match-actions,
  .match-comment-form {
    flex-direction: column;
  }

  .match-actions .btn,
  .match-actions .match-stat-button,
  .match-actions .match-detail-button,
  .match-comment-form .btn {
    width: 100%;
    justify-content: center;
  }

  .match-detail-button {
    margin-left: 0;
  }
}

@media (max-width: 720px) {
  .match-section-head {
    position: static;
  }
}
</style>
