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
      <!-- 두 기존 요소를 다음 코드로 교체해 API가 아니라 URL만 변경한다. -->
      <input
        v-model="keyword"
        class="input"
        placeholder="검색어를 입력하세요"
        @keyup.enter="submitSearch"
      />
      <button class="btn primary" :disabled="loading" @click="submitSearch">검색</button>
      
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

    <div v-if="totalPages > 1" class="pagination">
      <!-- 기존 버튼의 @click="loadBooks(p)"를 @click="changePage(p)"로 교체한다.
      watcher가 변경된 URL의 page를 읽어 검색 API를 호출한다. -->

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
import { ref, computed, watch } from 'vue';
// [5단계 적용 위치: Vue import]
// 실제 적용 시 onMounted를 제거하고 아래 import로 교체한다.
// [정적 로직 검사 결과] immediate watch가 최초 URL 복원까지 담당하므로 onMounted가 필요하지 않다.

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

// [5단계 적용 위치: 기존 loadBooks, onMounted, route.query.q watch 전체]
// 실제 적용 시 기존 세 블록을 제거하고 아래 URL 중심 검색 로직으로 교체한다.
const allowedQueryTypes = ['Keyword', 'Title', 'Author', 'Publisher'];
let latestRequestId = 0;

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

  try {
    const { data } = await searchBooks(q, requestedPage, queryType.value);
    if (requestId !== latestRequestId) return;

    books.value = data.items ?? data ?? [];
    totalCount.value = data.totalCount ?? 0;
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
// [정적 로직 검사 결과]
// - URL의 q, queryType, page를 검색 상태의 단일 기준으로 사용한다.
// - 빈 검색어는 진행 중인 이전 요청 ID도 무효화해 늦은 응답이 빈 화면을 다시 덮지 못하게 한다.
// - 새 검색어와 검색 유형은 1페이지로 초기화되고 페이지 버튼은 URL만 변경한다.
// - 허용되지 않은 queryType과 1 미만 또는 숫자가 아닌 page를 안전한 기본값으로 처리한다.
// - latestRequestId가 오래된 연속 검색 응답의 상태 반영을 차단한다.
// [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공했으며 제안 함수와 template 이벤트 이름이 일치함을 확인했다.


const openBook = async (book) => {
  if (!authStore.isLoggedIn) {
    alert('책 상세 정보는 로그인 후 확인할 수 있습니다.');
    router.push('/login');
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
.book-info strong {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.book-info span {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  color: var(--color-text-sub);
}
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
