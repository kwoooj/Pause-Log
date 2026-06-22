<!-- 주간 인기 도서의 로딩, 오류, 빈 결과, 정상 목록을 렌더링하는 제안 코드 -->

<template>
  <section class="popular-section">
    <div class="section-head">
      <div>
        <h2 class="section-title">주간 인기 도서</h2>
        <p class="section-sub muted">최근 일주일 동안 로그가 가장 많이 작성된 도서입니다.</p>
      </div>
      <router-link to="/book" class="btn outline">전체 보기</router-link>
    </div>

    <p v-if="loading" class="state-message">주간 인기 도서를 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error">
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
        <span class="rank">{{ index + 1 }}</span>
        <img
          v-if="book.coverUrl"
          :src="book.coverUrl"
          :alt="`${book.title || '도서'} 표지`"
          class="popular-cover"
        />
        <div v-else class="popular-cover cover-placeholder">표지 없음</div>
        <strong>{{ book.title || '제목 정보 없음' }}</strong>
        <span>{{ book.author || '저자 미상' }}</span>
        <span>로그 {{ book.logCount ?? 0 }}개</span>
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
.popular-section { margin-bottom: var(--space-xl); }
.section-head { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: var(--space-md); }
.section-title { margin: 0 0 4px; font-size: 20px; font-weight: 600; }
.section-sub { margin: 0; font-size: 14px; }
.state-message { padding: var(--space-lg); text-align: center; }
.state-message.error { color: var(--color-danger); }
.popular-books { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: var(--space-md); }
.popular-book-card { position: relative; display: flex; flex-direction: column; gap: var(--space-xs); padding: var(--space-sm); border: 1px solid var(--color-border); border-radius: var(--radius-md); background: var(--color-surface); color: inherit; text-align: left; cursor: pointer; }
.popular-cover { width: 100%; aspect-ratio: 2 / 3; object-fit: cover; border-radius: var(--radius-sm); }
.cover-placeholder { display: flex; align-items: center; justify-content: center; background: var(--color-muted); }
.rank { position: absolute; top: var(--space-sm); left: var(--space-sm); z-index: 1; padding: 2px 7px; border-radius: var(--radius-sm); background: var(--color-primary); color: white; }
@media (max-width: 960px) { .popular-books { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 720px) { .popular-books { grid-template-columns: repeat(2, 1fr); } .section-head { align-items: flex-start; flex-direction: column; gap: var(--space-sm); } }
</style>

