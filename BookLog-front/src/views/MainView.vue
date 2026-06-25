<template>
  <div class="main-bg">
  <div class="page">

    <!-- ① 히어로 — 2컬럼 (텍스트 | 이주의 문장 슬라이드) -->
    <section class="hero">
      <div class="hero-left">
        <span class="hero-tag"><span class="hero-tag-dot"></span>DIGITAL SLOW-LIVING</span>
        <h1 class="hero-heading">멈춰선 문장에<br><em>생각을 포개다</em></h1>
        <p class="hero-sub">인상 깊은 구절을 기록하고, 같은 자리에 머문 사람들의 생각과 교환하세요.</p>
        <div class="hero-actions">
          <button class="btn primary" @click="handleStart">
            {{ authStore.isLoggedIn ? '기록 시작하기' : '회원가입하기' }}
          </button>
          <button v-if="!authStore.isLoggedIn" class="btn outline" @click="scrollToHowItWorks">서비스 소개</button>
        </div>
      </div>
      <div class="hero-right">
        <WeeklyQuotesSection
          :quotes="weeklyQuotes"
          :loading="weeklyQuotesLoading"
          :error="weeklyQuotesError"
          @retry="loadWeeklyQuotes"
          @select="openQuote"
        />
      </div>
    </section>

    <!-- ② 주간 인기 도서 -->
    <!-- [2단계 적용 위치: 기존 인기 도서와 이주의 문장 영역 전체]
    실제 적용 시 아래 두 컴포넌트 호출 코드로 기존 popular-section과 quotes-section을 교체한다. -->
    <PopularBooksSection
      :books="popularBooks"
      :loading="popularBooksLoading"
      :error="popularBooksError"
      @retry="loadPopularBooks"
      @select="openBook"
    />
    
    <!-- 
    <section v-if="popularBooks.length" class="popular-section">
      <div class="section-head">
        <div>
          <h2 class="section-title">주간 인기 도서</h2>
          <p class="section-sub muted">일주일간 가장 많은 로그가 달린 책들을 만나보세요.</p>
        </div>
        <router-link to="/book" class="btn outline">전체 보기</router-link>
      </div>
      <div class="popular-books">
        <article
          v-for="book in popularBooks"
          :key="book.isbn"
          class="popular-book-card"
          @click="router.push(`/book/${book.isbn}`)"
        >
          <img
            v-if="book.coverUrl"
            :src="book.coverUrl"
            :alt="book.title"
            class="popular-cover"
          />
          <div v-else class="popular-cover popular-cover-empty" />
          <span class="badge badge-primary cover-badge">{{ book.logCount }}</span>
        </article>
      </div>
    </section>
    -->

    <!-- ③ 이주의 문장은 히어로 우측으로 이동됨 -->
    
    <!-- 
    <section v-if="quotes.length" class="quotes-section">
      <h2 class="section-title">오늘의 문장들</h2>
      <div class="quotes-grid">
        <article v-for="quote in quotes" :key="quote.logId" class="quote-card">
          <blockquote>"{{ quote.quotedText }}"</blockquote>
          <small class="muted">{{ quote.bookTitle }} · {{ quote.bookAuthor }}</small>
          <div class="quote-meta">
            <span class="quote-nick">@{{ quote.nickname }}</span>
            <span class="muted like-count">♥ {{ quote.likeCount ?? 0 }}</span>
          </div>
        </article>
      </div>
    </section>  
    -->

    <!-- ④ How It Works -->
    <section v-if="!authStore.isLoggedIn" id="how-it-works" class="how-it-works">
      <span class="section-eyebrow-center">Process</span>
      <h2 class="section-title-serif">How It Works</h2>
      <p class="section-sub muted">생각이 이어지는 과정</p>
      <div class="steps">
        <div v-for="step in steps" :key="step.num" class="step">
          <div class="step-number">{{ step.num }}</div>
          <strong class="step-title">{{ step.title }}</strong>
          <p class="step-desc muted">{{ step.desc }}</p>
        </div>
      </div>
    </section>

  </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';

// 실제 적용 시 위의 `import api from '../api/index';`를 제거하고 아래 전용 API 함수 import로 교체
import {
  fetchPopularBooks,
  fetchWeeklyQuotes,
} from '../api/home';

// 인기 콘텐츠 렌더링 책임을 분리하기 위해 아래 컴포넌트 import를 추가
import PopularBooksSection from '../components/home/PopularBooksSection.vue';
import WeeklyQuotesSection from '../components/home/WeeklyQuotesSection.vue';

import { useAuthStore } from '../stores/auth';

const router = useRouter();
const authStore = useAuthStore();

// [2단계 적용 위치: 기존 popularBooks와 quotes 상태 선언]
// 실제 적용 시 위의 두 상태와 기존 onMounted()를 아래의 독립 상태 및 조회 로직으로 교체한다.
const popularBooks = ref([]);
const popularBooksLoading = ref(false);
const popularBooksError = ref('');

const weeklyQuotes = ref([]);
const weeklyQuotesLoading = ref(false);
const weeklyQuotesError = ref('');

