<template>
  <section class="bookshelf-card">
    <div class="shelf-section-head">
      <span class="shelf-eyebrow">Bookshelf</span>
      <h2 class="section-title">나의 책장</h2>
    </div>

    <!-- 로딩 -->
    <p v-if="loading" class="shelf-state muted">책장을 불러오는 중...</p>

    <!-- 빈 서재 -->
    <div v-else-if="books.length === 0" class="shelf-state">
      <p class="muted">서재에 담긴 책이 없습니다.</p>
      <router-link to="/book" class="btn outline small">도서 추가하기</router-link>
    </div>

    <!-- 책장 -->
    <div v-else class="shelf-wrap">
      <div class="shelf-books">
        <button
          v-for="book in books"
          :key="book.userBookId"
          class="spine"
          :class="{ selected: book.isbn === selectedIsbn }"
          :style="spineStyle(book)"
          :data-title="book.title"
          :data-wide="spineWidth(book) >= 28 ? 'true' : 'false'"
          :title="book.title"
          @click="$emit('select', book.isbn)"
        />
      </div>
      <div class="shelf-line" />
    </div>

    <!-- 선택된 책 독서 기록 -->
    <transition name="fade">
      <div v-if="selectedIsbn && selectedBook" class="selected-book-logs">
        <div class="selected-header">
          <div class="selected-info">
            <h3 class="selected-title">{{ selectedBook.title }}</h3>
            <span class="selected-author muted">{{ selectedBook.author }}</span>
          </div>
          <button class="close-btn" @click="$emit('select', selectedIsbn)">✕</button>
        </div>

        <p v-if="logs.length === 0" class="muted" style="padding: var(--space-md) 0">
          이 책의 독서 기록이 없습니다.
        </p>
        <ul v-else class="activity-list">
          <li
            v-for="log in logs"
            :key="log.id"
            class="activity-item"
            @click="$router.push(`/pauselog/${log.id}`)"
          >
            <span class="activity-dot" />
            <div class="activity-content">
              <span class="activity-desc">{{ log.description }}</span>
              <p v-if="log.quotedText" class="activity-quote">"{{ log.quotedText }}"</p>
              <p v-if="log.comment" class="activity-comment muted">{{ log.comment }}</p>
            </div>
            <span class="activity-date muted">{{ log.date }}</span>
          </li>
        </ul>
      </div>
    </transition>
  </section>
</template>

<script setup>
import { computed } from 'vue';

const props = defineProps({
  books:        { type: Array,  default: () => [] },
  loading:      { type: Boolean, default: false },
  selectedIsbn: { type: String,  default: '' },
  logs:         { type: Array,  default: () => [] },
});

defineEmits(['select']);

// ── 색상 팔레트 ────────────────────────────────────────────────────
const PALETTE = [
  '#A8C5DA', '#B5CADA', '#C4B5D4', '#D4B5B5',
  '#B5D4C4', '#D4CDB5', '#C9B5D4', '#B5D4D4',
];

const spineColor = (isbn) => {
  const seed = parseInt((isbn ?? '00').slice(-2), 10);
  return PALETTE[seed % PALETTE.length];
};

// ── 두께 계산: effectiveTotalPages 기준 18~56px ─────────────────
const spineWidth = (book) => {
  const pages = (book.effectiveTotalPages > 0)
    ? book.effectiveTotalPages
    : (book.totalPages ?? 0);
  return Math.min(56, Math.max(18, Math.round(pages / 8)));
};

const spineStyle = (book) => ({
  width: `${spineWidth(book)}px`,
  background: spineColor(book.isbn),
});

// ── 선택된 책 객체 ─────────────────────────────────────────────────
const selectedBook = computed(() =>
  props.books.find(b => b.isbn === props.selectedIsbn) ?? null,
);
</script>

<style scoped>
/* ── 카드 컨테이너 ────────────────────────────────────────────────── */
.bookshelf-card {
  padding: var(--space-lg) var(--space-xl);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  margin-bottom: var(--space-lg);
}

.shelf-section-head {
  margin-bottom: var(--space-md);
}

