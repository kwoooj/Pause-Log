<template>
  <header class="header">
    <div class="header-inner">
      <router-link to="/" class="header-logo">PauseLog</router-link>

      <div class="search-wrap">
        <input
          v-model="query"
          class="search-input"
          type="text"
          placeholder="Search books, authors, or put..."
          @input="handleInput"
          @keyup.enter="navigate"
        />
      </div>

      <nav class="header-nav">
        <template v-if="authStore.isLoggedIn">
          <router-link to="/library" class="nav-link">Library</router-link>
          <router-link to="/my" class="nav-link">My Page</router-link>
          <button class="btn primary" @click="handleLogout">로그아웃</button>
        </template>
        <template v-else>
          <router-link to="/login" class="btn primary">로그인</router-link>
        </template>
      </nav>
    </div>
  </header>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';

const router = useRouter();
const authStore = useAuthStore();

const query = ref('');
let debounceTimer = null;

const handleInput = () => {
  clearTimeout(debounceTimer);
  debounceTimer = setTimeout(() => {
    // 300ms 디바운스 — 향후 자동완성에 활용
  }, 300);
};

const navigate = () => {
  const q = query.value.trim();
  if (!q) return;
  router.push({ path: '/book', query: { q } });
};

const handleLogout = async () => {
  await authStore.logout();
  router.push('/');
};
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
  height: 60px;
  display: flex;
  align-items: center;
}

.header-inner {
  width: min(1120px, calc(100% - 32px));
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: var(--space-lg);
}

.header-logo {
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-main);
  white-space: nowrap;
  flex-shrink: 0;
}

.search-wrap {
  flex: 1;
}

.search-input {
  width: 100%;
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-pill);
  padding: 9px 18px;
  font-size: 14px;
  outline: none;
  background: var(--color-background);
  color: var(--color-text-main);
  transition: border-color 0.15s;
}

.search-input:focus {
  border-color: var(--color-primary);
  background: var(--color-surface);
}

.header-nav {
  display: flex;
  align-items: center;
  gap: var(--space-md);
  flex-shrink: 0;
}

.nav-link {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-sub);
  transition: color 0.15s;
}

.nav-link:hover,
.nav-link.router-link-active {
  color: var(--color-text-main);
}

@media (max-width: 480px) {
  .search-wrap {
    display: none;
  }
}
</style>
