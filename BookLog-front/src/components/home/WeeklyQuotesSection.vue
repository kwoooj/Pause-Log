<!-- 이주의 문장의 로딩, 오류, 빈 결과, 정상 목록을 렌더링하는 제안 코드 -->
<template>
  <section class="quotes-section">
    <h2 class="section-title">이주의 문장</h2>
    <p class="section-sub muted">최근 일주일 동안 독자들이 가장 많이 공감한 문장입니다.</p>

    <p v-if="loading" class="state-message">이주의 문장을 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error">
      <p>{{ error }}</p>
      <button type="button" class="btn outline" @click="emit('retry')">다시 시도</button>
    </div>
    <p v-else-if="validQuotes.length === 0" class="state-message">
      최근 일주일 동안 공감받은 문장이 없습니다.
    </p>

    <div v-else class="quotes-grid">
      <button
        v-for="(quote, index) in validQuotes"
        :key="quote.logId"
        type="button"
        class="quote-card"
        @click="emit('select', quote.logId)"
      >
        <span class="rank">{{ index + 1 }}</span>
        <blockquote>“{{ quote.quotedText || '기록된 문장이 없습니다.' }}”</blockquote>
        <small>{{ quote.bookTitle || '도서 정보 없음' }} · {{ quote.bookAuthor || '저자 미상' }}</small>
        <p v-if="quote.comment" class="quote-comment">{{ quote.comment }}</p>
        <div class="quote-meta">
          <span>@{{ quote.nickname || '알 수 없는 사용자' }}</span>
          <span>♥ {{ quote.likeCount ?? 0 }}</span>
        </div>
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue';

const props = defineProps({
  quotes: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
});

const emit = defineEmits(['retry', 'select']);

const validQuotes = computed(() =>
  props.quotes.filter((quote) => quote.logId != null),
);
</script>

<style scoped>
.quotes-section { margin-bottom: var(--space-xl); }
.section-title { margin: 0 0 4px; font-size: 20px; font-weight: 600; }
.section-sub { margin: 0 0 var(--space-md); font-size: 14px; }
.state-message { padding: var(--space-lg); text-align: center; }
.state-message.error { color: var(--color-danger); }
.quotes-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-md); }
.quote-card { position: relative; display: flex; flex-direction: column; gap: var(--space-sm); padding: var(--space-lg); border: 1px solid var(--color-border); border-radius: var(--radius-lg); background: var(--color-surface); color: inherit; text-align: left; cursor: pointer; }
.quote-card blockquote { margin: 0; font-size: 15px; line-height: 1.7; }
.quote-comment { margin: 0; color: var(--color-text-sub); }
.quote-meta { display: flex; justify-content: space-between; margin-top: auto; padding-top: var(--space-xs); }
.rank { align-self: flex-start; color: var(--color-primary); font-weight: 700; }
@media (max-width: 720px) { .quotes-grid { grid-template-columns: 1fr; } }
</style>