.shelf-eyebrow {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
  margin-bottom: 4px;
}

.section-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 17px;
  font-weight: 700;
  margin: 0;
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}

.shelf-state {
  padding: var(--space-md) 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

/* ── 책장 레이아웃 ────────────────────────────────────────────────── */
.shelf-wrap {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.shelf-books {
  display: flex;
  align-items: flex-end;
  gap: 3px;
  min-height: 120px;
  overflow-x: auto;
  padding: 0 4px;
  scrollbar-width: thin;
  scrollbar-color: var(--color-border) transparent;
}

.shelf-books::-webkit-scrollbar {
  height: 4px;
}
.shelf-books::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 2px;
}

/* ── 책 등(spine) ─────────────────────────────────────────────────── */
.spine {
  height: 100px;
  flex-shrink: 0;
  border: none;
  border-radius: 2px 0 0 2px;
  cursor: pointer;
  position: relative;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  padding: 0;
}

.spine:hover {
  transform: translateY(-8px);
  box-shadow: 2px -2px 10px rgba(0, 0, 0, 0.2);
  z-index: 1;
}

.spine.selected {
  transform: translateY(-12px);
  box-shadow: 2px -4px 14px rgba(0, 0, 0, 0.28);
  outline: 2px solid var(--color-primary);
  outline-offset: 1px;
  z-index: 2;
}

/* 세로 제목 텍스트 — 두께 28px 이상인 책만 표시 */
.spine::after {
  content: attr(data-title);
  position: absolute;
  bottom: 10px;
  left: 50%;
  transform: translateX(-50%) rotate(-90deg);
  white-space: nowrap;
  font-size: 9px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.9);
  pointer-events: none;
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: none;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

.spine[data-wide='true']::after {
  display: block;
}

/* ── 선반 라인 ────────────────────────────────────────────────────── */
.shelf-line {
  height: 10px;
  background: linear-gradient(
    to bottom,
    color-mix(in srgb, var(--color-border) 120%, #000 10%) 0%,
    var(--color-border) 60%,
    transparent 100%
  );
  border-radius: 0 0 3px 3px;
  box-shadow: 0 3px 6px rgba(0, 0, 0, 0.1);
}

/* ── 선택된 책 로그 ───────────────────────────────────────────────── */
.selected-book-logs {
  margin-top: var(--space-lg);
  border-top: 1px solid var(--color-border);
  padding-top: var(--space-md);
}

.selected-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-md);
}

.selected-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.selected-title {
  font-size: 15px;
  font-weight: 600;
  margin: 0;
  color: var(--color-text-main);
}

.selected-author {
  font-size: 13px;
}

.close-btn {
  background: none;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--color-text-sub);
  cursor: pointer;
  flex-shrink: 0;
  transition: border-color 0.15s, color 0.15s;
}

.close-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

/* ── 독서 기록 목록 (MyPageMainView와 동일 스타일) ─────────────────── */
.activity-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.activity-item {
  display: flex;
  align-items: flex-start;
  gap: var(--space-md);
  padding: var(--space-md) var(--space-sm);
  border-bottom: 1px solid var(--color-border);
  cursor: pointer;
  border-radius: var(--radius-md);
  transition: background 0.12s;
}

.activity-item:hover {
  background: var(--color-muted);
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary);
  margin-top: 6px;
  flex-shrink: 0;
}

.activity-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.activity-desc {
  font-size: 14px;
  font-weight: 500;
}

.activity-quote {
  font-size: 13px;
  color: var(--color-primary);
  border-left: 2px solid var(--color-primary);
  padding-left: 8px;
  margin: 2px 0 0;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.activity-comment {
  font-size: 13px;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.activity-date {
  font-size: 12px;
  white-space: nowrap;
  flex-shrink: 0;
}

/* ── fade 트랜지션 ────────────────────────────────────────────────── */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

/* ── 작은 버튼 ────────────────────────────────────────────────────── */
.btn.small {
  padding: 6px 14px;
  font-size: 13px;
  align-self: flex-start;
}
</style>
