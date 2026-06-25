<template>
  <section class="page book-search-page">
    <div class="search-hero">
      <span class="search-eyebrow">Book Search</span>
      <h1 class="search-title">어떤 책을 찾고 있나요?</h1>

      <div class="search-bar-wrap">
        <svg class="search-icon" width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="11" cy="11" r="7" />
          <path d="m20 20-3.5-3.5" />
        </svg>
        <select v-model="queryType" class="search-type-select" aria-label="검색 조건">
          <option value="Keyword">전체</option>
          <option value="Title">책 이름</option>
          <option value="Author">저자</option>
          <option value="Publisher">출판사</option>
        </select>
        <input
          v-model="keyword"
          class="search-bar-input"
          placeholder="제목, 저자, ISBN으로 검색..."
          @keyup.enter="submitSearch"
        />
        <button class="btn primary search-bar-btn" :disabled="loading" @click="submitSearch">
          검색
        </button>
      </div>
    </div>

    <p v-if="error" class="error search-error">{{ error }}</p>

    <div v-if="loading" class="search-results">
      <div class="results-head">
        <span class="muted">책을 검색하는 중입니다...</span>
      </div>
      <article v-for="index in skeletonItems" :key="index" class="book-result-card skeleton-card">
        <div class="skeleton-cover" />
        <div class="book-result-info">
          <div class="skeleton-line title-line" />
          <div class="skeleton-line" />
          <div class="skeleton-line short-line" />
          <div class="skeleton-meta-row">
            <span class="skeleton-pill" />
            <span class="skeleton-pill short" />
          </div>
        </div>
      </article>
    </div>

    <div v-else-if="books.length" class="search-results">
      <div class="results-head">
        <strong>검색 결과</strong>
        <span class="muted">{{ totalCount || books.length }}권</span>
      </div>

      <article
        v-for="book in books"
        :key="book.isbn"
        class="book-result-card"
        @click="openBook(book)"
      >
        <img
          v-if="book.coverUrl"
          :src="book.coverUrl"
          :alt="book.title"
          class="book-result-cover"
        />
        <div v-else class="book-result-cover cover-empty">
          <svg width="26" height="26" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
            <path d="M4 4.5A2.5 2.5 0 0 1 6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15Z" />
          </svg>
        </div>

        <div class="book-result-info">
          <div class="book-result-title-row">
            <h2 class="book-result-title">{{ book.title }}</h2>
            <span
              v-if="bookStatus(book)"
              :class="['library-status-badge', statusClass(bookStatus(book))]"
            >
              {{ statusLabel(bookStatus(book)) }}
            </span>
          </div>
          <p class="book-result-author">{{ book.author || '저자 정보 없음' }}</p>
          <p class="book-result-publisher">{{ book.publisher || '출판사 정보 없음' }}</p>
          <div class="book-result-meta">
            <span>ISBN {{ book.isbn || '정보 없음' }}</span>
          </div>
        </div>
      </article>
    </div>

    <div v-else class="empty-search-state">
      <div class="empty-illustration" aria-hidden="true">
        <svg width="76" height="76" viewBox="0 0 80 80">
          <path d="M18 60.5A8.5 8.5 0 0 1 26.5 52H62" />
          <path d="M18 17.5A8.5 8.5 0 0 1 26.5 9H62v58H26.5A8.5 8.5 0 0 1 18 58.5v-41Z" />
          <path d="M31 24h20" />
          <path d="M31 34h14" />
          <circle cx="55" cy="52" r="8" />
          <path d="m61 58 7 7" />
        </svg>
      </div>
      <strong>{{ hasSearchQuery ? '검색 결과가 없습니다.' : '찾고 싶은 책을 검색해 보세요.' }}</strong>
      <p class="muted">
        {{ hasSearchQuery ? '검색어를 바꾸거나 전체 검색으로 다시 시도해 보세요.' : '제목, 저자, ISBN을 입력하면 관련 도서를 보여드립니다.' }}
      </p>
    </div>

    <div v-if="!loading && totalPages > 1" class="pagination-row">
      <button
        v-for="p in totalPages"
        :key="p"
        :class="['page-btn', { active: p === currentPage }]"
        @click="changePage(p)"
      >
        {{ p }}
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { fetchLibrary, registerBook, searchBooks } from '../../api/book';
import { useAuthStore } from '../../stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const keyword = ref('');
const queryType = ref('Keyword');
const books = ref([]);
const libraryBooks = ref([]);
const currentPage = ref(1);
const totalCount = ref(0);
const totalPages = computed(() => Math.min(Math.ceil(totalCount.value / 10), 10));
const loading = ref(false);
const error = ref('');
const skeletonItems = [1, 2, 3, 4];

const allowedQueryTypes = ['Keyword', 'Title', 'Author', 'Publisher'];
let latestRequestId = 0;
let libraryLoaded = false;

const hasSearchQuery = computed(() => String(route.query.q ?? '').trim().length > 0);

