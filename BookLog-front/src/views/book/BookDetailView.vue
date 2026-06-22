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
        <div v-if="logs.length === 0" class="empty-state">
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
            <span>♥ {{ log.likeCount ?? 0 }}</span>
            <span>✉ {{ log.commentCount ?? 0 }}</span>
          </div>
          <p class="log-card-quote">{{ log.quotedText }}</p>
          <p class="log-card-comment muted">{{ log.comment }}</p>
        </article>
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
            <span>♥ {{ log.likeCount ?? 0 }}</span>
          </div>
          <p class="log-card-quote">{{ log.quotedText }}</p>
          <p class="log-card-comment muted">{{ log.comment }}</p>
        </article>
      </div>
    </template>
  </section>
</template>

<script setup>
import { onMounted, ref, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getBookDetail, addBookToLibrary, updateLibraryBook } from '../../api/book';
import { fetchBookLogs } from '../../api/pauselog';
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

const loadLogs = async () => {
  try {
    const { data } = await fetchBookLogs(isbn.value);
    logs.value = Array.isArray(data) ? data : (data?.content ?? []);
  } catch {
    logs.value = [];
  }
};

const loadTopLogs = async () => {
  try {
    // /logs/top 엔드포인트 없음 → 전체 로그 가져와서 좋아요 순 상위 5개
    const { data } = await fetchBookLogs(isbn.value, 1, 100);
    const all = Array.isArray(data) ? data : (data?.content ?? []);
    topLogs.value = [...all]
      .sort((a, b) => (b.likes ?? b.likeCount ?? 0) - (a.likes ?? a.likeCount ?? 0))
      .slice(0, 5);
  } catch {
    topLogs.value = [];
  }
};

const setStatus = async (status) => {
  try {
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

onMounted(async () => {
  await loadBook();
  await Promise.allSettled([loadUserBook(), loadLogs(), loadTopLogs()]);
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
