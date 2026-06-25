<template>
  <div class="rs-overlay" @click.self="handleOverlayClick">
    <div class="rs-modal">

      <!-- ── X 닫기 버튼 (항상 표시) ──────────────────────────────── -->
      <button
        class="rs-close-btn"
        @click="handleClose"
        aria-label="닫기"
      >✕</button>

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
            min="1"
            :max="effectiveTotal > 0 ? effectiveTotal : undefined"
            :class="['input', { 'input--error': startPageError }]"
            placeholder="1"
          />
          <!-- 트랙 + 페이지 수 같은 줄 -->
          <div v-if="effectiveTotal > 0" class="rs-page-inline">
            <div class="rs-page-track rs-page-track--simple">
              <div
                class="rs-page-track-fill"
                :class="{ 'rs-page-track-fill--error': startPageError }"
                :style="{ width: `${Math.min(100, Math.round(((startPage || 0) / effectiveTotal) * 100))}%` }"
              />
            </div>
            <span class="rs-page-inline-nums" :class="startPageError ? 'rs-inline-err' : 'muted'">
              {{ startPage || 0 }} / {{ effectiveTotal }}p
            </span>
          </div>
          <p v-if="startPageError" class="rs-field-error">{{ startPageError }}</p>
        </div>

        <!-- 모드 선택 -->
        <div class="rs-section">
          <label class="rs-label">모드</label>
          <div class="rs-mode-tabs">
            <button :class="['rs-mode-tab', { active: mode === 'timer' }]" @click="mode = 'timer'">타이머</button>
            <button :class="['rs-mode-tab', { active: mode === 'stopwatch' }]" @click="mode = 'stopwatch'">스톱워치</button>
            <button :class="['rs-mode-tab', { active: mode === 'pageonly' }]" @click="mode = 'pageonly'">페이지만</button>
          </div>
        </div>

        <p v-if="mode === 'pageonly'" class="rs-pageonly-hint muted">
          타이머 없이 읽은 페이지만 기록합니다.
        </p>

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
              type="number" min="1" max="120"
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
        <!-- 제목 + 로그 아이콘 -->
        <div class="rs-running-header">
          <p class="rs-running-title">{{ book.title }}</p>
          <button
            v-if="paused"
            class="rs-log-icon-btn"
            @click="openLogForm"
            title="로그 기록"
          >
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none"
              stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 20h9"/>
              <path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4Z"/>
            </svg>
          </button>
        </div>
        <p class="rs-page-hint muted">{{ startPage }}p 부터</p>

        <!-- 원형 타이머 (재생/일시정지 버튼 내부 포함) -->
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
            <!-- 재생/일시정지 버튼 — 원형 내부 하단 -->
            <button
              class="rs-play-pause-btn"
              @click="togglePause"
              :aria-label="paused ? '재개' : '일시정지'"
            >
              <svg v-if="paused" xmlns="http://www.w3.org/2000/svg" width="20" height="20"
                viewBox="0 0 24 24" fill="currentColor">
                <polygon points="5,3 19,12 5,21"/>
              </svg>
              <svg v-else xmlns="http://www.w3.org/2000/svg" width="20" height="20"
                viewBox="0 0 24 24" fill="currentColor">
                <rect x="6" y="4" width="4" height="16" rx="1"/>
                <rect x="14" y="4" width="4" height="16" rx="1"/>
              </svg>
            </button>
          </div>
        </div>

        <!-- 포모도로 사이클 표시 (타이머 모드만) -->
        <div v-if="mode === 'timer'" class="rs-pomodoro-dots">
          <span
            v-for="n in 4" :key="n"
            :class="['pomo-dot', n <= completedPomodoros ? 'done' : '']"
          />
        </div>

        <button class="btn outline rs-end-btn" @click="endSession">종료</button>

        <!-- 세션 중 기록한 로그 목록 -->
        <div v-if="sessionLogs.length > 0" class="rs-session-logs">
          <p class="rs-session-logs-title">이번 세션 기록</p>
          <ul class="rs-session-log-list">
            <li v-for="(log, idx) in sessionLogs" :key="idx" class="rs-session-log-item">
              <span class="rs-log-time muted">
                {{ log.time.getHours().toString().padStart(2,'0') }}:{{ log.time.getMinutes().toString().padStart(2,'0') }}
              </span>
              <span class="rs-log-page">{{ log.pageNum }}p</span>
              <span class="rs-log-quote muted">{{ log.quotedText }}</span>
            </li>
          </ul>
        </div>
      </template>

      <!-- ── STEP: LOG FORM ────────────────────────────────────────── -->
      <template v-else-if="step === 'log'">
        <div class="rs-log-header">
          <span class="rs-log-step-badge">{{ logStep }} / 2</span>
          <p class="rs-running-title">{{ book.title }}</p>
          <p class="rs-log-step-label muted">{{ logStep === 1 ? '구절 선택' : '생각 작성' }}</p>
        </div>

        <template v-if="logStep === 1">
          <div class="rs-section">
            <label class="rs-label">멈춘 페이지</label>
            <input
              v-model.number="logForm.pageNum"
              type="number" min="1"
              :max="effectiveTotal > 0 ? effectiveTotal : undefined"
              class="input"
              placeholder="0"
            />
            <div v-if="effectiveTotal > 0" class="rs-page-inline">
              <div class="rs-page-track rs-page-track--simple">
                <div
                  class="rs-page-track-fill"
                  :style="{ width: `${Math.min(100, Math.round(((logForm.pageNum || 0) / effectiveTotal) * 100))}%` }"
                />
              </div>
              <span class="rs-page-inline-nums muted">
                {{ logForm.pageNum || 0 }} / {{ effectiveTotal }}p
              </span>
            </div>
            <p v-if="logErrors.pageNum" class="error">{{ logErrors.pageNum }}</p>
          </div>

          <div class="rs-section">
            <label class="rs-label">멈춘 문장</label>
            <textarea
              v-model="logForm.quotedText"
              class="rs-textarea" maxlength="500"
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

        <template v-else>
          <div class="rs-log-preview">
            <blockquote class="rs-quote-preview">"{{ logForm.quotedText }}"</blockquote>
          </div>
          <div class="rs-section">
            <label class="rs-label">이 문장이 마음에 닿은 이유</label>
            <textarea
              v-model="logForm.comment"
              class="rs-textarea rs-textarea--tall" maxlength="1000"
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
            :max="effectiveTotal > 0 ? effectiveTotal : undefined"
            :class="['input', { 'input--error': endPageError }]"
            placeholder="0"
          />

          <!-- 전체 바에서 이번 세션 강조 표시 -->
          <div v-if="effectiveTotal > 0" class="rs-page-inline rs-page-inline--finish">
            <div
              class="rs-page-track rs-page-track--simple rs-page-track--finish"
              :style="{
                background: (() => {
                  const s = Math.min(100, Math.round(((startPage || 0) / effectiveTotal) * 100));
                  const e = Math.min(100, Math.round(((endPage || startPage || 0) / effectiveTotal) * 100));
                  return `linear-gradient(to right, var(--color-text-main) 0%, var(--color-text-main) ${s}%, var(--color-primary) ${s}%, var(--color-primary) ${e}%, var(--color-muted) ${e}%, var(--color-muted) 100%)`;
                })()
              }"
            />
            <span class="rs-page-inline-nums muted">
              {{ endPage || startPage }} / {{ effectiveTotal }}p
            </span>
          </div>
          <!-- 세션 범위 레이블 -->
          <div v-if="effectiveTotal > 0" class="rs-finish-range-labels muted">
            <span>{{ startPage }}p</span>
            <span>→</span>
            <span>{{ endPage || startPage }}p</span>
            <span class="rs-finish-pages-read">(+{{ Math.max(0, (endPage || startPage || 0) - (startPage || 0)) }}p)</span>
          </div>

          <p v-if="endPageError" class="rs-field-error">{{ endPageError }}</p>
        </div>

        <p v-if="saveError" class="error">{{ saveError }}</p>
        <div class="rs-actions">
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
import { updateLibraryBook } from '../../api/book';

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

