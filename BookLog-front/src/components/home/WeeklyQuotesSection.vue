<!-- 이주의 문장 - 자동 슬라이드 다크 카드 -->
<template>
  <div class="quotes-slider">
    <!-- 로딩 -->
    <div v-if="loading" class="quote-card dark">
      <p class="state-text">문장을 불러오는 중...</p>
    </div>

    <!-- 오류 -->
    <div v-else-if="error" class="quote-card dark">
      <p class="state-text">{{ error }}</p>
      <button type="button" class="btn-light" @click="handleRetry">다시 시도</button>
    </div>

    <!-- 빈 상태 -->
    <div v-else-if="validQuotes.length === 0" class="quote-card dark">
      <p class="state-text">이번 주 공감받은 문장이 없습니다.</p>
    </div>

    <!-- 슬라이드 카드 -->
    <div v-else class="slider-wrap" @mouseenter="pauseAuto" @mouseleave="resumeAuto">
      <!-- 카드 -->
      <div
        class="quote-card dark clickable"
        @click="handleSelect"
      >
        <!-- 헤더 -->
        <div class="card-header">
          <span class="label">이 주 의 &nbsp; 문 장</span>
          <span class="quotemark">&ldquo;</span>
        </div>

        <!-- 인용구 (2줄 제한) -->
        <blockquote class="quote-text">"{{ currentQuote.quotedText }}"</blockquote>

        <!-- 커멘트 (1줄 제한) -->
        <p v-if="currentQuote.comment" class="comment-text">{{ currentQuote.comment }}</p>
        <!-- 커멘트 없을 때 공간 유지 -->
        <p v-else class="comment-text comment-placeholder">&nbsp;</p>

        <!-- 구분선 -->
        <div class="divider" />

        <!-- 작성자 -->
        <div class="author-row">
          <div class="avatar">{{ avatarChar }}</div>
          <div class="author-info">
            <span class="nickname">@{{ currentQuote.nickname || '알 수 없음' }}</span>
            <span class="book-meta">
              {{ currentQuote.bookTitle || '' }}
              <template v-if="currentQuote.bookTitle"> · </template>
              &#9829; {{ currentQuote.likeCount ?? 0 }}
            </span>
          </div>
        </div>
      </div>

      <!-- 닷 인디케이터 + 이전/다음 버튼 -->
      <div class="controls">
        <template v-if="validQuotes.length > 1">
          <button type="button" class="nav-btn" aria-label="이전 문장" @click="goPrev">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
              <polyline points="15 18 9 12 15 6"/>
            </svg>
          </button>
        </template>
        <div v-else class="nav-spacer" />

        <div class="dots">
          <button
            v-for="(_, i) in validQuotes"
            :key="i"
            class="dot"
            :class="{ active: i === currentIndex }"
            @click="goTo(i)"
            :aria-label="`${i + 1}번째 문장`"
          />
        </div>

        <template v-if="validQuotes.length > 1">
          <button type="button" class="nav-btn" aria-label="다음 문장" @click="goNext">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
              <polyline points="9 18 15 12 9 6"/>
            </svg>
          </button>
        </template>
        <div v-else class="nav-spacer" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, onMounted, onUnmounted } from 'vue';

const props = defineProps({
  quotes: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
});

const emit = defineEmits(['retry', 'select']);

const validQuotes = computed(() =>
  props.quotes.filter((q) => q.logId != null),
);

const currentIndex = ref(0);
const currentQuote = computed(() => validQuotes.value[currentIndex.value] ?? {});
const avatarChar = computed(() => currentQuote.value.nickname?.charAt(0)?.toUpperCase() || '?');

let timer = null;

const startAuto = () => {
  clearInterval(timer);
  if (validQuotes.value.length <= 1) return;
  timer = setInterval(() => {
    currentIndex.value = (currentIndex.value + 1) % validQuotes.value.length;
  }, 3000);
};

const pauseAuto = () => clearInterval(timer);
const resumeAuto = () => startAuto();

const goTo = (i) => {
  currentIndex.value = i;
  pauseAuto();
  startAuto();
};

const goPrev = () => {
  currentIndex.value = (currentIndex.value - 1 + validQuotes.value.length) % validQuotes.value.length;
  pauseAuto();
  startAuto();
};

const goNext = () => {
  currentIndex.value = (currentIndex.value + 1) % validQuotes.value.length;
  pauseAuto();
  startAuto();
};

const handleRetry = () => emit('retry');
const handleSelect = () => emit('select', currentQuote.value.isbn);

watch(validQuotes, () => {
  currentIndex.value = 0;
  pauseAuto();
  startAuto();
});

onMounted(startAuto);
onUnmounted(() => clearInterval(timer));
</script>

<style scoped>
.quotes-slider {
  width: 100%;
}

.slider-wrap {
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

/* 카드 공통 */
.quote-card {
  width: 100%;
  border-radius: var(--radius-lg);
  padding: var(--space-lg) var(--space-lg) var(--space-md);
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

.quote-card.dark {
  background: #18181B;
  color: #F4F4F5;
  border: 1px solid #27272A;
}

.quote-card.clickable {
  cursor: pointer;
  transition: opacity 0.2s;
}

.quote-card.clickable:hover {
  opacity: 0.92;
}

/* 헤더 */
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.label {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #71717A;
}

.quotemark {
  font-size: 56px;
  line-height: 0.8;
  color: #3F3F46;
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-style: italic;
  opacity: 0.7;
  margin-top: -4px;
}

/* 인용구 — 2줄 제한 */
.quote-text {
  margin: 0;
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 19px;
  font-weight: 600;
  font-style: italic;
  line-height: 1.65;
  color: #F4F4F5;
  word-break: keep-all;
  letter-spacing: -0.01em;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 커멘트 — 1줄 제한 */
.comment-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: #A1A1AA;
  font-style: italic;
  word-break: keep-all;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.comment-placeholder {
  visibility: hidden;
}

/* 구분선 */
.divider {
  height: 1px;
  background: #3F3F46;
}

/* 작성자 */
.author-row {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #3F3F46;
  color: #E4E4E7;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
}

.author-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nickname {
  font-size: 13px;
  font-weight: 700;
  color: #F4F4F5;
  letter-spacing: 0.01em;
}

.book-meta {
  font-size: 12px;
  color: #71717A;
}

/* 하단 컨트롤 바 */
.controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-sm);
}

.nav-btn {
  background: none;
  border: none;
  padding: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #71717A;
  cursor: pointer;
  border-radius: 50%;
  transition: color 0.15s;
}

.nav-btn:hover {
  color: #F4F4F5;
}

/* 버튼 없을 때 공간 유지 */
.nav-spacer {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
}

/* 닷 인디케이터 */
.dots {
  display: flex;
  gap: 6px;
  align-items: center;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-border);
  border: none;
  padding: 0;
  cursor: pointer;
  transition: background 0.2s, transform 0.2s;
}

.dot.active {
  background: var(--color-primary);
  transform: scale(1.3);
}

/* 상태 */
.state-text {
  margin: auto;
  color: #71717A;
  font-size: 14px;
  text-align: center;
}

.btn-light {
  align-self: center;
  border: 1px solid #3F3F46;
  border-radius: var(--radius-pill);
  background: transparent;
  color: #A1A1AA;
  padding: 8px 18px;
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
}

.btn-light:hover {
  border-color: #71717A;
  color: #F4F4F5;
}
</style>
