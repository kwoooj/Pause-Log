<template>
  <section class="page">
    <h1 class="page-title">책 검색</h1>
    <div class="toolbar">
      <input v-model="keyword" class="input" placeholder="제목이나 저자를 입력하세요" @keyup.enter="loadBooks" />
      <button class="btn primary" :disabled="loading" @click="loadBooks">검색</button>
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
          <small>{{ book.publisher }}</small>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { searchBooks, registerBook } from '../../api/book';
import { useAuthStore } from '../../stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const keyword = ref('');
const books = ref([]);
const loading = ref(false);
const error = ref('');

const loadBooks = async () => {
  if (!keyword.value.trim()) return;
  loading.value = true;
  error.value = '';
  try {
    const { data } = await searchBooks(keyword.value.trim());
    books.value = data;
  } catch (err) {
    error.value = err.response?.data?.message || '책 검색에 실패했습니다.';
  } finally {
    loading.value = false;
  }
};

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
</style>
