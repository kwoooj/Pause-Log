<template>
  <div class="auth-page">
    <h1 class="auth-title">로그인</h1>

    <!-- 회원가입 직후 안내 -->
    <p v-if="justRegistered" class="notice">
      회원가입 성공! 로그인해주세요.
    </p>

    <form @submit.prevent="submit">
      <!-- 아이디 -->
      <div class="form-field">
        <label for="userId">아이디</label>
        <input
          id="userId"
          v-model="form.userId"
          class="input"
          placeholder="아이디"
        />
      </div>

      <!-- 비밀번호 -->
      <div class="form-field">
        <label for="password">비밀번호</label>
        <input
          id="password"
          v-model="form.password"
          class="input"
          type="password"
          placeholder="비밀번호"
        />
      </div>

      <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>

      <button class="btn primary full-width" type="submit" :disabled="loading">
        {{ loading ? '처리 중...' : '로그인' }}
      </button>
    </form>

    <p class="sub-link">
      아직 계정이 없으신가요?
      <router-link to="/register">회원가입</router-link>
    </p>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const errorMsg = ref('');

const form = reactive({ userId: '', password: '' });

const justRegistered = computed(() => route.query.registered === 'true');

const submit = async () => {
  errorMsg.value = '';
  loading.value = true;
  try {
    await authStore.login({ userId: form.userId, password: form.password });
    router.push('/');
  } catch (err) {
    errorMsg.value = err.response?.data?.message || '아이디 또는 비밀번호가 올바르지 않습니다.';
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.auth-page {
  width: min(400px, calc(100% - 32px));
  margin: var(--space-2xl) auto;
  padding: var(--space-xl);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.auth-title {
  font-size: 24px;
  font-weight: 700;
  text-align: center;
  margin: 0 0 var(--space-xl);
}

.notice {
  margin: 0 0 var(--space-md);
  padding: 10px 14px;
  border-radius: var(--radius-md);
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-size: 14px;
  font-weight: 600;
  text-align: center;
}

.form-field {
  margin-bottom: var(--space-md);
}

.form-field label {
  font-size: 13px;
  font-weight: 600;
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-main);
}

.error-msg {
  font-size: 12px;
  color: var(--color-danger);
  margin: 0 0 var(--space-sm);
}

.full-width {
  width: 100%;
  justify-content: center;
  margin-top: var(--space-xs);
}

.sub-link {
  margin-top: var(--space-md);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-sub);
}

.sub-link a {
  color: var(--color-primary);
  font-weight: 600;
}
</style>
