<template>
  <section class="page">
    <p v-if="loading" class="muted">기록을 불러오는 중입니다...</p>
    <p v-if="error" class="error">{{ error }}</p>

    <article v-if="log" class="card card-pad detail">
      <div class="log-head">
        <strong>{{ log.nickname || log.userId }}</strong>
        <span class="muted">p.{{ log.pageNum }} · {{ log.isbn }}</span>
      </div>
      <blockquote>{{ log.quotedText }}</blockquote>
      <p>{{ log.comment }}</p>
      <button class="btn primary" @click="likeLog">좋아요 {{ likeCount }}</button>
    </article>

    <section class="two-col">
      <div class="card card-pad">
        <h2>댓글</h2>
        <form class="comment-form" @submit.prevent="submitComment">
          <input v-model="comment" class="input" placeholder="댓글을 입력하세요" />
          <button class="btn primary">등록</button>
        </form>
        <div v-for="item in comments" :key="item.commentId" class="comment">
          <strong>{{ item.nickname || item.userId }}</strong>
          <p>{{ item.content }}</p>
        </div>
      </div>

      <div class="card card-pad">
        <h2>AI 유사 기록</h2>
        <div v-if="!matches.length" class="muted">아직 연결된 유사 기록이 없습니다.</div>
        <article v-for="match in matches" :key="match.matchId" class="match">
          <strong>{{ match.matchedNickname }}</strong>
          <span>{{ Math.round(match.similarityScore * 100) }}%</span>
          <blockquote>{{ match.matchedQuotedText }}</blockquote>
          <p>{{ match.matchedReason }}</p>
        </article>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { addComment, fetchAiMatches, fetchComments, fetchLogDetail, toggleLogLike } from '../../api/pauselog';

const route = useRoute();
const log = ref(null);
const comments = ref([]);
const matches = ref([]);
const comment = ref('');
const likeCount = ref(0);
const loading = ref(false);
const error = ref('');

const logId = () => route.params.logId;

const loadAll = async () => {
  loading.value = true;
  error.value = '';
  try {
    const [logResponse, commentsResponse, matchesResponse] = await Promise.all([
      fetchLogDetail(logId()),
      fetchComments(logId()),
      fetchAiMatches(logId()),
    ]);
    log.value = logResponse.data;
    comments.value = commentsResponse.data;
    matches.value = matchesResponse.data;
  } catch (err) {
    error.value = err.response?.data?.message || '기록 정보를 불러오지 못했습니다.';
  } finally {
    loading.value = false;
  }
};

const submitComment = async () => {
  if (!comment.value.trim()) return;
  try {
    const { data } = await addComment(logId(), comment.value.trim());
    comments.value.push(data);
    comment.value = '';
  } catch (err) {
    alert(err.response?.data?.message || '댓글 등록에 실패했습니다.');
  }
};

const likeLog = async () => {
  try {
    const { data } = await toggleLogLike(logId());
    likeCount.value = data.totalCount;
  } catch (err) {
    alert(err.response?.data?.message || '좋아요 처리에 실패했습니다.');
  }
};

onMounted(loadAll);
</script>

<style scoped>
.detail {
  margin-bottom: 18px;
}
.log-head,
.match {
  display: grid;
  gap: 6px;
}
blockquote {
  margin: 12px 0;
  padding-left: 14px;
  border-left: 3px solid var(--color-primary);
  color: var(--color-primary-dark);
  font-weight: 700;
}
.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.comment-form {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 8px;
}
.comment,
.match {
  padding: 12px 0;
  border-top: 1px solid var(--color-border);
}
@media (max-width: 780px) {
  .two-col,
  .comment-form {
    grid-template-columns: 1fr;
  }
}
</style>
