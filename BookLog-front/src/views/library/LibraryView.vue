<template>
  <section class="page">

    <!-- 툴바 -->
    <div class="library-toolbar">
      <h1 class="page-title" style="margin:0">Library</h1>
      <select v-model="sort" class="select" style="width:auto" @change="load">
        <option value="recent">최근 등록순</option>
        <option value="title">가나다순</option>
      </select>
    </div>

    <!-- 상태 필터 탭 -->
    <div class="tab-bar">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        :class="['tab-item', { active: filter === tab.value }]"
        @click="setFilter(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <!-- 도서 그리드 -->
    <div v-if="books.length > 0" class="library-grid">
      <article
        v-for="item in books"
        :key="item.userBookId"
        class="library-card"
        @click="router.push(`/book/${item.isbn}`)"
      >
        <!-- 커버 -->
        <div class="cover-wrap">
          <img
            :src="item.coverUrl || '/default-cover.png'"
            :alt="item.title"
            class="book-cover"
          />
          <!-- 호버 삭제 오버레이 -->
          <button
            class="delete-overlay"
            @click.stop="showDeleteConfirm = item.userBookId"
            title="삭제"
          >
            ✕
          </button>
        </div>

        <!-- 카드 정보 -->
        <div class="card-info">
          <strong class="card-title">{{ item.title }}</strong>
          <p class="card-author muted">{{ item.author }}</p>
          <span :class="['badge', badgeClass(item.status)]">
            {{ statusLabel(item.status) }}
          </span>
          <!-- 읽는 중: 진행률 바 -->
          <div v-if="item.status === 'READING'" class="progress-bar-track">
            <div
              class="progress-bar-fill"
              :style="{ width: `${item.progressRate ?? 0}%` }"
            />
          </div>
        </div>
      </article>
    </div>

    <!-- 빈 상태 -->
    <div v-else class="empty-state">
      <p>서재에 담긴 책이 없습니다.</p>
      <router-link to="/book" class="btn primary">첫 도서 추가하기</router-link>
    </div>

    <!-- 삭제 확인 모달 -->
    <div
      v-if="showDeleteConfirm"
      class="modal-overlay"
      @click.self="showDeleteConfirm = null"
    >
      <div class="modal card card-pad">
        <p class="modal-msg">서재에서 삭제하시겠습니까?</p>
        <div class="modal-actions">
          <button class="btn outline" @click="showDeleteConfirm = null">취소</button>
          <button class="btn danger" @click="removeBook(showDeleteConfirm)">삭제</button>
        </div>
      </div>
    </div>

  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';
import { removeLibraryBook } from '../../api/book';

const router = useRouter();
const books = ref([]);
const filter = ref('');
const sort = ref('recent');
const showDeleteConfirm = ref(null);

const tabs = [
  { value: '',          label: '전체' },
  { value: 'WISH',      label: '읽고 싶어요' },
  { value: 'READING',   label: '읽는 중' },
  { value: 'COMPLETED', label: '다 읽었어요' },
];

const statusLabel = (s) =>
  ({ WISH: '읽고 싶어요', READING: '읽는 중', COMPLETED: '다 읽었어요' }[s] ?? s);

const badgeClass = (s) =>
  ({ WISH: 'badge-muted', READING: 'badge-soft', COMPLETED: 'badge-success' }[s] ?? 'badge-muted');

const load = async () => {
  const params = { sort: sort.value };
  if (filter.value) params.status = filter.value;
  const { data } = await api.get('/library', { params });
  books.value = data;
};

const setFilter = (value) => {
  filter.value = value;
  load();
};

const removeBook = async (userBookId) => {
  await removeLibraryBook(userBookId);
  showDeleteConfirm.value = null;
  load();
};

onMounted(load);
</script>

<style scoped>
/* ── 툴바 ────────────────────────────────────────────────────────── */
.library-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

/* ── 도서 그리드 ─────────────────────────────────────────────────── */
.library-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: var(--space-md);
  margin-top: var(--space-md);
}

/* ── 도서 카드 ───────────────────────────────────────────────────── */
.library-card {
  position: relative;
  cursor: pointer;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  transition: box-shadow 0.15s;
}

.library-card:hover {
  box-shadow: var(--shadow-card);
}

.library-card:hover .delete-overlay {
  opacity: 1;
}

/* ── 커버 ────────────────────────────────────────────────────────── */
.cover-wrap {
  position: relative;
  overflow: hidden;
}

.book-cover {
  display: block;
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  background: var(--color-muted);
}

/* ── 삭제 오버레이 ───────────────────────────────────────────────── */
.delete-overlay {
  position: absolute;
  top: var(--space-sm);
  right: var(--space-sm);
  opacity: 0;
  transition: opacity 0.15s;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  border: none;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

/* ── 카드 정보 ───────────────────────────────────────────────────── */
.card-info {
  padding: var(--space-sm) var(--space-sm) var(--space-md);
  display: grid;
  gap: 4px;
}

.card-title {
  font-size: 14px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-author {
  margin: 0;
  font-size: 12px;
}

/* ── 진행률 바 ───────────────────────────────────────────────────── */
.progress-bar-track {
  height: 3px;
  background: var(--color-muted);
  border-radius: 2px;
  margin-top: 4px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: var(--color-primary);
  border-radius: 2px;
  transition: width 0.3s;
}

/* ── 삭제 확인 모달 ──────────────────────────────────────────────── */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.35);
  display: grid;
  place-items: center;
  z-index: 200;
}

.modal {
  width: min(320px, calc(100% - 32px));
}

.modal-msg {
  margin: 0 0 var(--space-md);
  font-weight: 600;
  font-size: 15px;
}

.modal-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: flex-end;
}

@media (max-width: 480px) {
  .library-toolbar {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-sm);
  }
}
</style>
