<template>
  <div class="page log-new-page">

    <!-- 상단 책 정보 -->
    <div class="book-label-wrap">
      <span class="log-new-book-label">Currently Reading</span>
      <h1 class="log-new-book-title">{{ book?.title ?? '...' }}</h1>
      <p class="log-new-book-author muted">{{ book?.author ?? '' }}</p>
    </div>

    <!-- Step 1 -->
    <div v-if="step === 1" class="log-write-card">
      <div class="log-card-top-row">
        <span class="meta-input-wrap">
          <span class="meta-label">p.</span>
          <input
            v-model.number="form.pageNum"
            type="number"
            min="1"
            placeholder="페이지"
            class="page-input"
          />
        </span>
        <span class="meta-input-wrap">
          <input
            v-model="form.logDate"
            type="date"
            :max="today"
            class="date-input"
          />
        </span>
      </div>
      <p v-if="errors.pageNum" class="error">{{ errors.pageNum }}</p>

      <textarea
        v-model="form.quotedText"
        class="quote-textarea"
        maxlength="500"
        placeholder="새로운 문장을 수집하세요..."
        @input="errors.quotedText = ''"
      ></textarea>
      <p v-if="errors.quotedText" class="error">{{ errors.quotedText }}</p>

      <p class="char-count muted">{{ form.quotedText.length }} / 500</p>

      <div class="step1-actions">
        <button class="btn primary" @click="goToStep2">다음 →</button>
      </div>
    </div>

    <!-- Step 2 -->
    <div v-else class="step2-wrap">
      <!-- 구절 미리보기 -->
      <div class="quote-preview">
        <blockquote>{{ form.quotedText }}</blockquote>
      </div>

      <p class="hint-text">이 문장이 마음에 닿은 이유는?</p>

      <div class="log-write-card">
        <textarea
          v-model="form.comment"
          maxlength="1000"
          placeholder="자유롭게 써주세요."
          class="comment-area"
          @input="errors.comment = ''"
        ></textarea>
        <p v-if="errors.comment" class="error">{{ errors.comment }}</p>

        <p class="char-count muted">{{ form.comment.length }} / 1000</p>
      </div>

      <div class="step2-actions">
        <button class="btn outline" type="button" @click="goToStep1">← 이전</button>
        <button class="btn primary" type="button" :disabled="loading" @click="submit">
          {{ loading ? '저장 중...' : '저장' }}
        </button>
      </div>
    </div>

  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { createLog } from '../../api/pauselog';
import { getBookDetail } from '../../api/book';

const route = useRoute();
const router = useRouter();

const isbn = route.query.isbn ?? '';
// 읽기 세션 모달의 로그 기록 버튼에서 pageNum을 쿼리로 전달받을 수 있다.
const prefilledPageNum = route.query.pageNum ? Number(route.query.pageNum) : null;
const step = ref(1);
const loading = ref(false);
const book = ref(null);

const pad = (n) => String(n).padStart(2, '0');
const _d = new Date();
const today = `${_d.getFullYear()}-${pad(_d.getMonth() + 1)}-${pad(_d.getDate())}`;

const form = reactive({ isbn, pageNum: prefilledPageNum, quotedText: '', comment: '', logDate: today });
const errors = reactive({ pageNum: '', quotedText: '', comment: '' });

onMounted(async () => {
  if (!isbn) return;
  try {
    const { data } = await getBookDetail(isbn);
    book.value = data;
  } catch {
    // 책 정보 실패해도 작성은 가능
  }
});

const goToStep2 = () => {
  errors.pageNum = '';
  errors.quotedText = '';
  if (!form.pageNum || form.pageNum < 1) {
    errors.pageNum = '페이지 번호를 입력해주세요.';
    return;
  }
  if (!form.quotedText.trim()) {
    errors.quotedText = '멈춘 문장을 입력해주세요.';
    return;
  }
  step.value = 2;
};

/*
 * 코멘트 단계에서 인용구 단계로 돌아갈 때 작성 중인 form 값은 그대로 유지하고 화면 단계만 바꾼다.
 */
const goToStep1 = () => {
  step.value = 1;
};

