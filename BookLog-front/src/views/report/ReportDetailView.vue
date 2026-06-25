<template>
  <div class="report-page">

    <!-- 로딩 -->
    <div v-if="loading" class="state-box">
      <p>📚 리포트를 불러오는 중...</p>
    </div>

    <!-- PENDING -->
    <div v-else-if="report && report.status === 'PENDING'" class="state-box pending">
      <p>AI가 독서 리포트를 생성하고 있습니다.</p>
      <p class="sub">잠시 후 자동으로 업데이트됩니다.</p>
      <div class="loading-bar-track">
        <div class="loading-bar-fill" />
      </div>
    </div>

    <!-- FAILED -->
    <div v-else-if="report && report.status === 'FAILED'" class="state-box failed">
      <p>⚠️ 리포트 생성에 실패했습니다.</p>
      <button class="btn-primary" @click="handleGenerate">다시 발행하기</button>
      <template v-if="previousReport">
        <p class="sub" style="margin-top: 20px;">이전 리포트로 돌아가시겠습니까?</p>
        <button class="btn-outline" style="margin-top: 8px;" @click="restorePreviousReport">이전 리포트로 돌아가기</button>
      </template>
    </div>

    <!-- 리포트 없음 -->
    <div v-else-if="notFound" class="state-box report-empty-box">
      <span class="report-empty-eyebrow">Reading Report</span>
      <h1 class="report-empty-title">이 책의 독서 리포트를 만들어 보세요.</h1>
      <div class="report-empty-preview" aria-label="리포트 구성">
        <div class="preview-item">
          <span class="preview-label">생각의 흐름</span>
          <span class="preview-text">기록이 쌓인 순서대로 독서의 변화를 정리합니다.</span>
        </div>
        <div class="preview-item">
          <span class="preview-label">자주 머문 단어</span>
          <span class="preview-text">인용과 감상에서 반복된 키워드를 뽑아냅니다.</span>
        </div>
        <div class="preview-item">
          <span class="preview-label">다음 책 추천</span>
          <span class="preview-text">이번 독서와 이어지는 책을 제안합니다.</span>
        </div>
      </div>
      <p v-if="reportRequirementWarning" class="report-empty-warning">
        현재 작성하신 로그는 {{ reportRequirementCount }}건으로, 5건 미만입니다.
      </p>
      <button class="btn-primary report-empty-action" :disabled="generating" @click="handleGenerate">
        {{ generating ? '리포트 생성 중...' : '리포트 발행하기' }}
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
        <button class="btn-regenerate" :disabled="generating" @click="handleGenerate">
          <span class="btn-regenerate-icon">↻</span>
          {{ generating ? '생성 중...' : '리포트 재발행' }}
        </button>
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
          <!-- 책 제목 · 저자 -->
          <span class="report-eyebrow">Reading Report</span>
          <h1 class="book-title">{{ book ? book.title : report.isbn }}</h1>
          <p v-if="book" class="book-author">{{ book.author }}</p>

          <!-- 구분선 -->
          <div class="header-divider" />

          <!-- AI 책 소개 -->
          <p v-if="parsedSummary.bookIntroduction" class="book-intro">
            {{ parsedSummary.bookIntroduction }}
          </p>

          <!-- 독서 통계 -->
          <div class="reading-stats">
            <div v-if="readStartDate" class="stat-meta">
              <span class="stat-key" aria-label="읽기 기간" title="읽기 기간">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
                  <path d="M4 4.5A2.5 2.5 0 0 1 6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15Z" />
                </svg>
              </span>
              <span class="stat-val">{{ readDays ? readDays + '일' : '—' }}</span>
              <span v-if="readDays" class="stat-range">{{ readStartDate }} ~ {{ readCompleteDate }}</span>
            </div>
            <span v-if="readStartDate" class="stat-sep">·</span>
            <div class="stat-meta">
              <span class="stat-key" aria-label="기록" title="기록">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M12 20h9" />
                  <path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z" />
                </svg>
              </span>
              <span class="stat-val">{{ report.logCount }}개</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ② 단어 빈도 -->
      <section
        v-if="parsedSummary?.topQuoteWords?.length || parsedSummary?.topInsightWords?.length"
        class="word-freq-section"
      >
        <div class="word-freq-grid">
          <div v-if="parsedSummary.topQuoteWords?.length" class="word-freq-card">
            <div class="word-freq-header">
              <span class="word-freq-icon">📖</span>
              <span class="word-freq-title">인용구에서 자주 남긴 단어</span>
            </div>
            <div class="word-tags">
              <span
                v-for="(item, i) in parsedSummary.topQuoteWords"
                :key="'q-' + i"
                class="word-tag word-tag-quote"
                :class="'rank-' + (i + 1)"
              >
                <span class="word-rank">{{ i + 1 }}</span>
                <span class="word-text">{{ item.word ?? item }}</span>
                <span class="word-meta">
                  <span v-if="item.count" class="word-count">{{ item.count }}회</span>
                  <span v-if="item.pages?.length" class="word-pages">
                    p.{{ item.pages.join(', ') }}
                  </span>
                </span>
              </span>
            </div>
          </div>

          <div v-if="parsedSummary.topInsightWords?.length" class="word-freq-card">
            <div class="word-freq-header">
              <span class="word-freq-icon">💭</span>
              <span class="word-freq-title">생각에서 자주 남긴 단어</span>
            </div>
            <div class="word-tags">
              <span
                v-for="(item, i) in parsedSummary.topInsightWords"
                :key="'i-' + i"
                class="word-tag word-tag-insight"
                :class="'rank-' + (i + 1)"
              >
                <span class="word-rank">{{ i + 1 }}</span>
                <span class="word-text">{{ item.word ?? item }}</span>
                <span class="word-meta">
                  <span v-if="item.count" class="word-count">{{ item.count }}회</span>
                  <span v-if="item.pages?.length" class="word-pages">
                    p.{{ item.pages.join(', ') }}
                  </span>
                </span>
              </span>
            </div>
          </div>
        </div>
      </section>

      <!-- ③ 생각의 흐름 변화 -->
      <section
        v-if="parsedSummary.flowSegments?.length"
        class="report-section"
      >
        <!-- 수평 타임라인 -->
        <div class="flow-timeline">
          <!-- 스텝 레일 -->
          <div class="flow-rail">
            <div class="flow-track-bg">
              <div class="flow-track-fill" :style="{ width: flowProgressWidth }" />
            </div>
            <div
              v-for="(seg, i) in parsedSummary.flowSegments"
              :key="'step-' + i"
              class="flow-step"
              :class="{ active: i === currentFlowIndex, passed: i < currentFlowIndex }"
              @click="currentFlowIndex = i"
            >
              <span class="flow-step-tag">{{ seg.tag }}</span>
              <div class="flow-step-dot">{{ i + 1 }}</div>
            </div>
          </div>

          <!-- 전체 로그 카드 (선택된 것만 강조) -->
          <div class="flow-cards">
            <div
              v-for="(seg, i) in parsedSummary.flowSegments"
              :key="'card-' + i"
              class="flow-card"
              :class="{ active: i === currentFlowIndex }"
              @click="currentFlowIndex = i"
            >
              <div class="flow-card-top">
                <span class="flow-card-tag">{{ seg.tag }}</span>
                <span class="flow-card-meta">
                  <span v-if="seg.pageNum">p.{{ seg.pageNum }}</span>
                  <span v-if="seg.logDate"> · {{ seg.logDate }}</span>
                </span>
              </div>
              <blockquote class="flow-quote">"{{ seg.mainLog }}"</blockquote>
              <p class="flow-insight">{{ seg.insight }}</p>
            </div>
          </div>
        </div>

      </section>

      <!-- ④ 다음에 읽으면 좋을 책 -->
      <section
        v-if="parsedSummary?.recommendedBooks?.length"
        class="report-section recommend-section"
      >
        <div class="recommend-header">
          <span class="recommend-icon">✨</span>
          <span class="recommend-title">다음에 읽으면 좋을 책</span>
        </div>
        <div class="recommend-grid">
          <div
            v-for="(rec, i) in enrichedRecommendations"
            :key="'rec-' + i"
            class="recommend-card"
            :class="{ clickable: rec.isbn }"
            @click="rec.isbn && goToBook(rec.isbn)"
          >
            <!-- 표지 -->
            <div class="rec-cover-wrap">
              <img
                v-if="rec.coverUrl"
                :src="rec.coverUrl"
                :alt="rec.title"
                class="rec-cover"
              />
              <div v-else class="rec-cover-placeholder">
                <span class="rec-cover-num">0{{ i + 1 }}</span>
              </div>
            </div>
            <!-- 본문 -->
            <div class="recommend-card-body">
              <p class="rec-title">{{ rec.title }}</p>
              <p class="rec-author">{{ rec.author }}</p>
              <div v-if="rec.tags?.length" class="rec-tags">
                <span v-for="tag in rec.tags" :key="tag" class="rec-tag"># {{ tag }}</span>
              </div>
              <p class="rec-reason">{{ rec.reason }}</p>
            </div>
          </div>
        </div>
      </section>

    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchReportByIsbn, generateReport } from '../../api/report'
