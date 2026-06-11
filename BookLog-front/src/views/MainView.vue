<template>
  <div class="page">

    <!-- ① 히어로 -->
    <section class="hero">
      <h1 class="hero-heading">같은 구절을 읽은 사람들은<br>어떤 생각을 했을까?</h1>
      <p class="hero-sub">인상 깊은 구절을 기록하고, 다른 사람들의 생각을 발견해보세요.</p>
      <div class="hero-actions">
        <button class="btn primary" @click="handleStart">기록 시작하기</button>
        <button class="btn outline" @click="scrollToHowItWorks">서비스 소개</button>
      </div>
    </section>

    <!-- ② 주간 인기 도서 -->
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

    <!-- ③ 오늘의 문장들 -->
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

    <!-- ④ How It Works -->
    <section id="how-it-works" class="how-it-works">
      <h2 class="section-title">How It Works</h2>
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
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import api from '../api/index';
import { useAuthStore } from '../stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const popularBooks = ref([]);
const quotes = ref([]);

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
  router.push(authStore.isLoggedIn ? '/book' : '/login');
};

const scrollToHowItWorks = () => {
  document.getElementById('how-it-works')?.scrollIntoView({ behavior: 'smooth' });
};

onMounted(async () => {
  const [popRes, quoteRes] = await Promise.allSettled([
    api.get('/books/popular'),
    api.get('/home/quotes'),
  ]);
  if (popRes.status === 'fulfilled') popularBooks.value = popRes.value.data ?? [];
  if (quoteRes.status === 'fulfilled') quotes.value = quoteRes.value.data ?? [];
});
</script>

<style scoped>
/* ── 히어로 ──────────────────────────────────────────────────────── */
.hero {
  text-align: center;
  padding: var(--space-2xl) 0 var(--space-xl);
}

.hero-heading {
  font-size: 36px;
  font-weight: 700;
  line-height: 1.3;
  color: var(--color-text-main);
  max-width: 560px;
  margin: 0 auto var(--space-md);
}

.hero-sub {
  font-size: 16px;
  color: var(--color-text-sub);
  margin: 0 0 var(--space-lg);
}

.hero-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: center;
  flex-wrap: wrap;
}

/* ── 공통 섹션 헤더 ─────────────────────────────────────────────── */
.section-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: var(--space-md);
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 4px;
  line-height: 1.4;
}

.section-sub {
  margin: 0;
  font-size: 14px;
}

/* ── 주간 인기 도서 ─────────────────────────────────────────────── */
.popular-section {
  margin-bottom: var(--space-xl);
}

.popular-books {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-md);
}

.popular-book-card {
  position: relative;
  border-radius: var(--radius-md);
  overflow: hidden;
  aspect-ratio: 2 / 3;
  background: var(--color-muted);
  cursor: pointer;
  transition: transform 0.15s;
}

.popular-book-card:hover {
  transform: translateY(-3px);
}

.popular-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.popular-cover-empty {
  width: 100%;
  height: 100%;
}

.cover-badge {
  position: absolute;
  top: var(--space-sm);
  right: var(--space-sm);
}

/* ── 오늘의 문장들 ──────────────────────────────────────────────── */
.quotes-section {
  margin-bottom: var(--space-xl);
}

.quotes-section .section-title {
  margin-bottom: var(--space-md);
}

.quotes-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--space-md);
}

.quote-card {
  padding: var(--space-lg);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

.quote-card blockquote {
  font-size: 15px;
  line-height: 1.7;
  margin: 0;
  color: var(--color-text-main);
}

.quote-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: auto;
  padding-top: var(--space-xs);
}

.quote-nick {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-sub);
}

.like-count {
  font-size: 13px;
}

/* ── How It Works ───────────────────────────────────────────────── */
.how-it-works {
  text-align: center;
  padding: var(--space-xl) 0 var(--space-lg);
  border-top: 1px solid var(--color-border);
}

.how-it-works .section-title {
  margin-bottom: var(--space-xs);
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
}

.step-number {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-weight: 700;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  z-index: 1;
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
@media (max-width: 720px) {
  .hero-heading {
    font-size: 28px;
  }

  .popular-books {
    grid-template-columns: repeat(2, 1fr);
  }

  .quotes-grid,
  .steps {
    grid-template-columns: 1fr;
  }

  .steps::before {
    display: none;
  }

  .section-head {
    align-items: flex-start;
    flex-direction: column;
    gap: var(--space-sm);
  }
}
</style>
