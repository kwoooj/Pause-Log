<template>
  <div class="auth-page">
    <div class="auth-brand">
      <span class="auth-logo-serif">Pause</span><span class="auth-logo-sans">Log</span>
    </div>
    <h1 class="auth-title">비밀번호 찾기</h1>

    <p class="desc">가입 시 등록한 아이디와 이메일을 입력하면 재설정 링크를 보내드립니다.</p>

    <form v-if="!sent" @submit.prevent="submit">
      <div class="form-field">
        <label for="userId">아이디</label>
        <input
          id="userId"
          v-model="form.userId"
          class="input"
          :class="{ 'is-error': errors.userId }"
          placeholder="아이디 입력"
          maxlength="20"
          @input="form.userId = form.userId.replace(/[^a-zA-Z0-9]/g, '')"
          @blur="validateUserId"
        />
        <p v-if="errors.userId" class="error-msg">{{ errors.userId }}</p>
      </div>

      <div class="form-field">
        <label>이메일</label>
        <EmailInput
          v-model="form.email"
          :has-error="!!errors.email"
          @blur="validateEmail"
          @update:model-value="errors.email = ''"
        />
        <p v-if="errors.email" class="error-msg">{{ errors.email }}</p>
      </div>

      <p v-if="serverError" class="error-msg server-error">{{ serverError }}</p>

      <button class="btn primary full-width" type="submit" :disabled="loading">
        {{ loading ? '전송 중...' : '재설정 링크 받기' }}
      </button>
    </form>

    <!-- 전송 완료 안내 -->
    <div v-else class="sent-box">
      <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 24 24"
           fill="none" stroke="currentColor" stroke-width="1.5"
           stroke-linecap="round" stroke-linejoin="round" class="sent-icon">
        <path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07A19.5 19.5 0 0 1 4.15 12a19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 3.06 2h3a2 2 0 0 1 2 1.72c.127.96.361 1.903.7 2.81a2 2 0 0 1-.45 2.11L7.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.907.339 1.85.573 2.81.7A2 2 0 0 1 21 16.92z"/>
      </svg>
      <p class="sent-msg">이메일을 확인해주세요.</p>
      <p class="sent-sub">재설정 링크는 <strong>30분</strong> 동안 유효합니다.</p>
    </div>

    <p class="sub-link">
      <router-link to="/login">로그인으로 돌아가기</router-link>
    </p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import api from '../../api/index';
import EmailInput from '../../components/common/EmailInput.vue';

const loading     = ref(false);
const sent        = ref(false);
const serverError = ref('');

const form = reactive({ userId: '', email: '' });
const errors = reactive({ userId: '', email: '' });

const EMAIL_RE = /^[^@\s]+@[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)*\.[a-zA-Z]{2,}$/;

const validateUserId = () => {
  errors.userId = form.userId.length >= 4 ? '' : '아이디를 입력해주세요.';
};

const validateEmail = () => {
  if (!form.email)               { errors.email = '이메일을 입력해주세요.'; return; }
  if (!EMAIL_RE.test(form.email)) { errors.email = '유효한 이메일을 입력해주세요.'; return; }
  errors.email = '';
};

const submit = async () => {
  validateUserId();
  validateEmail();
  if (errors.userId || errors.email) return;

  loading.value = true;
  serverError.value = '';
  try {
    await api.post('/auth/find-password', { userId: form.userId, email: form.email });
    sent.value = true;
  } catch (err) {
    serverError.value = err.response?.status === 404
      ? '일치하는 회원 정보가 없습니다. 아이디와 이메일을 확인해주세요.'
      : '요청 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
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
  margin: 0 0 var(--space-sm);
  color: var(--color-text-main);
}

.desc {
  font-size: 13px;
  color: var(--color-text-sub);
  text-align: center;
  margin: 0 0 var(--space-lg);
  line-height: 1.6;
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

/* 전송 완료 */
.sent-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-sm);
  padding: var(--space-lg) 0;
  text-align: center;
}

.sent-icon {
  color: var(--color-primary);
}

.sent-msg {
  font-size: 16px;
  font-weight: 700;
  margin: 0;
}

.sent-sub {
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