const loadPopularBooks = async () => {
  popularBooksLoading.value = true;
  popularBooksError.value = '';

  try {
    const { data } = await fetchPopularBooks();
    popularBooks.value = Array.isArray(data) ? data : [];
  } catch {
    popularBooks.value = [];
    popularBooksError.value = '주간 인기 도서를 불러오지 못했습니다.';
  } finally {
    popularBooksLoading.value = false;
  }
};

const loadWeeklyQuotes = async () => {
  weeklyQuotesLoading.value = true;
  weeklyQuotesError.value = '';

  try {
    const { data } = await fetchWeeklyQuotes();
    weeklyQuotes.value = Array.isArray(data) ? data : [];
  } catch {
    weeklyQuotes.value = [];
    weeklyQuotesError.value = '이주의 문장을 불러오지 못했습니다.';
  } finally {
    weeklyQuotesLoading.value = false;
  }
};

const openBook = (isbn) => {
  if (isbn == null) return;
  router.push(authStore.isLoggedIn ? `/book/${isbn}` : '/login');
};

const openQuote = (isbn) => {
  if (isbn == null) return;
  router.push(authStore.isLoggedIn ? `/book/${isbn}` : '/login');
};

onMounted(() => {
  loadPopularBooks();
  loadWeeklyQuotes();
});


const steps = [
  {
    num: '01',
    title: '구절 기록',
    desc: '책을 읽다 멈춘 한 문장과 페이지 번호를 조용히 남깁니다.',
  },
  {
    num: '02',
    title: '생각 작성',
    desc: '그 문장이 내게 다가온 이유. 짧은 단상들을 덧붙입니다.',
  },
  {
    num: '03',
    title: '교환 독서',
    desc: '같은 문장에 머물었던 다른 사람들의 시선을 마주하며 사유를 확장합니다.',
  },
];

const handleStart = () => {
  router.push(authStore.isLoggedIn ? '/library' : '/register');
};

const scrollToHowItWorks = () => {
  document.getElementById('how-it-works')?.scrollIntoView({ behavior: 'smooth' });
};

</script>

<style scoped>
/*
 * [2단계 적용 위치: 기존 인기 콘텐츠 전용 스타일]
 * 실제 적용 시 .popular-*, .quotes-*, .quote-*, .cover-badge 스타일을 각 하위 컴포넌트로 이동한다.
 * .hero, .how-it-works, .steps와 공통 페이지 배치 스타일은 이 파일에 유지한다.
 * 현재 단계에서는 기존 실행 스타일을 유지하기 위해 이동이나 삭제를 수행하지 않는다.
 * 정적 로직 검사 결과: 신규 컴포넌트의 scoped 스타일에 동일 계열 선택자가 정의되어 스타일 책임이 분리된다.
 */
/* ── 페이지 배경 (헤더와 동일한 흰색) ──────────────────────────── */
.main-bg {
  background: var(--color-surface);
  min-height: calc(100vh - 60px);
}

/* ── 히어로 — 2컬럼 ─────────────────────────────────────────────── */
.hero {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-xl);
  align-items: center;
  padding: var(--space-2xl) 0 var(--space-xl);
}

.hero-left {
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}

.hero-tag {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--color-primary);
  text-transform: uppercase;
}

.hero-tag-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-accent, #B5763A);
  flex-shrink: 0;
}

.hero-heading {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 46px;
  font-weight: 700;
  line-height: 1.18;
  color: var(--color-text-main);
  margin: 0;
  word-break: keep-all;
  letter-spacing: -0.01em;
}

.hero-heading em {
  font-style: italic;
  color: var(--color-primary);
}

.hero-sub {
  font-size: 15px;
  color: var(--color-text-sub);
  line-height: 1.7;
  margin: 0;
  max-width: 360px;
}

.hero-actions {
  display: flex;
  gap: var(--space-sm);
  flex-wrap: wrap;
}

.hero-right {
  width: 100%;
}

/* ── How It Works ───────────────────────────────────────────────── */
.how-it-works {
  text-align: center;
  padding: var(--space-2xl) 0 var(--space-xl);
  border-top: 1px solid var(--color-border);
}

.section-eyebrow-center {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-text-disabled);
  margin-bottom: 6px;
}

.section-title-serif {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--color-text-main);
  margin: 0 0 6px;
  letter-spacing: -0.01em;
}

.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-lg);
  margin-top: var(--space-xl);
  position: relative;
}

.steps::before {
  content: '';
  position: absolute;
  top: 24px;
  left: calc(16.6% + 20px);
  right: calc(16.6% + 20px);
  height: 1px;
  background: var(--color-border);
}

.step {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-sm);
  padding: var(--space-md);
  border-radius: var(--radius-lg);
  transition: background 0.18s ease;
}

.step:hover {
  background: var(--color-muted);
}

.step-number {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-weight: 700;
  font-size: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  z-index: 1;
  border: 2px solid var(--color-surface);
  box-shadow: 0 0 0 1px var(--color-primary-soft);
}

.step-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-main);
}

.step-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
}

/* ── 반응형 ─────────────────────────────────────────────────────── */
@media (max-width: 900px) {
  .hero {
    grid-template-columns: 1fr;
  }

  .hero-heading {
    font-size: 36px;
  }

  .hero-right {
    max-width: 520px;
  }
}

@media (max-width: 720px) {
  .hero-heading {
    font-size: 30px;
  }

  .steps::before {
    display: none;
  }
}
</style>