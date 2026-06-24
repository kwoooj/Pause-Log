<template>
  <div class="rs-overlay" @click.self="handleOverlayClick">
    <div class="rs-modal">
      <!-- ── STEP 1: SETUP ─────────────────────────────────────────── -->
      <template v-if="step === 'setup'">
        <div class="rs-cover-wrap">
          <img v-if="book.coverUrl" :src="book.coverUrl" :alt="book.title" class="rs-cover" />
          <div v-else class="rs-cover rs-cover-empty" />
        </div>
        <h2 class="rs-title">{{ book.title }}</h2>
        <p class="rs-author muted">{{ book.author }}</p>

        <div class="rs-section">
          <label class="rs-label">시작 페이지</label>
          <input
            v-model.number="startPage"
            type="number"
            min="0"
            class="input"
            placeholder="예: 50"
          />
        </div>

        <!-- 모드 선택 -->
        <div class="rs-section">
          <label class="rs-label">모드</label>
          <div class="rs-mode-tabs">
            <button
              :class="['rs-mode-tab', { active: mode === 'timer' }]"
              @click="mode = 'timer'"
            >타이머</button>
            <button
              :class="['rs-mode-tab', { active: mode === 'stopwatch' }]"
              @click="mode = 'stopwatch'"
            >스톱워치</button>
            <button
              :class="['rs-mode-tab', { active: mode === 'pageonly' }]"
              @click="mode = 'pageonly'"
            >페이지만</button>
          </div>
        </div>

        <!-- 페이지만 모드 안내 -->
        <p v-if="mode === 'pageonly'" class="rs-pageonly-hint muted">
          타이머 없이 읽은 페이지만 기록합니다.
        </p>

        <!-- 타이머 설정 -->
        <div v-if="mode === 'timer'" class="rs-section">
          <label class="rs-label">집중 시간</label>
          <div class="rs-duration-btns">
            <button
              v-for="min in durationOptions"
              :key="min"
              :class="['rs-dur-btn', { active: timerMinutes === min }]"
              @click="timerMinutes = min"
            >{{ min }}분</button>
          </div>
          <div class="rs-custom-dur">
            <input
              v-model.number="timerMinutes"
              type="number"
              min="1"
              max="120"
              class="input"
              style="width:80px;text-align:center"
            />
            <span class="muted" style="font-size:13px">분 직접 입력</span>
          </div>
        </div>

        <div class="rs-actions">
          <button class="btn outline" @click="$emit('close')">취소</button>
          <button class="btn primary" @click="startSession">시작</button>
        </div>
      </template>

      <!-- ── STEP 2: RUNNING ───────────────────────────────────────── -->
      <template v-else-if="step === 'running'">
        <p class="rs-running-title">{{ book.title }}</p>
        <p class="rs-page-hint muted">{{ startPage }}p 부터</p>

        <!-- 원형 타이머 -->
        <div class="rs-timer-wrap">
          <svg class="rs-ring" viewBox="0 0 120 120" xmlns="http://www.w3.org/2000/svg">
            <circle class="ring-bg" cx="60" cy="60" r="52" />
            <circle
              class="ring-fill"
              cx="60" cy="60" r="52"
              :stroke-dasharray="ringCircumference"
              :stroke-dashoffset="ringOffset"
              :class="{ pulsing: !paused && mode === 'timer' && remainingSeconds <= 60 }"
            />
          </svg>
          <div class="rs-time-display">
            <span class="rs-time">{{ displayTime }}</span>
            <span class="rs-mode-label muted">{{ mode === 'timer' ? '남은 시간' : '경과 시간' }}</span>
          </div>
        </div>

        <!-- 포모도로 사이클 표시 (타이머 모드만) -->
        <div v-if="mode === 'timer'" class="rs-pomodoro-dots">
          <span
            v-for="n in 4"
            :key="n"
            :class="['pomo-dot', n <= completedPomodoros ? 'done' : '']"
          />
        </div>

        <!-- 일시정지 중: 로그 기록 버튼 -->
        <button
          v-if="paused"
          class="btn rs-log-btn"
          @click="openLogForm"
        >
          ✏️ 로그 기록
        </button>

        <div class="rs-actions">
          <button class="btn outline" @click="togglePause">
            {{ paused ? '재개' : '일시정지' }}
          </button>
          <button class="btn primary" @click="endSession">종료</button>
        </div>
      </template>

      <!-- ── STEP: LOG FORM (인라인 로그 작성) ──────────────────────── -->
      <template v-else-if="step === 'log'">
        <p class="rs-running-title">{{ book.title }}</p>

        <!-- 로그 Step 1: 페이지 + 구절 -->
        <template v-if="logStep === 1">
          <div class="rs-section">
            <label class="rs-label">페이지</label>
            <input
              v-model.number="logForm.pageNum"
              type="number"
              min="1"
              class="input"
              placeholder="멈춘 페이지"
            />
            <p v-if="logErrors.pageNum" class="error">{{ logErrors.pageNum }}</p>
          </div>

          <div class="rs-section">
            <label class="rs-label">멈춘 문장</label>
            <textarea
              v-model="logForm.quotedText"
              class="rs-textarea"
              maxlength="500"
              placeholder="인상 깊은 구절을 입력하세요..."
              @input="logErrors.quotedText = ''"
            />
            <p v-if="logErrors.quotedText" class="error">{{ logErrors.quotedText }}</p>
            <span class="rs-charcount muted">{{ logForm.quotedText.length }} / 500</span>
          </div>

          <div class="rs-actions">
            <button class="btn outline" @click="closeLogForm">취소</button>
            <button class="btn primary" @click="logGoStep2">다음 →</button>
          </div>
        </template>

        <!-- 로그 Step 2: 생각 -->
        <template v-else>
          <div class="rs-log-preview">
            <blockquote class="rs-quote-preview">"{{ logForm.quotedText }}"</blockquote>
          </div>

          <div class="rs-section">
            <label class="rs-label">이 문장이 마음에 닿은 이유</label>
            <textarea
              v-model="logForm.comment"
              class="rs-textarea rs-textarea--tall"
              maxlength="1000"
              placeholder="자유롭게 써주세요."
              @input="logErrors.comment = ''"
            />
            <p v-if="logErrors.comment" class="error">{{ logErrors.comment }}</p>
            <span class="rs-charcount muted">{{ logForm.comment.length }} / 1000</span>
          </div>

          <div class="rs-actions">
            <button class="btn outline" @click="logStep = 1">← 이전</button>
            <button class="btn primary" :disabled="logLoading" @click="submitLog">
              {{ logLoading ? '저장 중...' : '저장' }}
            </button>
          </div>
        </template>
      </template>

      <!-- ── STEP 3: FINISH ────────────────────────────────────────── -->
      <template v-else-if="step === 'finish'">
        <div class="rs-finish-icon">✅</div>
        <h2 class="rs-title">읽기 완료!</h2>
        <p class="rs-finish-stat muted">
          {{ startPage }}p 부터
          <template v-if="mode !== 'pageonly'"> · {{ formatDuration(elapsedSeconds) }} 집중</template>
        </p>

        <div class="rs-section">
          <label class="rs-label">마지막으로 읽은 페이지</label>
          <input
            v-model.number="endPage"
            type="number"
            :min="startPage"
            class="input"
            placeholder="예: 80"
          />
          <p v-if="endPageError" class="error">{{ endPageError }}</p>
        </div>

        <p v-if="saveError" class="error">{{ saveError }}</p>
        <div class="rs-actions">
          <button class="btn outline" @click="$emit('close')">닫기</button>
          <button class="btn primary" :disabled="saveLoading" @click="saveSession">
            {{ saveLoading ? '저장 중…' : '저장' }}
          </button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onUnmounted, watch } from 'vue';
