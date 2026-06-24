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
      <div
        class="quote-card dark clickable"
        @click="handleSelect"
      >
        <!-- 헤더 -->
        <div class="card-header">
          <span class="label">이 주 의 &nbsp; 문 장</span>
          <span class="quotemark">&ldquo;</span>
        </div>

        <!-- 본문 -->
        <blockquote class="quote-text">{{ currentQuote.quotedText }}</blockquote>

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

      <!-- 닷 인디케이터 -->
      <div v-if="validQuotes.length > 1" class="dots">
        <button
          v-for="(_, i) in validQuotes"
          :key="i"
          class="dot"
          :class="{ active: i === currentIndex }"
          @click="goTo(i)"
          :aria-label="`${i + 1}번째 문장`"
        />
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
  if (validQuotes.value.length <= 1) return;
  timer = setInterval(() => {
    currentIndex.value = (currentIndex.value + 1) % validQuotes.value.length;
  }, 4000);
};

const pauseAuto = () => clearInterval(timer);
const resumeAuto = () => startAuto();

const goTo = (i) => {
  currentIndex.value = i;
  pauseAuto();
  startAuto();
};

const handleRetry = () => emit('retry');
const handleSelect = () => emit('select', currentQuote.value.logId);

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
  border-radius: var(--radius-lg);
  padding: var(--space-lg) var(--space-lg) var(--space-md);
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  min-height: 260px;
}

.quote-card.dark {
  background: #1C1C1F;
  color: #F4F4F5;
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
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.08em;
  color: #A1A1AA;
}

.quotemark {
  font-size: 36px;
  line-height: 1;
  color: #3F3F46;
  font-family: Georgia, serif;
  margin-top: -6px;
}

/* 본문 */
.quote-text {
  margin: 0;
  font-size: 18px;
  font-weight: 500;
  line-height: 1.65;
  color: #F4F4F5;
  flex: 1;
  word-break: keep-all;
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
  font-weight: 600;
  color: #F4F4F5;
}

.book-meta {
  font-size: 12px;
  color: #71717A;
}

/* 닷 인디케이터 */
.dots {
  display: flex;
  gap: 6px;
  justify-content: center;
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
