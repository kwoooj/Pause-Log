<!-- 매칭 목록의 로딩, 오류, 빈 결과, 카드 상호작용 UI를 담당한다. -->
<template>
  <section class="match-section">
    <div class="match-section-head">
      <h2 class="match-section-title">같은 문장을 읽은 독자들의 생각 {{ matches.length }}개</h2>
      <button
        type="button"
        class="btn outline small"
        :disabled="loading || refreshing"
        @click="emit('refresh')"
      >
        {{ refreshing ? '갱신 중...' : '매칭 갱신' }}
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
          <span class="match-nickname">{{ match.matchedNickname || '탈퇴한 사용자' }}</span>
          <span class="badge badge-soft">
            {{ Math.round((match.similarityScore ?? 0) * 100) }}% 유사
          </span>
        </div>

        <blockquote class="match-quote">
          {{ match.matchedQuotedText || '기록된 문장이 없습니다.' }}
        </blockquote>
        <p class="match-comment muted">
          {{ match.matchedComment || '작성된 감상이 없습니다.' }}
        </p>

        <div class="match-actions">
          <button
            type="button"
            :class="['match-like-button', { liked: isMatchLiked(match) }]"
            :disabled="isLikeLoading(match)"
            @click="toggleMatchLike(match)"
          >
            {{ isMatchLiked(match) ? '♥' : '♡' }} {{ likeCountOf(match) }}
          </button>
          <button
            type="button"
            class="btn outline small"
            :disabled="isCommentsLoading(match)"
            @click="toggleMatchComments(match)"
          >
            댓글 {{ commentCountOf(match) }}개 {{ isCommentsOpen(match) ? '접기' : '보기' }}
          </button>
          <button
            type="button"
            class="btn outline small"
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
              class="input"
              placeholder="댓글을 입력하세요"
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
import { reactive, ref } from 'vue';
import { addComment, fetchComments, toggleLogLike } from '../../api/pauselog';

defineProps({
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
  padding: var(--space-lg) var(--space-xl);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
}

.match-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-md);
  margin-bottom: var(--space-lg);
}

.match-section-title {
  margin: 0;
  color: var(--color-text-main);
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.match-count {
  color: var(--color-primary);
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
}

.match-card {
  width: 100%;
  padding: var(--space-md) 0;
  border-top: 1px solid var(--color-border);
}

.match-card:first-child {
  border-top: 0;
}

.match-head {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: var(--space-sm);
}

.match-nickname {
  color: var(--color-text-main);
  font-size: 14px;
  font-weight: 600;
}

.match-quote {
  margin: 0 0 var(--space-sm);
  padding-left: var(--space-md);
  border-left: 2px solid var(--color-primary);
  color: var(--color-text-main);
  font-size: 14px;
  line-height: 1.6;
}

.match-comment {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

.match-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-sm);
  margin-top: var(--space-md);
}

.match-like-button {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-text-sub);
  cursor: pointer;
  padding: 6px 14px;
  font-size: 13px;
  white-space: nowrap;
}

.match-like-button:hover {
  color: #E53935;
  border-color: #E53935;
}

.match-like-button.liked {
  color: #FFFFFF;
  border-color: #E53935;
  background: #E53935;
}

.match-like-button:disabled {
  cursor: wait;
  opacity: 0.65;
}

.match-comments {
  display: grid;
  gap: var(--space-sm);
  margin-top: var(--space-md);
  padding: var(--space-md);
  border-radius: var(--radius-md);
  background: var(--color-background);
}

.match-comment-item {
  padding: var(--space-sm) 0;
  border-top: 1px solid var(--color-border);
}

.match-comment-item:first-of-type {
  border-top: 0;
}

.match-comment-meta {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: 4px;
  font-size: 13px;
}

.match-comment-item p {
  margin: 0;
  color: var(--color-text-main);
  font-size: 13px;
  line-height: 1.6;
}

.match-comment-form {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: var(--space-sm);
}

@media (max-width: 480px) {
  .match-section {
    padding: var(--space-lg);
  }

  .match-actions,
  .match-comment-form {
    grid-template-columns: 1fr;
  }

  .match-actions .btn,
  .match-actions .match-like-button,
  .match-comment-form .btn {
    width: 100%;
    justify-content: center;
  }
}
</style>