const startPage = ref(Math.max(1, props.book.currentPage ?? 1));
const endPage = ref('');

// API/제출 에러 (서버 응답용)
const saveError = ref('');

const effectiveTotal = computed(() =>
  props.book.effectiveTotalPages ?? props.book.totalPages ?? 0
);

// ── 반응형 실시간 유효성 ──────────────────────────────────────────
const startPageError = computed(() => {
  const v = startPage.value;
  if (v === '' || v === null || v === undefined) return '';
  const n = Number(v);
  if (!Number.isInteger(n) || n < 1) return '1 이상의 숫자를 입력해 주세요.';
  if (effectiveTotal.value > 0 && n > effectiveTotal.value)
    return `전체 페이지(${effectiveTotal.value}p)를 초과할 수 없습니다.`;
  return '';
});

const endPageError = computed(() => {
  const v = endPage.value;
  if (v === '' || v === null || v === undefined) return '';
  const n = Number(v);
  if (!Number.isInteger(n) || n < 0) return '0 이상의 숫자를 입력해 주세요.';
  if (n < Number(startPage.value)) return `시작 페이지(${startPage.value}p) 이상이어야 합니다.`;
  if (effectiveTotal.value > 0 && n > effectiveTotal.value)
    return `전체 페이지(${effectiveTotal.value}p)를 초과할 수 없습니다.`;
  return '';
});

