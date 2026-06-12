<template>
  <section class="page">
    <h1 class="page-title">책 검색</h1>
    <div class="toolbar">
      <select v-model="queryType" class="select query-type-select">
        <option value="Keyword">전체</option>
        <option value="Title">책 이름</option>
        <option value="Author">저자</option>
        <option value="Publisher">출판사</option>
      </select>
      <input v-model="keyword" class="input" placeholder="검색어를 입력하세요" @keyup.enter="() => loadBooks(1)" />
      <button class="btn primary" :disabled="loading" @click="() => loadBooks(1)">검색</button>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-if="loading" class="muted">책을 검색하는 중입니다...</p>

    <div v-if="books.length" class="book-grid">
      <article v-for="book in books" :key="book.isbn" class="card book-card" @click="openBook(book)">
        <img v-if="book.coverUrl" :src="book.coverUrl" :alt="book.title" />
        <div v-else class="cover-empty">No Image</div>
        <div class="book-info">
          <strong>{{ book.title }}</strong>
          <span>{{ book.author }}</span>
          <!--
            검색 결과 카드에서도 알라딘 원본 전체 페이지 수를 제목/저자 아래에 우선 표시한다.
            페이지 수가 0 이하이면 "전체 페이지 수 미확인"처럼 누락 상태를 보여준다.
          -->
          <small>
            전체 페이지:
            {{ (book.totalPages ?? 0) > 0 ? `${book.totalPages}쪽` : '미확인' }}
          </small>
          
          <small>{{ book.publisher }}</small>
        </div>
      </article>
    </div>

    <div v-if="totalPages > 1" class="pagination">
      <button
        v-for="p in totalPages"
        :key="p"
        :class="['page-btn', { active: p === currentPage }]"
        @click="loadBooks(p)"
      >
        {{ p }}
      </button>
    </div>
  </section>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { searchBooks, registerBook } from '../../api/book';
import { useAuthStore } from '../../stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const keyword = ref('');
const queryType = ref('Keyword');
const books = ref([]);
const currentPage = ref(1);
const totalCount = ref(0);
const totalPages = computed(() => Math.min(Math.ceil(totalCount.value / 10), 10));
const loading = ref(false);
const error = ref('');

const loadBooks = async (page = 1) => {
  if (!keyword.value.trim()) return;
  loading.value = true;
  error.value = '';
  try {
    const { data } = await searchBooks(keyword.value.trim(), page, queryType.value);
    books.value = data.items ?? data ?? [];
    totalCount.value = data.totalCount ?? 0;
    currentPage.value = page;
  } catch (err) {
    error.value = err.response?.data?.message || '책 검색에 실패했습니다.';
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  if (route.query.q) {
    keyword.value = route.query.q;
    loadBooks(1);
  }
});

watch(() => route.query.q, (q) => {
  if (q) {
    keyword.value = q;
    loadBooks(1);
  }
});

const openBook = async (book) => {
  if (!authStore.isLoggedIn) {
    alert('책 상세 정보는 로그인 후 확인할 수 있습니다.');
    router.push('/');
    return;
  }
  try {
    await registerBook(book);
    router.push(`/book/${book.isbn}`);
  } catch (err) {
    error.value = err.response?.data?.message || '책 상세 정보를 준비하지 못했습니다.';
  }
};
</script>

<style scoped>
.query-type-select {
  width: auto;
  flex-shrink: 0;
}

.book-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 16px;
}
.book-card {
  overflow: hidden;
  cursor: pointer;
}
.book-card img,
.cover-empty {
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  background: var(--color-muted);
}
.cover-empty {
  display: grid;
  place-items: center;
  color: var(--color-text-sub);
}
.book-info {
  display: grid;
  gap: 5px;
  padding: 12px;
}
.book-info span,
.book-info small {
  color: var(--color-text-sub);
}

.pagination {
  display: flex;
  gap: 8px;
  justify-content: center;
  margin-top: 24px;
}

.page-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 1.5px solid var(--color-border);
  background: var(--color-surface);
  font-size: 14px;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, color 0.15s;
}

.page-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.page-btn.active {
  background: var(--color-primary);
  color: #fff;
  border-color: var(--color-primary);
}
</style>