import { getBookDetail, fetchLibrary, searchBooks } from '../../api/book'
import { fetchMyBookLogs } from '../../api/pauselog'

const route  = useRoute()
const router = useRouter()
const isbn   = route.params.isbn

const report          = ref(null)
const previousReport  = ref(null)
const book            = ref(null)
const loading         = ref(true)
const notFound        = ref(false)
const error           = ref(null)
const generating      = ref(false)
const reportRequirementWarning = ref(false)
const reportRequirementCount = ref(0)
const currentFlowIndex = ref(0)
let pollTimer = null

const readStartDate          = ref(null)
const readCompleteDate       = ref(null)
const readDays               = ref(null)
const enrichedRecommendations = ref([])

// AI JSON 파싱
const parsedSummary = computed(() => {
  if (!report.value?.aiContext) return null
  try {
    return JSON.parse(report.value.aiContext)
  } catch {
    return null
  }
})

// 타임라인 프로그레스 너비 (0% ~ 100%)
const flowProgressWidth = computed(() => {
  const segs = parsedSummary.value?.flowSegments
  if (!segs || segs.length <= 1) return '0%'
  return `${(currentFlowIndex.value / (segs.length - 1)) * 100}%`
})

// 카드 네비게이션
function prevFlow() {
  if (currentFlowIndex.value > 0) currentFlowIndex.value--
}
function nextFlow() {
  const max = (parsedSummary.value?.flowSegments?.length ?? 1) - 1
  if (currentFlowIndex.value < max) currentFlowIndex.value++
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
        currentFlowIndex.value = 0
        stopPolling()
        enrichRecommendations(parsedSummary.value?.recommendedBooks)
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

async function getMyLogCountForReport() {
  try {
    const { data } = await fetchMyBookLogs(isbn, 1, 1)
    if (Number.isFinite(data?.totalCount)) return data.totalCount
    if (Number.isFinite(data?.totalElements)) return data.totalElements
    if (Array.isArray(data?.items)) return data.items.length
    if (Array.isArray(data?.content)) return data.content.length
    if (Array.isArray(data)) return data.length
    return null
  } catch {
    return null
  }
}

async function handleGenerate() {
  const logCount = await getMyLogCountForReport()
  if (logCount != null && logCount < 5) {
    reportRequirementCount.value = logCount
    reportRequirementWarning.value = true
    return
  }

  reportRequirementWarning.value = false
  generating.value = true
  error.value = null
  // 현재 COMPLETED 리포트가 있으면 저장해 둠 (재발행 실패 시 복원용)
  if (report.value?.status === 'COMPLETED') {
    previousReport.value = report.value
  }
  try {
    await generateReport(isbn)
    report.value  = { status: 'PENDING' }
    notFound.value = false
    currentFlowIndex.value = 0
    startPolling()
  } catch (e) {
    const msg = e.response?.data?.message || e.response?.data || '리포트 발행에 실패했습니다.'
    error.value = typeof msg === 'string' ? msg : JSON.stringify(msg)
  } finally {
    generating.value = false
  }
}

function restorePreviousReport() {
  if (previousReport.value) {
    report.value = previousReport.value
    previousReport.value = null
    currentFlowIndex.value = 0
  }
}

// 추천 책 → 검색 API로 표지·ISBN 보강
async function enrichRecommendations(recs) {
  if (!recs?.length) return
  enrichedRecommendations.value = recs.map(r => ({ ...r })) // 기본값 세팅
  await Promise.allSettled(
    recs.map(async (rec, i) => {
      try {
        const res = await searchBooks(rec.title, 1)
        const items = res.data?.items ?? []
        const match = items.find(b =>
          b.title?.includes(rec.title) || rec.title?.includes(b.title)
        ) ?? items[0]
        if (match) {
          enrichedRecommendations.value[i] = {
            ...rec,
            isbn:     match.isbn,
            coverUrl: match.coverUrl,
          }
        }
      } catch { /* 검색 실패해도 텍스트만 표시 */ }
    })
  )
}

function goToBook(targetIsbn) {
  router.push({ name: 'bookDetail', params: { isbn: targetIsbn } })
}

function handleKeydown(e) {
  const segs = parsedSummary.value?.flowSegments
  if (!segs) return
  if (e.key === 'ArrowLeft') {
    e.preventDefault()
    if (currentFlowIndex.value > 0) currentFlowIndex.value--
  } else if (e.key === 'ArrowRight') {
    e.preventDefault()
    if (currentFlowIndex.value < segs.length - 1) currentFlowIndex.value++
  }
}

onMounted(async () => {
  await Promise.all([loadReport(), loadBook(), loadReadingPeriod()])
  if (report.value?.status === 'PENDING') {
    startPolling()
  } else if (report.value?.status === 'COMPLETED') {
    enrichRecommendations(parsedSummary.value?.recommendedBooks)
  }
  window.addEventListener('keydown', handleKeydown)
})

onUnmounted(() => {
  stopPolling()
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
.report-page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px 16px 80px;
}

/* 상태 박스 */
.state-box {
  width: min(560px, 100%);
  margin: 64px auto;
  text-align: center;
  padding: var(--space-xl) var(--space-lg);
  color: var(--color-text-main);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(255, 255, 255, 0.98)),
    var(--color-primary-soft);
  box-shadow: var(--shadow-card);
}

.state-box p {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.6;
}

.state-box .sub {
  margin-top: 8px;
  color: var(--color-text-sub);
  font-size: 14px;
  font-weight: 400;
}

.state-box.pending {
  border-color: color-mix(in srgb, var(--color-primary) 28%, var(--color-border));
  color: var(--color-primary-dark);
}

.state-box.failed,
.state-box.error {
  border-color: rgba(239, 68, 68, 0.26);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(255, 255, 255, 0.99)),
    rgba(239, 68, 68, 0.08);
  color: var(--color-danger);
}

