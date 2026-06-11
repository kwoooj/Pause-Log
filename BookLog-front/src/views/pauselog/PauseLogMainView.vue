<template>
  <section class="page">
    <h1 class="page-title">퍼즈 로그</h1>

    <div class="toolbar">
      <input v-model="isbn" class="input" placeholder="ISBN으로 공개 로그 조회" @keyup.enter="loadBookLogs" />
      <button class="btn primary" @click="loadBookLogs">조회</button>
      <button class="btn" @click="loadMyLogs">내 기록</button>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-if="loading" class="muted">기록을 불러오는 중입니다...</p>

    <div class="grid">
      <article v-for="log in logs" :key="log.logId" class="card card-pad log-card" @click="router.push(`/pauselog/${log.logId}`)">
        <div class="log-head">
          <strong>{{ log.nickname || log.userId }}</strong>
          <span class="muted">p.{{ log.pageNum }} · {{ log.isbn }}</span>
        </div>
        <blockquote>{{ log.quotedText }}</blockquote>
        <p>{{ log.comment }}</p>
      </article>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { fetchBookLogs, fetchMyLogs } from '../../api/pauselog';

const router = useRouter();
const isbn = ref('');
const logs = ref([]);
const loading = ref(false);
const error = ref('');

const run = async (loader) => {
  loading.value = true;
  error.value = '';
  try {
    const { data } = await loader();
    logs.value = data;
  } catch (err) {
    error.value = err.response?.data?.message || '기록을 불러오지 못했습니다.';
  } finally {
    loading.value = false;
  }
};

const loadBookLogs = () => {
  if (!isbn.value.trim()) return;
  run(() => fetchBookLogs(isbn.value.trim()));
};

const loadMyLogs = () => run(() => fetchMyLogs());
</script>

<style scoped>
.log-card {
  cursor: pointer;
}
.log-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
}
blockquote {
  margin: 12px 0;
  padding-left: 14px;
  border-left: 3px solid var(--color-primary);
  color: var(--color-primary-dark);
  font-weight: 700;
}
</style>
