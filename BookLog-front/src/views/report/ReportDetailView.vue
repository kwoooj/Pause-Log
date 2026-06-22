<template>
  <div class="report-page">

    <!-- 로딩 -->
    <div v-if="loading" class="state-box">
      <p>📚 리포트를 불러오는 중...</p>
    </div>

    <!-- PENDING -->
    <div v-else-if="report && report.status === 'PENDING'" class="state-box pending">
      <p>⏳ AI가 독서 리포트를 생성하고 있습니다.</p>
      <p class="sub">잠시 후 다시 확인해 주세요.</p>
    </div>

    <!-- FAILED -->
    <div v-else-if="report && report.status === 'FAILED'" class="state-box failed">
      <p>⚠️ 리포트 생성에 실패했습니다.</p>
      <button class="btn-primary" @click="handleGenerate">다시 발행하기</button>
    </div>

    <!-- 리포트 없음 -->
    <div v-else-if="notFound" class="state-box">
      <p>아직 발행된 리포트가 없습니다.</p>
      <p class="sub">퍼즈 로그 5건 이상 작성 후 리포트를 발행할 수 있습니다.</p>
      <button class="btn-primary" :disabled="generating" @click="handleGenerate">
        {{ generating ? '생성 중...' : '📝 리포트 발행하기' }}
      </button>
    </div>

    <!-- 오류 -->
    <div v-else-if="error" class="state-box error">
      <p>{{ error }}</p>
    </div>

    <!-- COMPLETED -->
    <template v-else-if="report && report.status === 'COMPLETED' && parsedSummary">

      <!-- 상단 버튼 바 -->
      <div class="top-actions">
        <button class="btn-outline" :disabled="generating" @click="handleGenerate">
          🔄 {{ generating ? '생성 중...' : '리포트 재발행' }}
        </button>
        <button class="btn-outline">↗ Share Report</button>
        <button class="btn-outline">↓ Save as Image</button>
        <button class="btn-outline">📄 PDF로 내보내기</button>
      </div>

      <!-- ① 헤더 카드 -->
      <div class="header-card">
        <img
          v-if="book && book.coverUrl"
          :src="book.coverUrl"
          alt="책 표지"
          class="cover"
        />
        <div v-else class="cover-placeholder" />

        <div class="header-body">
          <div class="header-title-row">
            <div>
              <h1 class="book-title">{{ book ? book.title : report.isbn }}</h1>
              <p v-if="book" class="book-author">{{ book.author }}</p>
            </div>
            <span class="ai-badge">AI가 관련 나에게의 책 소개</span>
          </div>

          <!-- AI 책 소개 -->
          <p v-if="parsedSummary.bookIntroduction" class="book-intro">
            {{ parsedSummary.bookIntroduction }}
          </p>

          <!-- 독서 통계 -->
          <div class="reading-stats">
            <span v-if="readStartDate" class="stat">
              📅 읽기 기간 <strong>{{ readStartDate }} ~ {{ readCompleteDate }}</strong>
              <em v-if="readDays">({{ readDays }}일)</em>
            </span>
            <span class="stat">✏️ 쌓인 기록 <strong>{{ report.logCount }}개</strong></span>
          </div>

          <!-- AI 키워드 태그 -->
          <div v-if="parsedSummary.keywords?.length" class="keywords">
            <span
              v-for="kw in parsedSummary.keywords"
              :key="kw"
              class="keyword-tag"
            >#{{ kw }}</span>
          </div>
        </div>
      </div>

      <!-- ② 생각의 흐름 변화 (AI flowSegments — 4단계) -->
      <section
        v-if="parsedSummary.flowSegments?.length"
        class="report-section"
      >
        <h2 class="section-title">생각의 흐름 변화</h2>
        <div class="timeline">
          <div
            v-for="(seg, idx) in parsedSummary.flowSegments"
            :key="idx"
            class="timeline-item"
          >
            <div class="timeline-marker">
              <div class="timeline-dot" />
              <div v-if="idx < parsedSummary.flowSegments.length - 1" class="timeline-line" />
            </div>
            <div class="timeline-content">
              <span class="flow-tag">{{ seg.tag }}</span>
              <blockquote class="flow-quote">"{{ seg.mainLog }}"</blockquote>
              <p class="flow-insight">{{ seg.insight }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- ③ 반복으로 나타난 주제 + 나는 어떤 독자였나 (2열) -->
      <div
        v-if="parsedSummary.themes?.length || parsedSummary.readingStyle?.length"
        class="two-col-section"
      >
        <!-- 반복된 주제 -->
        <section v-if="parsedSummary.themes?.length" class="report-section col-section">
          <h2 class="section-title">반복으로 나타난 주제</h2>
          <div class="themes-list">
            <div
              v-for="(theme, idx) in parsedSummary.themes"
              :key="theme.name || idx"
              class="theme-item"
            >
              <div class="theme-header-row">
                <span class="theme-name">{{ theme.name }}</span>
                <span class="theme-pct">{{ themePercent(idx) }}%</span>
              </div>
              <div class="progress-bar">
                <div class="progress-fill" :style="{ width: themePercent(idx) + '%' }" />
              </div>
              <p v-if="theme.description" class="theme-desc">{{ theme.description }}</p>
            </div>
          </div>
        </section>

        <!-- 나는 어떤 독자였나 -->
        <section v-if="parsedSummary.readingStyle?.length" class="report-section col-section">
          <h2 class="section-title">당신은 이렇게 읽는 사람입니다</h2>
          <div class="style-list">
            <div
              v-for="(s, idx) in parsedSummary.readingStyle"
              :key="s.type || idx"
              class="style-card"
            >
              <span class="style-icon">{{ styleIcon(idx) }}</span>
              <div>
                <p class="style-type">{{ s.type }}</p>
                <p class="style-desc">{{ s.description }}</p>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- ④ AI가 발견한 흥미로운 인사이트 -->
      <section
        v-if="parsedSummary.insights?.length"
        class="report-section"
      >
        <h2 class="section-title">AI가 발견한 흥미로운 인사이트</h2>
        <div class="insights-grid">
          <div
            v-for="(ins, idx) in parsedSummary.insights"
            :key="ins.title || idx"
            class="insight-card"
          >
            <div class="insight-icon">{{ insightIcon(idx) }}</div>
            <h3 class="insight-title">{{ ins.title }}</h3>
            <p class="insight-desc">{{ ins.description }}</p>
          </div>
        </div>
      </section>

    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { fetchReportByIsbn, generateReport } from '../../api/report'
import { getBookDetail, fetchLibrary } from '../../api/book'

const route = useRoute()
const isbn  = route.params.isbn

const report     = ref(null)
const book       = ref(null)
const loading    = ref(true)
const notFound   = ref(false)
const error      = ref(null)
const generating = ref(false)
let pollTimer = null

const readStartDate    = ref(null)
const readCompleteDate = ref(null)
const readDays         = ref(null)

// AI JSON 파싱
const parsedSummary = computed(() => {
  if (!report.value?.aiSummary) return null
  try {
    return JSON.parse(report.value.aiSummary)
  } catch {
    return null
  }
})

// 주제 프로그레스바 비율 (반복 강도 순 가정)
function themePercent(idx) {
  const base = [92, 78, 65, 48, 41]
  return base[idx] ?? Math.max(20, 41 - (idx - 4) * 10)
}

// 독서 스타일 아이콘
const STYLE_ICONS = ['💡', '🔍', '🌊']
function styleIcon(idx) {
  return STYLE_ICONS[idx % STYLE_ICONS.length]
}

// 인사이트 아이콘
const INSIGHT_ICONS = ['👁', '📈', '💬']
function insightIcon(idx) {
  return INSIGHT_ICONS[idx % INSIGHT_ICONS.length]
}

// ── API 로드 함수 ──

async function loadReport() {
  loading.value = true
  notFound.value = false
  error.value = null
  try {
    const res = await fetchReportByIsbn(isbn)
    report.value = res.data
  } catch (e) {
    const status = e.response?.status
    if (status === 404 || status === 400) {
      notFound.value = true
    } else {
      error.value = e.response?.data?.message || '리포트를 불러오는 중 오류가 발생했습니다.'
    }
  } finally {
    loading.value = false
  }
}

async function loadBook() {
  try {
    const res = await getBookDetail(isbn)
    book.value = res.data
  } catch { /* 책 정보 없어도 표시 가능 */ }
}

async function loadReadingPeriod() {
  try {
    const res = await fetchLibrary()
    const list = Array.isArray(res.data) ? res.data : (res.data?.books ?? [])
    const entry = list.find(b => b.isbn === isbn)
    if (entry?.readStartDate) {
      readStartDate.value    = entry.readStartDate
      readCompleteDate.value = entry.readCompleteDate ?? '-'
      if (entry.readCompleteDate) {
        const diff = Math.round(
          (new Date(entry.readCompleteDate) - new Date(entry.readStartDate))
          / (1000 * 60 * 60 * 24)
        )
        readDays.value = diff > 0 ? diff : null
      }
    }
  } catch { /* 기간 정보 없어도 무시 */ }
}

function startPolling() {
  stopPolling()
  pollTimer = setInterval(async () => {
    try {
      const res = await fetchReportByIsbn(isbn)
      const status = res.data?.status
      if (status === 'COMPLETED') {
        report.value = res.data
        stopPolling()
      } else if (status === 'FAILED') {
        report.value = res.data
        stopPolling()
      }
    } catch { /* 아직 없으면 계속 폴링 */ }
  }, 3000)
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

async function handleGenerate() {
  generating.value = true
  error.value = null
  try {
    await generateReport(isbn)
    report.value  = { status: 'PENDING' }
    notFound.value = false
    startPolling()
  } catch (e) {
    const msg = e.response?.data?.message || e.response?.data || '리포트 발행에 실패했습니다.'
    error.value = typeof msg === 'string' ? msg : JSON.stringify(msg)
  } finally {
    generating.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadReport(), loadBook(), loadReadingPeriod()])
  // 마운트 시 이미 PENDING 상태면 폴링 시작
  if (report.value?.status === 'PENDING') {
    startPolling()
  }
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.report-page {
  max-width: 760px;
  margin: 0 auto;
  padding: 24px 16px 80px;
}

/* 상태 박스 */
.state-box {
  text-align: center;
  padding: 60px 20px;
  color: #555;
}
.state-box .sub  { font-size: 14px; color: #999; margin-top: 8px; }
.state-box.pending { color: #7c6ef2; }
.state-box.failed  { color: #e04e4e; }

/* 버튼 */
.btn-primary {
  margin-top: 16px;
  padding: 10px 24px;
  background: #7c6ef2;
  color: #fff;
  border: none;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
}
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }

/* 상단 액션 바 */
.top-actions {
  display: flex;
  gap: 8px;
  justify-content: center;
  flex-wrap: wrap;
  margin-bottom: 28px;
}
.btn-outline {
  padding: 8px 18px;
  border: 1px solid #d0c9f8;
  border-radius: 20px;
  background: #fff;
  color: #5a4fcf;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.15s;
}
.btn-outline:hover    { background: #f0eeff; }
.btn-outline:disabled { opacity: 0.6; cursor: not-allowed; }

/* ① 헤더 카드 */
.header-card {
  display: flex;
  gap: 24px;
  background: #fff;
  border: 1px solid #eee;
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 40px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}
.cover {
  width: 100px;
  height: 145px;
  object-fit: cover;
  border-radius: 8px;
  box-shadow: 0 3px 10px rgba(0,0,0,0.18);
  flex-shrink: 0;
}
.cover-placeholder {
  width: 100px;
  height: 145px;
  background: #eee;
  border-radius: 8px;
  flex-shrink: 0;
}
.header-body { flex: 1; min-width: 0; }
.header-title-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.book-title  { font-size: 20px; font-weight: 700; margin: 0 0 4px; color: #111; }
.book-author { font-size: 13px; color: #888; margin: 0; }
.ai-badge {
  background: #f0eeff;
  color: #7c6ef2;
  font-size: 11px;
  padding: 4px 10px;
  border-radius: 12px;
  white-space: nowrap;
  flex-shrink: 0;
}
.book-intro {
  font-size: 14px;
  line-height: 1.85;
  color: #333;
  margin: 0 0 14px;
}
.reading-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 14px;
}
.stat {
  font-size: 12px;
  color: #666;
  display: flex;
  align-items: center;
  gap: 4px;
}
.stat strong { color: #222; font-weight: 600; }
.stat em     { font-style: normal; color: #7c6ef2; margin-left: 2px; }
.keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.keyword-tag {
  background: #f0eeff;
  color: #7c6ef2;
  padding: 3px 11px;
  border-radius: 20px;
  font-size: 12px;
}

/* 공통 섹션 */
.report-section  { margin-bottom: 44px; }
.section-title   { font-size: 18px; font-weight: 700; color: #1a1a1a; margin: 0 0 20px; }

/* ② 타임라인 */
.timeline { display: flex; flex-direction: column; }
.timeline-item {
  display: flex;
  gap: 16px;
}
.timeline-marker {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  width: 16px;
}
.timeline-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid #7c6ef2;
  background: #fff;
  flex-shrink: 0;
  margin-top: 4px;
}
.timeline-line {
  width: 2px;
  flex: 1;
  background: #e0daf8;
  min-height: 24px;
  margin: 4px 0;
}
.timeline-content { flex: 1; padding-bottom: 28px; }
.flow-tag {
  display: inline-block;
  background: #7c6ef2;
  color: #fff;
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 12px;
  margin-bottom: 10px;
}
.flow-quote {
  margin: 0 0 8px;
  padding: 10px 14px;
  background: #fafafa;
  border: 1px solid #ebebeb;
  border-radius: 8px;
  font-size: 14px;
  color: #333;
  font-style: italic;
  line-height: 1.75;
}
.flow-insight {
  font-size: 13px;
  color: #666;
  line-height: 1.75;
  margin: 0;
}

/* ③ 2열 레이아웃 */
.two-col-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  margin-bottom: 44px;
}
.col-section { margin-bottom: 0; }

/* 반복된 주제 */
.themes-list { display: flex; flex-direction: column; gap: 16px; }
.theme-item {}
.theme-header-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}
.theme-name { font-size: 14px; font-weight: 600; color: #222; }
.theme-pct  { font-size: 12px; color: #7c6ef2; font-weight: 600; }
.progress-bar {
  height: 6px;
  background: #ebe8fb;
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 6px;
}
.progress-fill {
  height: 100%;
  background: #7c6ef2;
  border-radius: 4px;
  transition: width 0.5s ease;
}
.theme-desc { font-size: 12px; color: #777; line-height: 1.65; margin: 0; }

/* 나는 어떤 독자였나 */
.style-list { display: flex; flex-direction: column; gap: 14px; }
.style-card {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}
.style-icon  { font-size: 20px; flex-shrink: 0; margin-top: 2px; }
.style-type  { font-size: 14px; font-weight: 700; color: #222; margin: 0 0 4px; }
.style-desc  { font-size: 13px; color: #666; line-height: 1.7; margin: 0; }

/* ④ 인사이트 3열 */
.insights-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.insight-card {
  background: #fafafa;
  border: 1px solid #ebebeb;
  border-radius: 12px;
  padding: 18px 16px;
}
.insight-icon  { font-size: 22px; margin-bottom: 10px; }
.insight-title { font-size: 14px; font-weight: 700; color: #222; margin: 0 0 8px; }
.insight-desc  { font-size: 13px; color: #666; line-height: 1.7; margin: 0; }

/* 반응형 */
@media (max-width: 600px) {
  .header-card     { flex-direction: column; }
  .two-col-section { grid-template-columns: 1fr; }
  .insights-grid   { grid-template-columns: 1fr; }
  .header-title-row { flex-direction: column; }
}
</style>