.report-empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: min(640px, 100%);
  padding: 44px var(--space-xl);
  text-align: center;
}

.report-empty-eyebrow {
  display: block;
  margin-bottom: var(--space-md);
  color: var(--color-accent);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.report-empty-title {
  margin: 0;
  color: var(--color-text-main);
  font-size: 24px;
  font-weight: 700;
  line-height: 1.3;
}

.report-empty-preview {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-sm);
  width: 100%;
  margin-top: var(--space-lg);
}

.preview-item {
  min-width: 0;
  padding: 14px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.72);
  text-align: left;
}

.preview-label {
  display: block;
  margin-bottom: 6px;
  color: var(--color-primary-dark);
  font-size: 12px;
  font-weight: 800;
  line-height: 1.3;
}

.preview-text {
  display: block;
  color: var(--color-text-sub);
  font-size: 12px;
  font-weight: 500;
  line-height: 1.55;
  word-break: keep-all;
}

.report-empty-warning {
  max-width: 460px;
  margin: var(--space-lg) 0 0;
  color: var(--color-danger);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.55;
  word-break: keep-all;
}

.report-empty-action {
  margin-top: var(--space-lg);
}

/* 로딩바 */
.loading-bar-track {
  width: min(260px, 100%);
  height: 5px;
  background: var(--color-primary-soft);
  border-radius: var(--radius-pill);
  margin: 24px auto 0;
  overflow: hidden;
}
.loading-bar-fill {
  height: 100%;
  width: 40%;
  background: linear-gradient(90deg, var(--color-primary), var(--color-primary-dark));
  border-radius: var(--radius-pill);
  animation: loading-slide 1.4s ease-in-out infinite;
}
@keyframes loading-slide {
  0%   { transform: translateX(-100%); }
  50%  { transform: translateX(150%); }
  100% { transform: translateX(150%); }
}