const sessionLogs = ref([]);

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
const ringCircumference = computed(() => 2 * Math.PI * 52);

const ringOffset = computed(() => {
  if (mode.value === 'timer') {
    const progress = remainingSeconds.value / totalTimerSeconds.value;
    return ringCircumference.value * (1 - progress);
  } else {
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
  if (startPageError.value) return; // computed 에러가 있으면 차단
  if (mode.value === 'pageonly') {
    elapsedSeconds.value = 0;
    endPage.value = startPage.value;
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
        completedPomodoros.value = Math.min(4, completedPomodoros.value + 1);
        stopTicker();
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

const closeLogForm = () => { step.value = 'running'; };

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
      isbn:       props.book.isbn,
      pageNum:    logForm.pageNum,
      quotedText: logForm.quotedText,
      comment:    logForm.comment,
      logDate:    logForm.logDate,
    });
    sessionLogs.value.push({
      time: new Date(),
      pageNum: logForm.pageNum,
      quotedText: logForm.quotedText,
    });
    step.value = 'running';
  } catch (err) {
    logErrors.comment = err.response?.data?.message || '저장에 실패했습니다.';
  } finally {
    logLoading.value = false;
  }
};

const endSession = () => {
  stopTicker();
  endPage.value = startPage.value;
  step.value = 'finish';
};

// ── 저장 ──────────────────────────────────────────────────────────
const saveLoading = ref(false);

const saveSession = async () => {
  if (endPageError.value) return; // computed 에러 있으면 차단
  if (endPage.value === '' || endPage.value === null || endPage.value === undefined) return;
  const parsed = Number(endPage.value);
  // 마지막 읽은 페이지 기준으로 책 상태 결정
  const newStatus = (effectiveTotal.value > 0 && parsed >= effectiveTotal.value)
    ? 'COMPLETED'
    : 'READING';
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
    // 읽기 세션 저장과 별도로 책 상태·현재페이지를 명시적으로 갱신
    await updateLibraryBook(props.book.userBookId, {
      currentPage: parsed,
      status:      newStatus,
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
      status:    newStatus,
    });
    emit('close');
  } catch (err) {
    saveError.value = err.response?.data?.message || '저장에 실패했습니다. 다시 시도해 주세요.';
  } finally {
    saveLoading.value = false;
  }
};

// ── X 버튼 핸들러 ─────────────────────────────────────────────────
const handleClose = () => {
  if (step.value === 'running') {
    // running 중 X → 종료로 전환
    endSession();
  } else {
    emit('close');
  }
};

// ── 오버레이 클릭 ─────────────────────────────────────────────────
const handleOverlayClick = () => {
  if (step.value === 'running' || step.value === 'log') return;
  emit('close');
};