const normalizedIsbn = (value) => String(value ?? '').replaceAll('-', '').trim();

const libraryStatusMap = computed(() => {
  const map = new Map();
  libraryBooks.value.forEach((item) => {
    const isbn = normalizedIsbn(item.isbn);
    if (isbn) map.set(isbn, item.status);
  });
  return map;
});

const bookStatus = (book) => libraryStatusMap.value.get(normalizedIsbn(book.isbn));

const statusLabel = (status) => ({
  WISH: '읽고 싶어요',
  READING: '읽는 중',
  COMPLETED: '다 읽었어요',
}[status] ?? status ?? '');

const statusClass = (status) => ({
  WISH: 'status-wish',
  READING: 'status-reading',
  COMPLETED: 'status-completed',
}[status] ?? 'status-wish');

const loadLibrarySnapshot = async () => {
  if (libraryLoaded || !authStore.isLoggedIn) return;
  try {
    const { data } = await fetchLibrary();
    libraryBooks.value = Array.isArray(data) ? data : [];
    libraryLoaded = true;
  } catch {
    libraryBooks.value = [];
  }
};

const submitSearch = () => {
  if (!authStore.isLoggedIn) {
    router.push('/login');
    return;
  }
  const q = keyword.value.trim();
  if (!q) {
    router.push({ path: '/book' });
    return;
  }

  router.push({
    path: '/book',
    query: {
      q,
      queryType: queryType.value,
      page: '1',
    },
  });
};

const loadBooksFromRoute = async () => {
  const q = String(route.query.q ?? '').trim();
  const requestedType = String(route.query.queryType ?? 'Keyword');
  const requestedPage = Math.max(Number.parseInt(route.query.page, 10) || 1, 1);

  keyword.value = q;
  queryType.value = allowedQueryTypes.includes(requestedType)
    ? requestedType
    : 'Keyword';

  if (q && !authStore.isLoggedIn) {
    router.push('/login');
    return;
  }

  if (!q) {
    latestRequestId += 1;
    books.value = [];
    totalCount.value = 0;
    currentPage.value = 1;
    loading.value = false;
    error.value = '';
    return;
  }

  const requestId = ++latestRequestId;
  loading.value = true;
  error.value = '';
  await loadLibrarySnapshot();

  try {
    const { data } = await searchBooks(q, requestedPage, queryType.value);
    if (requestId !== latestRequestId) return;

    books.value = data.items ?? data ?? [];
    totalCount.value = data.totalCount ?? books.value.length;
    currentPage.value = requestedPage;
  } catch (requestError) {
    if (requestId !== latestRequestId) return;
    books.value = [];
    totalCount.value = 0;
    currentPage.value = requestedPage;
    error.value = requestError.response?.data?.message || '책 검색에 실패했습니다.';
  } finally {
    if (requestId === latestRequestId) loading.value = false;
  }
};

const changePage = (page) => {
  router.push({
    path: '/book',
    query: {
      q: keyword.value.trim(),
      queryType: queryType.value,
      page: String(page),
    },
  });
};

watch(
  () => [route.query.q, route.query.queryType, route.query.page],
  loadBooksFromRoute,
  { immediate: true },
);

const openBook = async (book) => {
  if (!authStore.isLoggedIn) {
    alert('책 상세 정보는 로그인 후 확인할 수 있습니다.');
    router.push('/login');
    return;
  }
  try {
    await registerBook(book);
    await loadLibrarySnapshot();
    router.push(`/book/${book.isbn}`);
  } catch (err) {
    error.value = err.response?.data?.message || '책 상세 정보를 준비하지 못했습니다.';
  }
};
</script>

<style scoped>
.book-search-page {
  max-width: 920px;
}

.search-hero {
  text-align: center;
  padding: var(--space-2xl) 0 var(--space-xl);
}

.search-eyebrow {
  display: block;
  margin-bottom: 8px;
  color: var(--color-primary);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.search-title {
  margin: 0 0 var(--space-xl);
  color: var(--color-text-main);
  font-family: var(--font-serif);
  font-size: 32px;
  font-weight: 700;
}

.search-bar-wrap {
  display: flex;
  align-items: center;
  max-width: 640px;
  margin: 0 auto;
  padding: 6px 6px 6px 18px;
  border: 2px solid var(--color-border);
  border-radius: 40px;
  background: var(--color-surface);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.07);
  transition: border-color 0.15s, box-shadow 0.15s;
}

.search-bar-wrap:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 8px 28px rgba(77, 182, 172, 0.15);
}

.search-icon {
  flex: 0 0 auto;
  color: var(--color-text-sub);
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.search-type-select {
  flex: 0 0 auto;
  width: 92px;
  margin-left: var(--space-sm);
  border: none;
  border-right: 1px solid var(--color-border);
  border-radius: 0;
  background: transparent;
  color: var(--color-text-sub);
  font-size: 13px;
  outline: none;
}

.search-bar-input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  padding: 0 var(--space-md);
  background: transparent;
  color: var(--color-text-main);
  font-size: 15px;
}