/* 버튼 */
.btn-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-top: 16px;
  padding: 10px 24px;
  background: var(--color-primary);
  color: #fff;
  border: 1.5px solid var(--color-primary);
  border-radius: var(--radius-pill);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background var(--transition-base), border-color var(--transition-base), box-shadow var(--transition-base), transform var(--transition-base);
}

.btn-primary:hover:not(:disabled) {
  background: var(--color-primary-dark);
  border-color: var(--color-primary-dark);
  box-shadow: 0 4px 12px rgba(77, 182, 172, 0.28);
  transform: translateY(-1px);
}

.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }

.btn-outline {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 9px 22px;
  background: var(--color-surface);
  color: var(--color-primary-dark);
  border: 1.5px solid color-mix(in srgb, var(--color-primary) 42%, var(--color-border));
  border-radius: var(--radius-pill);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background var(--transition-base), border-color var(--transition-base), color var(--transition-base);
}

.btn-outline:hover:not(:disabled) {
  background: var(--color-primary-soft);
  border-color: var(--color-primary);
  color: var(--color-primary-dark);
}

/* 상단 액션 바 */
.top-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 24px;
}
.btn-regenerate {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  background: var(--color-surface);
  border: 1px solid color-mix(in srgb, var(--color-primary) 38%, var(--color-border));
  border-radius: var(--radius-pill);
  color: var(--color-primary-dark);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, color 0.15s, box-shadow 0.15s;
}
.btn-regenerate:hover {
  background: var(--color-primary-soft);
  border-color: var(--color-primary);
  box-shadow: 0 2px 8px rgba(77, 182, 172, 0.14);
}
.btn-regenerate:disabled { opacity: 0.5; cursor: not-allowed; }
.btn-regenerate-icon {
  font-size: 15px;
  line-height: 1;
  display: inline-block;
  transition: transform 0.4s ease;
}
.btn-regenerate:not(:disabled):hover .btn-regenerate-icon { transform: rotate(180deg); }