import { createLog } from '../../api/pauselog';
import { saveReadingSession } from '../../api/readingSession';

const props = defineProps({
  book: {
    type: Object,
    required: true,
    // { userBookId, isbn, title, author, coverUrl, currentPage, totalPages }
  },
});
const emit = defineEmits(['close', 'session-complete']);

// ── 상태 ──────────────────────────────────────────────────────────
const step = ref('setup'); // setup | running | log | finish

const startPage = ref(props.book.currentPage ?? 0);
const endPage = ref('');
const endPageError = ref('');

const mode = ref('timer'); // timer | stopwatch | pageonly
const timerMinutes = ref(10);
const durationOptions = [5, 10, 15, 20, 25];

const paused = ref(false);
const elapsedSeconds = ref(0);
const remainingSeconds = ref(0);
const completedPomodoros = ref(0);

let ticker = null;

// ── 계산 ──────────────────────────────────────────────────────────
const totalTimerSeconds = computed(() => timerMinutes.value * 60);
const ringCircumference = computed(() => 2 * Math.PI * 52); // r=52

const ringOffset = computed(() => {
  if (mode.value === 'timer') {
    const progress = remainingSeconds.value / totalTimerSeconds.value;
    return ringCircumference.value * (1 - progress);
  } else {
    // 스톱워치: 60초 주기로 채워짐
    const progress = (elapsedSeconds.value % 60) / 60;
    return ringCircumference.value * (1 - progress);
  }
});