onUnmounted(stopTicker);

watch(timerMinutes, () => {
  if (step.value === 'setup') remainingSeconds.value = timerMinutes.value * 60;
});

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
  background: rgba(0, 0, 0, 0.60);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-md);
}

/* ── 모달 ──────────────────────────────────────────────────────── */
.rs-modal {
  position: relative;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl, 24px);
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.18);
  padding: var(--space-xl);
  width: 100%;
  max-width: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-md);
}

/* ── X 닫기 버튼 ──────────────────────────────────────────────── */
.rs-close-btn {
  position: absolute;
  top: var(--space-sm);
  right: var(--space-sm);
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--color-text-sub);
  font-size: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.rs-close-btn:hover {
  background: var(--color-muted);
  color: var(--color-text-main);
}

/* ── 커버 ──────────────────────────────────────────────────────── */
.rs-cover-wrap { width: 90px; flex-shrink: 0; }
.rs-cover {
  width: 90px;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-card);
}
.rs-cover-empty { background: var(--color-muted); }

/* ── 타이틀 ───────────────────────────────────────────────────── */
.rs-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 17px;
  font-weight: 700;
  text-align: center;
  margin: 0;
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}
.rs-author { font-size: 13px; margin: -8px 0 0; text-align: center; }

/* ── running 헤더 ─────────────────────────────────────────────── */
.rs-running-header {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 280px;
  width: 100%;
  justify-content: center;
}
.rs-running-title {
  font-size: 15px;
  font-weight: 600;
  text-align: center;
  color: var(--color-text-main);
  margin: 0;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rs-page-hint { font-size: 13px; margin: -8px 0 0; text-align: center; }

/* 로그 아이콘 */
.rs-log-icon-btn {
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  border: none;
  background: transparent;
  color: var(--color-text-sub);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
  transition: color 0.15s;
}
.rs-log-icon-btn:hover { color: var(--color-primary); }

/* ── 원형 타이머 ──────────────────────────────────────────────── */
.rs-timer-wrap {
  position: relative;
  width: 180px;
  height: 180px;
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
.ring-bg { fill: none; stroke: var(--color-muted); stroke-width: 8; }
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

/* 원형 내부 콘텐츠 */
.rs-time-display {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
}
.rs-time {
  font-size: 30px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--color-text-main);
  line-height: 1;
}
.rs-mode-label { font-size: 10px; }

/* 재생/일시정지 — 원형 내부 */
.rs-play-pause-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--color-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.rs-play-pause-btn:hover {
  background: color-mix(in srgb, var(--color-primary) 12%, transparent);
}

/* 종료 버튼 */
.rs-end-btn { width: 100%; }

/* ── 뽀모도로 점 ──────────────────────────────────────────────── */
.rs-pomodoro-dots { display: flex; gap: 8px; }
.pomo-dot {
  width: 10px; height: 10px;
  border-radius: 50%;
  background: var(--color-muted);
  transition: background 0.3s;
}
.pomo-dot.done { background: var(--color-primary); }

/* ── 섹션 ──────────────────────────────────────────────────────── */
.rs-section { width: 100%; display: flex; flex-direction: column; gap: 8px; }
.rs-label { font-size: 13px; font-weight: 600; color: var(--color-text-sub); }

/* ── 모드 탭 ──────────────────────────────────────────────────── */
.rs-mode-tabs {
  display: flex;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
}
.rs-mode-tab {
  flex: 1; padding: 8px;
  font-size: 13px; font-weight: 500;
  background: transparent; border: none;
  cursor: pointer; color: var(--color-text-sub);
  transition: background 0.15s, color 0.15s;
}
.rs-mode-tab.active { background: var(--color-primary); color: #fff; }

/* ── 시간 프리셋 ─────────────────────────────────────────────── */
.rs-duration-btns { display: flex; flex-wrap: nowrap; gap: 6px; }
.rs-dur-btn {
  flex: 1; padding: 5px 0;
  font-size: 13px; font-weight: 500;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: transparent; cursor: pointer;
  color: var(--color-text-sub); transition: all 0.15s;
}
.rs-dur-btn.active {
  border-color: var(--color-primary);
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 10%, transparent);
}
.rs-custom-dur { display: flex; align-items: center; gap: 8px; }

/* ── 완료 아이콘 ──────────────────────────────────────────────── */
.rs-finish-icon { font-size: 40px; line-height: 1; }
.rs-finish-stat { font-size: 13px; margin: -8px 0 0; text-align: center; }

/* ── 페이지 인라인 (트랙 + 숫자 같은 줄) ─────────────────────── */
.rs-page-inline {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}
.rs-page-inline--finish {
  margin-top: 4px;
}
.rs-page-track--simple {
  flex: 1;
  min-width: 0;
  height: 5px;
  background: var(--color-muted);
  border-radius: 3px;
  overflow: hidden;
  position: relative;
}
.rs-page-track--simple .rs-page-track-fill {
  height: 100%;
  background: var(--color-primary);
  border-radius: 3px;
  transition: width 0.25s;
}
.rs-page-inline-nums {
  font-size: 11px;
  white-space: nowrap;
  flex-shrink: 0;
}

/* ── finish 세션 강조 트랙 (기존 심플 바와 동일 스타일, gradient로 세션 구간 강조) ── */
.rs-page-track--finish {
  height: 6px;
}
/* 범위 레이블 */
.rs-finish-range-labels {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  padding-top: 2px;
}
.rs-finish-pages-read {
  color: var(--color-primary);
  font-weight: 600;
}

/* ── 에러 상태 ───────────────────────────────────────────────── */
.input--error {
  border-color: #ef4444 !important;
  background: color-mix(in srgb, #ef4444 6%, transparent);
}
.rs-field-error {
  font-size: 12px;
  color: #ef4444;
  margin: 4px 0 0;
  animation: rs-shake 0.25s ease;
}
.rs-inline-err {
  color: #ef4444;
}
.rs-page-track-fill--error {
  background: #ef4444 !important;
}
@keyframes rs-shake {
  0%   { transform: translateX(0); }
  25%  { transform: translateX(-4px); }
  75%  { transform: translateX(4px); }
  100% { transform: translateX(0); }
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
.rs-textarea:focus { outline: none; border-color: var(--color-primary); }
.rs-textarea--tall { min-height: 110px; }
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
.rs-charcount { font-size: 11px; align-self: flex-end; }
.rs-pageonly-hint { font-size: 12px; text-align: center; margin: -4px 0 0; }

/* ── 액션 버튼 ────────────────────────────────────────────────── */
.rs-actions { display: flex; gap: var(--space-sm); width: 100%; margin-top: var(--space-xs); }
.rs-actions .btn { flex: 1; }

/* ── 세션 중 로그 목록 ────────────────────────────────────────── */
.rs-session-logs {
  width: 100%;
  border-top: 1px solid var(--color-border);
  padding-top: var(--space-sm);
  margin-top: var(--space-xs);
}
.rs-session-logs-title { font-size: 12px; font-weight: 600; color: var(--color-text-sub); margin: 0 0 6px; }
.rs-session-log-list {
  list-style: none;
  margin: 0; padding: 0;
  display: flex; flex-direction: column; gap: 6px;
  max-height: 120px; overflow-y: auto;
}
.rs-session-log-item { display: flex; align-items: baseline; gap: 6px; font-size: 12px; }
.rs-log-time { font-size: 11px; white-space: nowrap; flex-shrink: 0; }
.rs-log-page { font-weight: 600; color: var(--color-primary); white-space: nowrap; flex-shrink: 0; }
.rs-log-quote { font-size: 11px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ── 로그 폼 헤더 ─────────────────────────────────────────────── */
.rs-log-header { width: 100%; display: flex; flex-direction: column; align-items: center; gap: 4px; }
.rs-log-step-badge {
  font-size: 11px; font-weight: 700;
  color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 12%, transparent);
  border-radius: 99px;
  padding: 2px 10px;
}
.rs-log-step-label { font-size: 12px; margin: 0; }
</style>