/* ① 헤더 카드 */
.header-card {
  display: grid;
  grid-template-columns: 172px minmax(0, 1fr);
  align-items: center;
  gap: 32px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: 28px;
  margin-bottom: 40px;
  box-shadow: var(--shadow-card);
}
.cover {
  width: 172px;
  height: auto;
  max-height: 258px;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  border-radius: 10px;
  box-shadow: 6px 8px 24px rgba(0,0,0,0.22);
  flex-shrink: 0;
}
.cover-placeholder {
  width: 172px;
  max-height: 258px;
  aspect-ratio: 2 / 3;
  background: linear-gradient(145deg, var(--color-primary-soft), var(--color-muted));
  border-radius: 10px;
  flex-shrink: 0;
}
.header-body {
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.report-eyebrow {
  display: inline-flex;
  align-self: flex-start;
  align-items: center;
  min-height: 22px;
  padding: 0 9px;
  border-radius: var(--radius-pill);
  background: var(--color-primary-soft);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--color-primary-dark);
  margin-bottom: 18px;
}

.header-card .book-title {
  margin: 0;
  font-size: 34px;
  line-height: 1.15;
  letter-spacing: 0;
  color: var(--color-text-main);
}

.book-author { font-size: 13px; color: var(--color-text-sub); margin: 0; }
.header-divider {
  height: 1px;
  background: linear-gradient(to right, var(--color-primary-soft), transparent);
  margin: 18px 0;
}
.book-intro {
  font-size: 14px;
  line-height: 1.9;
  color: var(--color-text-main);
  margin: 0 0 16px;
  word-break: keep-all;
}
.reading-stats {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 2px;
}
.stat-meta {
  display: flex;
  align-items: center;
  gap: 6px;
}
.stat-key {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 17px;
  height: 17px;
  flex: 0 0 auto;
  color: var(--color-text-disabled);
}

.stat-key svg {
  width: 15px;
  height: 15px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.stat-val {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-main);
}
.stat-range {
  font-size: 12px;
  color: var(--color-text-sub);
}
.stat-sep {
  font-size: 13px;
  color: var(--color-border-strong);
  user-select: none;
}

/* 공통 섹션 */
.report-section  { margin-bottom: 44px; }