const submit = async () => {
  errors.comment = '';
  if (!form.comment.trim()) {
    errors.comment = '생각을 입력해주세요.';
    return;
  }
  loading.value = true;
  try {
    const { data: logId } = await createLog({ ...form, logDate: form.logDate });
    /*
     * 작성 완료 후 방금 저장한 로그 상세로 이동한다.
     * isbn query는 상세 화면에서 책 카드와 새 로그 작성 버튼을 안정적으로 보여주기 위한 보조 정보다.
     */
    router.push({
      path: `/pauselog/${logId}`,
      query: { created: '1', isbn: form.isbn },
    });
  } catch (err) {
    alert(err.response?.data?.message || '저장에 실패했습니다.');
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
/* ── 페이지 공통 ─────────────────────────────────────────────────── */
.log-new-page {
  max-width: 680px;
  margin: 0 auto;
  text-align: center;
}

/* ── 상단 책 정보 ────────────────────────────────────────────────── */
.book-label-wrap {
  margin-bottom: var(--space-xl);
}

.log-new-book-label {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--color-accent, #B5763A);
  text-transform: uppercase;
  margin: 0 0 var(--space-sm);
}

.log-new-book-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 var(--space-xs);
  line-height: 1.25;
  letter-spacing: -0.01em;
}

.log-new-book-author {
  font-size: 14px;
  margin: 0;
}

/* ── 카드 공통 ───────────────────────────────────────────────────── */
.log-write-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-lg);
  text-align: left;
}

/* ── Step 1 ──────────────────────────────────────────────────────── */
.log-card-top-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
  padding-bottom: var(--space-md);
  border-bottom: 1px solid var(--color-border);
  font-size: 14px;
}

.meta-input-wrap {
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 30px;
}

.meta-label {
  color: var(--color-text-sub);
  font-size: 14px;
}

.page-input,
.date-input {
  border: none;
  border-bottom: 1px solid var(--color-border);
  outline: none;
  font-size: 14px;
  color: var(--color-text-sub);
  background: transparent;
  padding: 2px 4px;
  transition: border-color 0.15s, color 0.15s;
}

.page-input {
  width: 74px;
  color: var(--color-text-main);
}

.date-input {
  width: 134px;
  cursor: pointer;
}

.page-input:focus,
.date-input:focus {
  border-bottom-color: var(--color-primary);
  color: var(--color-text-main);
}

.page-input::placeholder {
  color: var(--color-text-disabled);
}


.log-write-card textarea {
  width: 100%;
  border: none;
  outline: none;
  resize: none;
  font-size: 15px;
  line-height: 1.7;
  color: var(--color-text-main);
  min-height: 200px;
  background: transparent;
}

.log-write-card .quote-textarea {
  min-height: 220px;
  padding: var(--space-md) var(--space-lg);
  border-left: 3px solid var(--color-primary);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  background: var(--color-primary-soft);
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 16px;
  font-style: italic;
  line-height: 1.7;
}

.log-write-card textarea::placeholder {
  color: var(--color-text-disabled);
}

.char-count {
  font-size: 13px;
  text-align: right;
  margin: var(--space-xs) 0 0;
}

.step1-actions {
  display: flex;
  justify-content: center;
  margin-top: var(--space-lg);
}

/* ── Step 2 ──────────────────────────────────────────────────────── */
.step2-wrap {
  text-align: left;
}

.quote-preview {
  background: var(--color-primary-soft);
  border-left: 3px solid var(--color-primary);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  padding: var(--space-md);
  margin-bottom: var(--space-lg);
}

.quote-preview blockquote {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-text-main);
}

.hint-text {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 17px;
  font-style: italic;
  font-weight: 600;
  margin: 0 0 var(--space-md);
  color: var(--color-text-main);
}

.comment-area {
  min-height: 240px !important;
}

.step2-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: flex-end;
  margin-top: var(--space-md);
  flex-wrap: wrap;
}

@media (max-width: 480px) {
  .log-card-top-row {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-sm);
  }

  .step2-actions {
    justify-content: stretch;
    flex-direction: column-reverse;
  }

  .step2-actions .btn {
    width: 100%;
    justify-content: center;
  }
}
</style>
