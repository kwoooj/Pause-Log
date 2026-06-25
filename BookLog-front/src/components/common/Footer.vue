<template>
  <footer class="footer">
    <div class="footer-inner">

      <!-- 상단: 브랜드 + 링크 그리드 -->
      <div class="footer-top">
        <div class="footer-brand">
          <span class="footer-logo">
            <span class="logo-serif">Pause</span><span class="logo-sans">Log</span>
          </span>
          <p class="footer-tagline">멈춰선 문장에 생각을 포개다</p>
        </div>

        <nav class="footer-nav-grid">
          <div class="footer-nav-col">
            <span class="footer-nav-heading">Service</span>
            <a href="#">About</a>
            <a href="#">How It Works</a>
          </div>
          <div class="footer-nav-col">
            <span class="footer-nav-heading">Legal</span>
            <a href="#">Terms</a>
            <a href="#">Privacy</a>
          </div>
          <div class="footer-nav-col">
            <span class="footer-nav-heading">Support</span>
            <a href="#">Contact</a>
            <a href="#">FAQ</a>
          </div>
        </nav>
      </div>

      <!-- 구분선 -->
      <div class="footer-rule"></div>

      <!-- 하단: 카피라이트 -->
      <div class="footer-bottom">
        <p class="footer-copy">© 2025 PauseLog · Digital Slow-Living</p>
        <p class="footer-made">Made with love for readers</p>
      </div>

    </div>
  </footer>
</template>

<style scoped>
.footer {
  border-top: 1px solid var(--color-border);
  background: var(--color-surface);
  padding: var(--space-2xl) 0 var(--space-lg);
}

.footer-inner {
  width: min(1120px, calc(100% - 32px));
  margin: 0 auto;
}

/* ── 상단: 브랜드 + 네비 ── */
.footer-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-2xl);
  margin-bottom: var(--space-xl);
}

/* ── 브랜드 ── */
.footer-brand {
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
}

.footer-logo {
  display: inline-flex;
  align-items: baseline;
  gap: 1px;
}

.logo-serif {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 22px;
  font-weight: 700;
  font-style: italic;
  color: var(--color-primary);
  letter-spacing: -0.01em;
}

.logo-sans {
  font-family: var(--font-sans, "Inter", sans-serif);
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: 0.02em;
}

.footer-tagline {
  margin: 0;
  font-family: var(--font-serif, Georgia, serif);
  font-size: 13px;
  font-style: italic;
  color: var(--color-text-disabled);
  line-height: 1.5;
}

/* ── 링크 그리드 ── */
.footer-nav-grid {
  display: flex;
  gap: var(--space-2xl);
  flex-shrink: 0;
}

.footer-nav-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.footer-nav-heading {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--color-text-disabled);
  margin-bottom: 2px;
}

.footer-nav-col a {
  font-size: 14px;
  color: var(--color-text-sub);
  transition: color 0.18s ease;
}

.footer-nav-col a:hover {
  color: var(--color-primary);
}

/* ── 구분선 ── */
.footer-rule {
  height: 1px;
  background: var(--color-border);
  margin-bottom: var(--space-lg);
}

/* ── 하단 ── */
.footer-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.footer-copy,
.footer-made {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-disabled);
}

/* ── 반응형 ── */
@media (max-width: 720px) {
  .footer-top {
    flex-direction: column;
    gap: var(--space-xl);
  }

  .footer-nav-grid {
    gap: var(--space-xl);
  }

  .footer-bottom {
    flex-direction: column;
    gap: var(--space-xs);
    text-align: center;
  }
}
</style>