/* ② 생각의 흐름 변화 — 수평 타임라인 */
.flow-timeline {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 스텝 레일 */
.flow-rail {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  position: relative;
  padding-bottom: 4px;
}

/* 배경 트랙 라인 */
.flow-track-bg {
  position: absolute;
  bottom: 20px; /* 도트(40px) 중앙 */
  left: calc(100% / 8);   /* 첫 번째 열 중앙 */
  right: calc(100% / 8);  /* 마지막 열 중앙 */
  height: 2px;
  background: color-mix(in srgb, var(--color-primary-dark) 18%, transparent);
  border-radius: 1px;
  z-index: 0;
  overflow: hidden;
}
.flow-track-fill {
  height: 100%;
  background: linear-gradient(to right, var(--color-primary), var(--color-primary-dark));
  border-radius: 1px;
  transition: width 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 개별 스텝 */
.flow-step {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  position: relative;
  z-index: 1;
}

.flow-step-tag {
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-disabled);
  text-align: center;
  line-height: 1.35;
  min-height: 2.7em;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  word-break: keep-all;
  padding: 0 4px;
  transition: color 0.2s;
}
.flow-step.passed .flow-step-tag { color: var(--color-primary); }
.flow-step.active .flow-step-tag { color: var(--color-primary-dark); font-weight: 700; }

.flow-step-dot {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 2px solid color-mix(in srgb, var(--color-primary) 38%, var(--color-border));
  background: var(--color-surface);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  color: var(--color-text-disabled);
  transition: all 0.25s ease;
  flex-shrink: 0;
}
.flow-step.passed .flow-step-dot {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
}
.flow-step.active .flow-step-dot {
  background: var(--color-surface);
  border-color: var(--color-primary);
  color: var(--color-primary-dark);
  box-shadow: 0 0 0 5px rgba(77, 182, 172, 0.14);
  transform: scale(1.1);
}

/* 전체 카드 목록 */
.flow-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

/* 기본(비활성) 카드 */
.flow-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: padding 0.25s ease, border-color 0.25s ease,
              box-shadow 0.25s ease, background 0.25s ease;
}

/* 활성 카드 */
.flow-card.active {
  background: var(--color-surface);
  border-color: color-mix(in srgb, var(--color-primary) 54%, var(--color-border));
  box-shadow: 0 3px 16px rgba(77, 182, 172, 0.12);
  padding: 20px 22px;
}

.flow-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  transition: margin-bottom 0.25s ease;
}
.flow-card.active .flow-card-top { margin-bottom: 14px; }

/* 태그 배지 */
.flow-card-tag {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-text-disabled);
  background: var(--color-muted);
  border-radius: 20px;
  padding: 2px 9px;
  transition: color 0.2s, background 0.2s;
}
.flow-card.active .flow-card-tag {
  color: var(--color-primary-dark);
  background: color-mix(in srgb, var(--color-primary-dark) 12%, #fff);
}

/* 메타 */
.flow-card-meta {
  font-size: 11px;
  color: var(--color-text-disabled);
  transition: color 0.2s;
}
.flow-card.active .flow-card-meta { color: var(--color-text-sub); }

/* 인용구 */
.flow-quote {
  margin: 0 0 8px;
  padding: 8px 12px;
  background: var(--color-muted);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  font-size: 13px;
  color: var(--color-text-disabled);
  font-style: italic;
  line-height: 1.7;
  transition: font-size 0.25s ease, color 0.25s ease,
              background 0.25s ease, border-color 0.25s ease,
              padding 0.25s ease, margin-bottom 0.25s ease;
}
.flow-card.active .flow-quote {
  background: color-mix(in srgb, var(--color-primary-soft) 58%, #fff);
  border-color: color-mix(in srgb, var(--color-primary) 30%, var(--color-border));
  color: var(--color-text-main);
  font-size: 14px;
  padding: 12px 14px;
  margin-bottom: 12px;
  line-height: 1.8;
}

/* 감상 */
.flow-insight {
  font-size: 12px;
  color: var(--color-text-disabled);
  line-height: 1.7;
  margin: 0;
  transition: font-size 0.25s ease, color 0.25s ease;
}
.flow-card.active .flow-insight {
  font-size: 13px;
  color: var(--color-text-sub);
  line-height: 1.8;
}

/* 단어 빈도 섹션 */
.word-freq-section {
  margin-bottom: 40px;
}

.word-freq-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.word-freq-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: 20px 22px;
  box-shadow: var(--shadow-soft);
}

.word-freq-header {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
}

.word-freq-icon {
  font-size: 16px;
  line-height: 1;
}

.word-freq-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}

