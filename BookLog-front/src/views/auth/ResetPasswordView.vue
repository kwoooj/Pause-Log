<template>
  <div class="auth-page">
    <div class="auth-brand">
      <span class="auth-logo-serif">Pause</span><span class="auth-logo-sans">Log</span>
    </div>
    <h1 class="auth-title">비밀번호 재설정</h1>

    <!-- 토큰 없이 진입한 경우 -->
    <div v-if="!token" class="invalid-box">
      <p class="invalid-msg">유효하지 않은 접근입니다.</p>
      <router-link to="/find-password" class="btn primary">비밀번호 찾기로 이동</router-link>
    </div>

    <!-- 재설정 완료 -->
    <div v-else-if="done" class="done-box">
      <p class="done-msg">비밀번호가 변경되었습니다.</p>
      <p class="done-sub">새 비밀번호로 로그인해주세요.</p>
      <router-link to="/login" class="btn primary full-width">로그인하기</router-link>
    </div>

    <!-- 재설정 폼 -->
    <form v-else @submit.prevent="submit">
      <div class="form-field">
        <label for="newPassword">새 비밀번호</label>
        <input
          id="newPassword"
          v-model="form.newPassword"
          class="input"
          :class="{ 'is-error': errors.newPassword }"
          type="password"
          placeholder="8자 이상 영문+숫자 조합"
          @blur="validatePassword"
        />
        <p v-if="errors.newPassword" class="error-msg">{{ errors.newPassword }}</p>
      </div>

      <div class="form-field">
        <label for="confirmPassword">새 비밀번호 확인</label>
        <input
          id="confirmPassword"
          v-model="form.confirmPassword"
          class="input"
          :class="{ 'is-error': errors.confirmPassword }"
          type="password"
          placeholder="비밀번호를 다시 입력하세요"
          @blur="validateConfirm"
        />
        <p v-if="errors.confirmPassword" class="error-msg">{{ errors.confirmPassword }}</p>
      </div>

      <p v-if="serverError" class="error-msg server-error">{{ serverError }}</p>

      <button class="btn primary full-width" type="submit" :disabled="loading">
        {{ loading ? '변경 중...' : '비밀번호 변경' }}
      </button>
    </form>

    <p v-if="token && !done" class="sub-link">
      <router-link to="/login">로그인으로 돌아가기</router-link>
    </p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRoute } from 'vue-router';
import api from '../../api/index';

const route = useRoute();
const token = route.query.token || '';

const loading     = ref(false);
const done        = ref(false);
const serverError = ref('');

const form = reactive({ newPassword: '', confirmPassword: '' });
const errors = reactive({ newPassword: '', confirmPassword: '' });

const validatePassword = () => {
  errors.newPassword = /^(?=.*[a-zA-Z])(?=.*\d).{8,}$/.test(form.newPassword)
    ? '' : '8자 이상 영문+숫자 조합이어야 합니다.';
  if (form.confirmPassword) validateConfirm();
};

const validateConfirm = () => {
  errors.confirmPassword = form.newPassword === form.confirmPassword
    ? '' : '비밀번호가 일치하지 않습니다.';
};

const submit = async () => {
  validatePassword();
  validateConfirm();
  if (errors.newPassword || errors.confirmPassword) return;

  loading.value = true;
  serverError.value = '';
  try {
    await api.post('/auth/reset-password', { token, newPassword: form.newPassword });
    done.value = true;
  } catch (err) {
    serverError.value = err.response?.status === 400
      ? '유효하지 않거나 만료된 링크입니다. 비밀번호 찾기를 다시 시도해주세요.'
      : '오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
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
  border-radius: var(--radius-xl, 24px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.10);
}

.auth-brand {
  display: flex;
  justify-content: center;
  align-items: baseline;
  gap: 1px;
  margin-bottom: var(--space-lg);
}

.auth-logo-serif {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 22px;
  font-weight: 700;
  font-style: italic;
  color: var(--color-primary);
  letter-spacing: -0.01em;
}

.auth-logo-sans {
  font-family: var(--font-sans, "Inter", sans-serif);
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-main);
  letter-spacing: 0.02em;
}

.auth-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 22px;
  font-weight: 700;
  text-align: center;
  margin: 0 0 var(--space-xl);
  color: var(--color-text-main);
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
  margin: 4px 0 0;
}

.server-error {
  text-align: center;
  margin-bottom: var(--space-sm);
}

.full-width {
  width: 100%;
  justify-content: center;
  margin-top: var(--space-xs);
}

.invalid-box,
.done-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-md);
  padding: var(--space-lg) 0;
  text-align: center;
}

.invalid-msg {
  font-size: 15px;
  color: var(--color-danger);
  margin: 0;
}

.done-msg {
  font-size: 16px;
  font-weight: 700;
  margin: 0;
}

.done-sub {
  font-size: 13px;
  color: var(--color-text-sub);
  margin: 0;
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
