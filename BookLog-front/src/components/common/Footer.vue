<template>
  <footer class="footer">
    <div class="footer-inner">
      <nav class="footer-links">
        <a href="#">PauseLog</a>
        <span class="divider">·</span>
        <a href="#">About</a>
        <span class="divider">·</span>
        <a href="#">Terms</a>
        <span class="divider">·</span>
        <a href="#">Privacy</a>
        <span class="divider">·</span>
        <a href="#">Contact</a>
      </nav>
      <p class="footer-copy">© 2024 PauseLog. Digital Slow-Living.</p>
    </div>
  </footer>
</template>

<style scoped>
.footer {
  border-top: 1px solid var(--color-border);
  padding: var(--space-lg) 0;
  text-align: center;
  font-size: 13px;
  color: var(--color-text-sub);
}

.footer-inner {
  width: min(1120px, calc(100% - 32px));
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-sm);
}

.footer-links {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: center;
}

.footer-links a {
  color: var(--color-text-sub);
  transition: color 0.15s;
}

.footer-links a:hover {
  color: var(--color-text-main);
}

.divider {
  color: var(--color-text-disabled);
  user-select: none;
}

.footer-copy {
  margin: 0;
  color: var(--color-text-disabled);
}
</style>