const displayTime = computed(() => {
  const secs = mode.value === 'timer' ? remainingSeconds.value : elapsedSeconds.value;
  const h = Math.floor(secs / 3600);
  const m = Math.floor((secs % 3600) / 60);
  const s = secs % 60;
  if (h > 0) return `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
});

// ── 세션 시작 ─────────────────────────────────────────────────────
const startSession = () => {
  // 페이지만 모드: 타이머 없이 바로 finish 단계
  if (mode.value === 'pageonly') {
    elapsedSeconds.value = 0;
    endPage.value = startPage.value;
    endPageError.value = '';
    step.value = 'finish';
    return;
  }
  remainingSeconds.value = totalTimerSeconds.value;
  elapsedSeconds.value = 0;
  paused.value = false;
  step.value = 'running';
  startTicker();
};

const startTicker = () => {
  stopTicker();
  ticker = setInterval(() => {
    if (paused.value) return;
    elapsedSeconds.value++;
    if (mode.value === 'timer') {
      remainingSeconds.value = Math.max(0, totalTimerSeconds.value - elapsedSeconds.value);
      if (remainingSeconds.value === 0) {
        // 뽀모도로 완료
        completedPomodoros.value = Math.min(4, completedPomodoros.value + 1);
        stopTicker();
        // 자동으로 finish 단계로
        endSession();
      }
    }
  }, 1000);
};

const stopTicker = () => {
  if (ticker) { clearInterval(ticker); ticker = null; }
};

const togglePause = () => { paused.value = !paused.value; };

// ── 인라인 로그 작성 ──────────────────────────────────────────────
const logStep = ref(1);
const logLoading = ref(false);

const _pad = (n) => String(n).padStart(2, '0');
const _d = new Date();
const _today = `${_d.getFullYear()}-${_pad(_d.getMonth() + 1)}-${_pad(_d.getDate())}`;

const logForm = reactive({
  pageNum: null,
  quotedText: '',
  comment: '',
  logDate: _today,
});
const logErrors = reactive({ pageNum: '', quotedText: '', comment: '' });

const openLogForm = () => {
  // 시작 페이지를 기본값으로 채워줌
  logForm.pageNum = startPage.value || null;
  logForm.quotedText = '';
  logForm.comment = '';
  logForm.logDate = _today;
  logErrors.pageNum = '';
  logErrors.quotedText = '';
  logErrors.comment = '';
  logStep.value = 1;
  step.value = 'log';
};

const closeLogForm = () => {
  // 타이머는 일시정지 상태 그대로 running으로 복귀
  step.value = 'running';
};

const logGoStep2 = () => {
  logErrors.pageNum = '';
  logErrors.quotedText = '';
  if (!logForm.pageNum || logForm.pageNum < 1) {
    logErrors.pageNum = '페이지 번호를 입력해주세요.';
    return;
  }
  if (!logForm.quotedText.trim()) {
    logErrors.quotedText = '멈춘 문장을 입력해주세요.';
    return;
  }
  logStep.value = 2;
};

const submitLog = async () => {
  logErrors.comment = '';
  if (!logForm.comment.trim()) {
    logErrors.comment = '생각을 입력해주세요.';
    return;
  }
  logLoading.value = true;
  try {
    await createLog({
      isbn:        props.book.isbn,
      pageNum:     logForm.pageNum,
      quotedText:  logForm.quotedText,
      comment:     logForm.comment,
      logDate:     logForm.logDate,
    });

    // 타이머 일시정지 상태 유지하며 running 복귀
    step.value = 'running';
  } catch (err) {
    logErrors.comment = err.response?.data?.message || '저장에 실패했습니다.';
  } finally {
    logLoading.value = false;
  }
};

const endSession = () => {
  stopTicker();
  endPage.value = startPage.value; // 기본값은 시작 페이지
  endPageError.value = '';
  step.value = 'finish';
};

// ── 저장 ──────────────────────────────────────────────────────────
const saveLoading = ref(false);
const saveError   = ref('');

const saveSession = async () => {
  const parsed = Number(endPage.value);
  if (!Number.isInteger(parsed) || parsed < 0) {
    endPageError.value = '올바른 페이지 번호를 입력해 주세요.';
    return;
  }

  const totalPages = props.book.effectiveTotalPages ?? props.book.totalPages ?? 0;
  if (totalPages > 0 && parsed > totalPages) {
    endPageError.value = `전체 페이지(${totalPages}쪽)를 초과할 수 없습니다.`;
    return;
  }

  saveLoading.value = true;
  saveError.value = '';
  try {
    const today = new Date().toISOString().slice(0, 10);
    await saveReadingSession({
      userBookId:  props.book.userBookId,
      isbn:        props.book.isbn,
      startPage:   Number(startPage.value),
      endPage:     parsed,
      durationSec: elapsedSeconds.value,
      mode:        mode.value,
      sessionDate: today,
    });

    emit('session-complete', {
      isbn:      props.book.isbn,
      title:     props.book.title,
      startPage: Number(startPage.value),
      endPage:   parsed,
      pagesRead: Math.max(0, parsed - Number(startPage.value)),
      duration:  elapsedSeconds.value,
      date:      today,
      mode:      mode.value,
    });
    emit('close');
  } catch (err) {
    saveError.value = err.response?.data?.message || '저장에 실패했습니다. 다시 시도해 주세요.';
  } finally {
    saveLoading.value = false;
  }
};

// ── 오버레이 클릭 (running 중에는 무시) ─────────────────────────
const handleOverlayClick = () => {
  if (step.value === 'running' || step.value === 'log') return;
  emit('close');
};

// ── 정리 ──────────────────────────────────────────────────────────
onUnmounted(stopTicker);

// 타이머 분 변경 시 남은 시간 초기화 (setup 단계에서만)
watch(timerMinutes, () => {
  if (step.value === 'setup') remainingSeconds.value = timerMinutes.value * 60;
});

// ── 헬퍼 ──────────────────────────────────────────────────────────
const formatDuration = (secs) => {
  const h = Math.floor(secs / 3600);
  const m = Math.floor((secs % 3600) / 60);
  const s = secs % 60;
  if (h > 0) return `${h}시간 ${m}분`;
  if (m > 0) return `${m}분 ${s}초`;
  return `${s}초`;
};
</script>

<style scoped>
/* ── 오버레이 ──────────────────────────────────────────────────── */
.rs-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-md);
}

/* ── 모달 ──────────────────────────────────────────────────────── */
.rs-modal {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-xl);
  width: 100%;
  max-width: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-md);
}

/* ── 커버 ──────────────────────────────────────────────────────── */
.rs-cover-wrap {
  width: 90px;
  flex-shrink: 0;
}

.rs-cover {
  width: 90px;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-card);
}

.rs-cover-empty {
  background: var(--color-muted);
}

/* ── 타이틀 ───────────────────────────────────────────────────── */
.rs-title {
  font-size: 17px;
  font-weight: 700;
  text-align: center;
  margin: 0;
  color: var(--color-text-main);
}

.rs-author {
  font-size: 13px;
  margin: -8px 0 0;
  text-align: center;
}

.rs-running-title {
  font-size: 15px;
  font-weight: 600;
  text-align: center;
  color: var(--color-text-main);
  margin: 0;
  max-width: 260px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rs-page-hint {
  font-size: 13px;
  margin: -8px 0 0;
  text-align: center;
}

/* ── 섹션 ──────────────────────────────────────────────────────── */
.rs-section {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rs-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-sub);
}

/* ── 모드 탭 ──────────────────────────────────────────────────── */
.rs-mode-tabs {
  display: flex;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.rs-mode-tab {
  flex: 1;
  padding: 8px;
  font-size: 13px;
  font-weight: 500;
  background: transparent;
  border: none;
  cursor: pointer;
  color: var(--color-text-sub);
  transition: background 0.15s, color 0.15s;
}

.rs-mode-tab.active {
  background: var(--color-primary);
  color: #fff;
}

/* ── 시간 프리셋 버튼 ─────────────────────────────────────────── */
.rs-duration-btns {
  display: flex;
  flex-wrap: nowrap;
  gap: 6px;
}

.rs-dur-btn {
  flex: 1;
  padding: 5px 0;
  font-size: 13px;
  font-weight: 500;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: transparent;
  cursor: pointer;
  color: var(--color-text-sub);
  transition: all 0.15s;
}

.rs-dur-btn.active {
  border-color: var(--color-primary);
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 10%, transparent);
}

.rs-custom-dur {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* ── 원형 타이머 ──────────────────────────────────────────────── */
.rs-timer-wrap {
  position: relative;
  width: 160px;
  height: 160px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rs-ring {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.ring-bg {
  fill: none;
  stroke: var(--color-muted);
  stroke-width: 8;
}

.ring-fill {
  fill: none;
  stroke: var(--color-primary);
  stroke-width: 8;
  stroke-linecap: round;
  transition: stroke-dashoffset 1s linear;
}

.ring-fill.pulsing {
  stroke: #ef4444;
  animation: pulse-ring 1s ease-in-out infinite;
}

@keyframes pulse-ring {
  0%, 100% { opacity: 1; }
  50%       { opacity: 0.55; }
}

.rs-time-display {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.rs-time {
  font-size: 32px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--color-text-main);
  line-height: 1;
}

.rs-mode-label {
  font-size: 11px;
}

/* ── 뽀모도로 점 ──────────────────────────────────────────────── */
.rs-pomodoro-dots {
  display: flex;
  gap: 8px;
}

.pomo-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--color-muted);
  transition: background 0.3s;
}

.pomo-dot.done {
  background: var(--color-primary);
}

/* ── 완료 아이콘 ──────────────────────────────────────────────── */
.rs-finish-icon {
  font-size: 40px;
  line-height: 1;
}

.rs-finish-stat {
  font-size: 13px;
  margin: -8px 0 0;
  text-align: center;
}

/* ── 인라인 로그 폼 ───────────────────────────────────────────── */
.rs-textarea {
  width: 100%;
  min-height: 80px;
  resize: vertical;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 10px 12px;
  font-size: 14px;
  font-family: inherit;
  color: var(--color-text-main);
  background: var(--color-surface);
  box-sizing: border-box;
  transition: border-color 0.15s;
}

.rs-textarea:focus {
  outline: none;
  border-color: var(--color-primary);
}

.rs-textarea--tall {
  min-height: 110px;
}

.rs-log-preview {
  width: 100%;
  background: color-mix(in srgb, var(--color-primary) 7%, transparent);
  border-left: 3px solid var(--color-primary);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  padding: 10px 14px;
}

.rs-quote-preview {
  font-size: 13px;
  font-style: italic;
  color: var(--color-text-sub);
  margin: 0;
  line-height: 1.6;
  word-break: keep-all;
}

.rs-charcount {
  font-size: 11px;
  align-self: flex-end;
}

/* ── 페이지만 모드 힌트 ───────────────────────────────────────── */
.rs-pageonly-hint {
  font-size: 12px;
  text-align: center;
  margin: -4px 0 0;
}

/* ── 일시정지 중 로그 기록 버튼 ──────────────────────────────── */
.rs-log-btn {
  width: 100%;
  background: color-mix(in srgb, var(--color-primary) 10%, transparent);
  border: 1px dashed var(--color-primary);
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 600;
  padding: 9px;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: background 0.15s;
}

.rs-log-btn:hover {
  background: color-mix(in srgb, var(--color-primary) 18%, transparent);
}

/* ── 액션 버튼 ────────────────────────────────────────────────── */
.rs-actions {
  display: flex;
  gap: var(--space-sm);
  width: 100%;
  margin-top: var(--space-xs);
}

.rs-actions .btn {
  flex: 1;
}
</style>