.word-tags {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.word-tag {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

/* 인용구 태그 색상 */
.word-tag-quote.rank-1 { background: var(--color-primary-soft); color: var(--color-primary-dark); }
.word-tag-quote.rank-2 { background: color-mix(in srgb, var(--color-primary-soft) 70%, #fff); color: var(--color-primary-dark); }
.word-tag-quote.rank-3 { background: color-mix(in srgb, var(--color-primary-soft) 45%, #fff); color: var(--color-primary); }

/* 생각 태그 색상 */
.word-tag-insight.rank-1 { background: var(--color-primary-soft); color: var(--color-primary-dark); }
.word-tag-insight.rank-2 { background: color-mix(in srgb, var(--color-primary-soft) 70%, #fff); color: var(--color-primary-dark); }
.word-tag-insight.rank-3 { background: color-mix(in srgb, var(--color-primary-soft) 45%, #fff); color: var(--color-primary); }

.word-rank {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
  background: rgba(0,0,0,0.06);
  color: inherit;
  flex-shrink: 0;
}

.word-text {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.word-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
  flex-shrink: 0;
}

.word-count {
  font-size: 11px;
  font-weight: 600;
  opacity: 0.75;
  background: rgba(0,0,0,0.06);
  border-radius: 8px;
  padding: 1px 7px;
}

.word-pages {
  font-size: 11px;
  font-weight: 400;
  opacity: 0.6;
  letter-spacing: 0;
}

@media (max-width: 600px) {
  .report-empty-box {
    padding: var(--space-xl) var(--space-lg);
  }

  .report-empty-title {
    font-size: 21px;
  }

  .report-empty-preview {
    grid-template-columns: 1fr;
  }

  .word-freq-grid { grid-template-columns: 1fr; }
}

/* 반응형 */
/* ④ 책 추천 섹션 */
.recommend-section {
  margin-bottom: 44px;
}

.recommend-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 18px;
}

.recommend-icon {
  font-size: 17px;
  line-height: 1;
}

.recommend-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}

.recommend-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.recommend-card {
  display: flex;
  gap: 18px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: 20px;
  box-shadow: var(--shadow-soft);
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.15s;
}

.recommend-card.clickable {
  cursor: pointer;
}

.recommend-card.clickable:hover {
  border-color: color-mix(in srgb, var(--color-primary) 44%, var(--color-border));
  box-shadow: 0 6px 24px rgba(77, 182, 172, 0.13);
  transform: translateY(-2px);
}

/* 표지 */
.rec-cover-wrap {
  flex-shrink: 0;
}

.rec-cover {
  width: 80px;
  height: 116px;
  object-fit: cover;
  border-radius: 8px;
  box-shadow: 4px 6px 16px rgba(0,0,0,0.18);
  display: block;
}

.rec-cover-placeholder {
  width: 80px;
  height: 116px;
  background: linear-gradient(145deg, var(--color-primary-soft), var(--color-muted));
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rec-cover-num {
  font-size: 22px;
  font-weight: 800;
  color: var(--color-primary);
  letter-spacing: -0.03em;
}

/* 본문 */
.recommend-card-body {
  display: flex;
  flex-direction: column;
  gap: 0;
  min-width: 0;
}

.rec-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-main);
  margin: 0 0 4px;
  line-height: 1.4;
  word-break: keep-all;
}

.rec-author {
  font-size: 12px;
  color: var(--color-text-disabled);
  margin: 0 0 10px;
}

.rec-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-bottom: 10px;
}

.rec-tag {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-primary-dark);
  background: var(--color-primary-soft);
  border-radius: 20px;
  padding: 2px 9px;
  letter-spacing: -0.01em;
}

.rec-reason {
  font-size: 13px;
  color: var(--color-text-sub);
  line-height: 1.8;
  margin: 0;
  word-break: keep-all;
}

@media (max-width: 600px) {
  .recommend-grid { grid-template-columns: 1fr; }
}

@media (max-width: 600px) {
  .header-card {
    grid-template-columns: 1fr;
    justify-items: center;
    gap: var(--space-lg);
  }

  .header-body {
    width: 100%;
    align-items: flex-start;
  }

  .cover, .cover-placeholder {
    width: 130px;
    max-height: none;
  }
}
</style>
