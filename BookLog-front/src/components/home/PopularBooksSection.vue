<!-- 주간 인기 도서 — 다크 카드 스타일 -->
<template>
  <section class="popular-section" @mouseleave="activeBook = null">
    <div class="section-head">
      <div class="section-head-text">
        <span class="section-eyebrow">Weekly Picks</span>
        <h2 class="section-title">이번 주 가장 많이 머문 책</h2>
      </div>
    </div>

    <p v-if="loading" class="state-message">인기 도서를 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error-msg">
      <p>{{ error }}</p>
      <button type="button" class="btn outline" @click="emit('retry')">다시 시도</button>
    </div>
    <p v-else-if="books.length === 0" class="state-message">
      최근 일주일 동안 작성된 독서 로그가 없습니다.
    </p>

    <div v-else class="popular-books">
      <button
        v-for="(book, index) in books"
        :key="book.isbn"
        type="button"
        class="popular-book-card"
        @mouseenter="activeBook = book"
        @focus="activeBook = book"
        @click="emit('select', book.isbn)"
      >
        <!-- 표지 -->
        <div class="cover-wrap">
          <img
            v-if="book.coverUrl"
            :src="book.coverUrl"
            :alt="`${book.title || '도서'} 표지`"
            class="popular-cover"
          />
          <div v-else class="popular-cover cover-empty" />

          <!-- 로그 수 뱃지 -->
          <span class="rank-badge"><span>{{ book.logCount ?? 0 }}</span></span>

          <!-- 책 제목 오버레이 -->
          <div class="cover-overlay">
            <span class="book-title-overlay">{{ book.title || '제목 정보 없음' }}</span>
          </div>
        </div>
      </button>
    </div>

    <article v-if="activeBook" class="book-detail-panel">
      <div class="book-detail-meta">
        <span>{{ activeBook.author || '작가 정보 없음' }}</span>
        <span>{{ activeBook.logCount ?? 0 }} logs</span>
      </div>
      <h3>{{ activeBook.title || '제목 정보 없음' }}</h3>
      <p>{{ activeBook.description || '소개 정보가 없습니다.' }}</p>
      <div v-if="activeBook.keyword" class="book-detail-tags">
        <span
          v-for="tag in activeBook.keyword.split(',').map(t => t.trim()).filter(Boolean).slice(0, 4)"
          :key="tag"
        ># {{ tag }}</span>
      </div>
    </article>
  </section>
</template>

<script setup>
import { ref } from 'vue';

defineProps({
  books: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
});

const emit = defineEmits(['retry', 'select']);
const activeBook = ref(null);
</script>

<style scoped>
/* ── 섹션 레이아웃 ──────────────────────────────────────────────── */
.popular-section {
  margin-bottom: var(--space-xl);
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

.section-head-text {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.section-eyebrow {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
}

.section-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}


/* ── 상태 메시지 ────────────────────────────────────────────────── */
.state-message {
  padding: var(--space-lg);
  text-align: center;
  color: var(--color-text-sub);
}

.error-msg {
  color: var(--color-danger);
}

/* ── 그리드 ─────────────────────────────────────────────────────── */
.popular-books {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-md);
}

/* ── 카드 ───────────────────────────────────────────────────────── */
.popular-book-card {
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  text-align: left;
}

.cover-wrap {
  position: relative;
  border-radius: var(--radius-md);
  overflow: hidden;
  aspect-ratio: 2 / 3;
  background: #27272A;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

/* ── 표지 이미지 ────────────────────────────────────────────────── */
.popular-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-empty {
  width: 100%;
  height: 100%;
  background: #2A2A2E;
}

/* ── 로그 수 뱃지 ───────────────────────────────────────────────── */
.rank-badge {
  position: absolute;
  top: 0;
  left: 10px;
  width: 30px;
  min-height: 38px;
  padding: 7px 4px 12px;
  background: rgba(24, 24, 27, 0.86);
  color: #fff;
  font-size: 12px;
  font-weight: 800;
  line-height: 1;
  text-align: center;
  border-radius: 0 0 2px 2px;
  box-shadow: 0 6px 14px rgba(0,0,0,0.18);
  font-variant-numeric: tabular-nums;
}

.rank-badge > span {
  position: relative;
  z-index: 1;
}

.rank-badge::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  width: 0;
  height: 0;
  margin: auto;
  border-left: 15px solid rgba(24, 24, 27, 0.86);
  border-right: 15px solid rgba(24, 24, 27, 0.86);
  border-bottom: 10px solid transparent;
}

/* ── 제목 오버레이 ──────────────────────────────────────────────── */
.cover-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: var(--space-md) var(--space-sm) var(--space-sm);
  background: linear-gradient(to top, rgba(0, 0, 0, 0.72) 0%, transparent 100%);
}

.book-title-overlay {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #F4F4F5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}


/* ── 호버 ───────────────────────────────────────────────────────── */
.popular-book-card:hover .cover-wrap {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.book-detail-panel {
  margin-top: var(--space-lg);
  padding: var(--space-lg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
}

.book-detail-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-sm);
  margin-bottom: var(--space-sm);
  color: var(--color-text-sub);
  font-size: 12px;
  font-weight: 600;
}

.book-detail-panel h3 {
  margin: 0 0 var(--space-sm);
  color: var(--color-text-main);
  font-size: 18px;
  font-weight: 700;
}

.book-detail-panel p {
  margin: 0;
  color: var(--color-text-sub);
  line-height: 1.7;
  word-break: keep-all;
}

.book-detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: var(--space-md);
}

.book-detail-tags span {
  font-size: 12px;
  font-weight: 700;
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 15%, transparent);
  border-radius: 99px;
  padding: 3px 8px;
  white-space: nowrap;
}

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 960px) {
  .popular-books {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 720px) {
  .popular-books {
    grid-template-columns: repeat(2, 1fr);
  }

  .section-head {
    align-items: flex-start;
    flex-direction: column;
    gap: var(--space-sm);
  }
}
</style>