.search-bar-btn {
  flex-shrink: 0;
  border-radius: 32px;
  padding: 8px 20px;
}

.search-error {
  max-width: 640px;
  margin: 0 auto var(--space-md);
}

.search-results {
  display: grid;
  gap: var(--space-md);
}

.results-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-md);
  margin-bottom: 2px;
  font-size: 14px;
}

.book-result-card {
  display: flex;
  gap: var(--space-md);
  padding: var(--space-md) var(--space-lg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  cursor: pointer;
  transition: box-shadow 0.15s, border-color 0.15s, transform 0.15s;
}

.book-result-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 4px 16px rgba(77, 182, 172, 0.12);
  transform: translateY(-1px);
}

.book-result-cover {
  width: 64px;
  height: 90px;
  flex-shrink: 0;
  border-radius: var(--radius-sm);
  object-fit: cover;
  background: var(--color-muted);
}

.cover-empty {
  display: grid;
  place-items: center;
  color: var(--color-text-sub);
}

.cover-empty svg,
.empty-illustration svg {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.book-result-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 4px;
}

.book-result-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-sm);
}

.book-result-title {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: var(--color-text-main);
  font-size: 15px;
  font-weight: 700;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.book-result-author,
.book-result-publisher {
  margin: 0;
  overflow: hidden;
  color: var(--color-text-sub);
  font-size: 13px;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.book-result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-sm);
  margin-top: 4px;
  color: var(--color-text-disabled);
  font-size: 12px;
}

.library-status-badge {
  flex: 0 0 auto;
  padding: 3px 8px;
  border-radius: var(--radius-sm);
  font-size: 12px;
  font-weight: 600;
}

.library-status-badge.status-wish {
  background: #F1F8E9;
  color: #558B2F;
}

.library-status-badge.status-reading {
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
}

.library-status-badge.status-completed {
  background: #E3F2FD;
  color: #1976D2;
}

.empty-search-state {
  display: grid;
  justify-items: center;
  gap: var(--space-sm);
  padding: var(--space-2xl) var(--space-md);
  text-align: center;
}

.empty-search-state strong {
  color: var(--color-text-main);
  font-size: 17px;
}

.empty-search-state p {
  margin: 0;
  font-size: 14px;
}

.empty-illustration {
  display: grid;
  place-items: center;
  width: 112px;
  height: 112px;
  margin-bottom: var(--space-sm);
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
}

.skeleton-card {
  cursor: default;
  pointer-events: none;
}

.skeleton-cover,
.skeleton-line,
.skeleton-pill {
  position: relative;
  overflow: hidden;
  background: var(--color-muted);
}

.skeleton-cover::after,
.skeleton-line::after,
.skeleton-pill::after {
  position: absolute;
  inset: 0;
  content: '';
  transform: translateX(-100%);
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.55), transparent);
  animation: skeleton-shimmer 1.15s infinite;
}

.skeleton-cover {
  width: 64px;
  height: 90px;
  flex-shrink: 0;
  border-radius: var(--radius-sm);
}

.skeleton-line {
  width: 70%;
  height: 12px;
  border-radius: 999px;
}

.skeleton-line.title-line {
  width: 84%;
  height: 15px;
}

.skeleton-line.short-line {
  width: 42%;
}

.skeleton-meta-row {
  display: flex;
  gap: var(--space-sm);
  margin-top: 8px;
}

.skeleton-pill {
  width: 90px;
  height: 20px;
  border-radius: 999px;
}

.skeleton-pill.short {
  width: 64px;
}

@keyframes skeleton-shimmer {
  to {
    transform: translateX(100%);
  }
}

.pagination-row {
  display: flex;
  gap: 8px;
  justify-content: center;
  margin-top: 24px;
}

.page-btn {
  width: 36px;
  height: 36px;
  border: 1.5px solid var(--color-border);
  border-radius: 50%;
  background: var(--color-surface);
  color: var(--color-text-main);
  font-size: 14px;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, color 0.15s;
}

.page-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.page-btn.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: #fff;
}

@media (max-width: 720px) {
  .search-hero {
    padding-top: var(--space-xl);
  }

  .search-title {
    font-size: 24px;
  }

  .search-bar-wrap {
    display: grid;
    grid-template-columns: auto 1fr;
    gap: var(--space-sm);
    padding: var(--space-md);
    border-radius: var(--radius-lg);
  }

  .search-type-select {
    grid-column: 1 / -1;
    width: 100%;
    margin-left: 0;
    padding-bottom: var(--space-xs);
    border-right: none;
    border-bottom: 1px solid var(--color-border);
  }

  .search-bar-input {
    padding: 0;
  }

  .search-bar-btn {
    grid-column: 1 / -1;
    width: 100%;
    justify-content: center;
  }

  .book-result-card {
    padding: var(--space-md);
  }
}
</style>
