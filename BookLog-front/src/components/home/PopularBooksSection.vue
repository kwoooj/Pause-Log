<!-- 주간 인기 도서 — 다크 카드 스타일 -->
<template>
  <section class="popular-section">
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
          <span class="rank-badge">{{ book.logCount ?? 0 }}</span>

          <!-- 책 제목 오버레이 -->
          <div class="cover-overlay">
            <span class="book-title-overlay">{{ book.title || '제목 정보 없음' }}</span>
          </div>

          <!-- 호버 상세 오버레이 (소개 + 태그) -->
          <div class="hover-overlay">
            <p class="hover-desc">{{ book.description || '소개 정보가 없습니다.' }}</p>
            <div v-if="book.keyword" class="hover-tags">
              <span
                v-for="tag in book.keyword.split(',').map(t => t.trim()).filter(Boolean).slice(0, 4)"
                :key="tag"
                class="hover-tag"
              ># {{ tag }}</span>
            </div>
          </div>
        </div>


      </button>
    </div>
  </section>
</template>

<script setup>
defineProps({
  books: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
});

const emit = defineEmits(['retry', 'select']);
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
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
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
  top: var(--space-sm);
  left: var(--space-sm);
  background: rgba(0, 0, 0, 0.65);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: var(--radius-sm);
  backdrop-filter: blur(4px);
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
  font-size: 13px;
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

/* ── 호버 상세 오버레이 ─────────────────────────────────────────── */
.hover-overlay {
  position: absolute;
  inset: 0;
  background: rgba(10, 10, 15, 0.88);
  backdrop-filter: blur(2px);
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  padding: 14px 12px;
  opacity: 0;
  transition: opacity 0.2s ease;
  border-radius: inherit;
}

.popular-book-card:hover .hover-overlay {
  opacity: 1;
}

.hover-desc {
  font-size: 11px;
  line-height: 1.6;
  color: #e4e4e7;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 6;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: keep-all;
}

.hover-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.hover-tag {
  font-size: 10px;
  font-weight: 600;
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 15%, transparent);
  border-radius: 99px;
  padding: 2px 7px;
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

