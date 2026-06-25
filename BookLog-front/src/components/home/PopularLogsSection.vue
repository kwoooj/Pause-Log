<!-- 이번 주 인기 로그 — 좋아요를 가장 많이 받은 기록 카드 그리드 -->
<template>
  <section class="popular-logs-section">
    <div class="section-head">
      <div class="section-head-text">
        <span class="section-eyebrow">Top Logs</span>
        <h2 class="section-title">이번 주 인기 로그</h2>
      </div>
    </div>

    <p v-if="loading" class="state-message">인기 로그를 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error-msg">
      <p>{{ error }}</p>
      <button type="button" class="btn outline" @click="emit('retry')">다시 시도</button>
    </div>
    <p v-else-if="logs.length === 0" class="state-message">
      최근 일주일 동안 공감받은 로그가 없습니다.
    </p>

    <div v-else class="logs-grid">
      <button
        v-for="log in logs"
        :key="log.logId"
        type="button"
        class="log-card"
        @click="emit('select', log.logId)"
      >
        <!-- 인용구 -->
        <div class="log-quote-wrap">
          <span class="quotemark">&ldquo;</span>
          <p class="log-quote">{{ log.quotedText }}</p>
        </div>

        <!-- 하단 메타 -->
        <div class="log-footer">
          <div class="log-book-info">
            <span class="log-book-title">{{ log.bookTitle || '제목 없음' }}</span>
            <span class="log-book-author muted">{{ log.bookAuthor }}</span>
          </div>
          <div class="log-stats">
            <span class="like-badge">
              <svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor">
                <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5
                  2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09
                  C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5
                  c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/>
              </svg>
              {{ log.likeCount ?? 0 }}
            </span>
            <span class="log-nick muted">@{{ log.nickname || '알 수 없음' }}</span>
          </div>
        </div>
      </button>
    </div>
  </section>
</template>

<script setup>
defineProps({
  logs:    { type: Array,   default: () => [] },
  loading: { type: Boolean, default: false },
  error:   { type: String,  default: '' },
});

const emit = defineEmits(['retry', 'select']);
</script>

<style scoped>
/* ── 섹션 ───────────────────────────────────────────────────────── */
.popular-logs-section {
  margin-bottom: var(--space-xl);
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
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
.logs-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-md);
}

/* ── 카드 ───────────────────────────────────────────────────────── */
.log-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--space-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  padding: var(--space-lg);
  min-height: 180px;
  text-align: left;
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.15s;
}

.log-card:hover {
  box-shadow: var(--shadow-card);
  border-color: var(--color-primary);
  transform: translateY(-2px);
}

/* ── 인용구 ─────────────────────────────────────────────────────── */
.log-quote-wrap {
  display: flex;
  gap: var(--space-xs);
  flex: 1;
}

.quotemark {
  font-size: 36px;
  line-height: 0.9;
  color: var(--color-primary-soft);
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-style: italic;
  flex-shrink: 0;
  margin-top: -4px;
}

.log-quote {
  margin: 0;
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 14px;
  font-style: italic;
  line-height: 1.7;
  color: var(--color-text-main);
  word-break: keep-all;
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ── 하단 ───────────────────────────────────────────────────────── */
.log-footer {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: var(--space-sm);
  padding-top: var(--space-sm);
  border-top: 1px solid var(--color-border);
}

.log-book-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.log-book-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-main);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.log-book-author {
  font-size: 11px;
}

.log-stats {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  flex-shrink: 0;
}

.like-badge {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 12px;
  font-weight: 700;
  color: var(--color-primary);
}

.log-nick {
  font-size: 11px;
}

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 960px) {
  .logs-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 600px) {
  .logs-grid {
    grid-template-columns: 1fr;
  }
}
</style>
