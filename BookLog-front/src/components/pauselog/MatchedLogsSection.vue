<!-- 매칭 목록의 로딩, 오류, 빈 결과, 정상 결과 UI를 담당 코드 -->
<template>
  <section class="match-section">
    <h2 class="match-section-title">같은 문장을 읽은 독자들의 생각</h2>

    <p v-if="loading" class="state-message">연결된 기록을 불러오는 중입니다.</p>
    <div v-else-if="error" class="state-message error">
      <p>{{ error }}</p>
      <button type="button" class="btn outline" @click="emit('retry')">다시 시도</button>
    </div>
    <p v-else-if="matches.length === 0" class="state-message">
      아직 연결된 기록이 없습니다.
    </p>

    <div v-else class="match-list">
      <button
        v-for="match in matches"
        :key="match.matchId"
        type="button"
        class="match-card"
        @click="emit('select', match.matchedLogId)"
      >
        <div class="match-head">
          <span class="match-nickname">{{ match.matchedNickname || '탈퇴한 사용자' }}</span>
          <span class="badge badge-soft">
            {{ Math.round((match.similarityScore ?? 0) * 100) }}% 유사
          </span>
        </div>
        <blockquote class="match-quote">
          {{ match.matchedQuotedText || '기록된 문장이 없습니다.' }}
        </blockquote>
        <p class="match-comment muted">
          {{ match.matchedComment || '작성된 감상이 없습니다.' }}
        </p>
      </button>
    </div>
  </section>
</template>

<script setup>
defineProps({
  matches: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
});

const emit = defineEmits(['retry', 'select']);
</script>

<style scoped>
.match-section {
  padding: var(--space-lg) var(--space-xl);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
}

.match-section-title {
  margin: 0 0 var(--space-lg);
  color: var(--color-text-main);
  font-size: 16px;
  font-weight: 600;
}

.state-message {
  margin: 0;
  padding: var(--space-md) 0;
  text-align: center;
}

.state-message.error {
  color: var(--color-danger);
}

.match-list {
  display: grid;
}

.match-card {
  width: 100%;
  padding: var(--space-md) 0;
  border: 0;
  border-top: 1px solid var(--color-border);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.match-card:first-child {
  border-top: 0;
}

.match-head {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: var(--space-sm);
}

.match-nickname {
  color: var(--color-text-main);
  font-size: 14px;
  font-weight: 600;
}

.match-quote {
  margin: 0 0 var(--space-sm);
  padding-left: var(--space-md);
  border-left: 2px solid var(--color-primary);
  color: var(--color-text-main);
  font-size: 14px;
  line-height: 1.6;
}

.match-comment {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 480px) {
  .match-section {
    padding: var(--space-lg);
  }
}
</style>
