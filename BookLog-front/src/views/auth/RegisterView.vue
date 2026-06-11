<template>
  <div class="auth-page">
    <h1 class="auth-title">회원가입</h1>

    <form @submit.prevent="submit">
      <!-- 아이디 -->
      <div class="form-field">
        <label for="userId">아이디</label>
        <input
          id="userId"
          v-model="form.userId"
          class="input"
          :class="{ 'is-error': errors.userId }"
          placeholder="4~20자 영문·숫자"
          @blur="validateUserId"
        />
        <p v-if="errors.userId" class="error-msg">{{ errors.userId }}</p>
      </div>

      <!-- 비밀번호 -->
      <div class="form-field">
        <label for="password">비밀번호</label>
        <input
          id="password"
          v-model="form.password"
          class="input"
          :class="{ 'is-error': errors.password }"
          type="password"
          placeholder="8자 이상 영문+숫자 조합"
          @blur="validatePassword"
        />
        <p v-if="errors.password" class="error-msg">{{ errors.password }}</p>
      </div>

      <!-- 비밀번호 확인 -->
      <div class="form-field">
        <label for="confirmPassword">비밀번호 확인</label>
        <input
          id="confirmPassword"
          v-model="form.confirmPassword"
          class="input"
          :class="{ 'is-error': errors.confirmPassword }"
          type="password"
          placeholder="비밀번호를 다시 입력하세요"
          @blur="validateConfirmPassword"
        />
        <p v-if="errors.confirmPassword" class="error-msg">{{ errors.confirmPassword }}</p>
      </div>

      <!-- 이메일 -->
      <div class="form-field">
        <label for="email">이메일</label>
        <input
          id="email"
          v-model="form.email"
          class="input"
          :class="{ 'is-error': errors.email }"
          type="email"
          placeholder="example@email.com"
          @blur="validateEmail"
        />
        <p v-if="errors.email" class="error-msg">{{ errors.email }}</p>
      </div>

      <!-- 닉네임 -->
      <div class="form-field">
        <label for="nickname">닉네임</label>
        <input
          id="nickname"
          v-model="form.nickname"
          class="input"
          :class="{ 'is-error': errors.nickname }"
          placeholder="2~20자"
          @blur="validateNickname"
        />
        <p v-if="errors.nickname" class="error-msg">{{ errors.nickname }}</p>
      </div>

      <p v-if="serverError" class="error-msg server-error">{{ serverError }}</p>

      <button class="btn primary full-width" type="submit" :disabled="!isFormValid || loading">
        {{ loading ? '처리 중...' : '가입하기' }}
      </button>
    </form>

    <p class="sub-link">
      이미 계정이 있으신가요?
      <router-link to="/login">로그인</router-link>
    </p>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const serverError = ref('');

const form = reactive({
  userId: '',
  password: '',
  confirmPassword: '',
  email: '',
  nickname: '',
});
const errors = reactive({
  userId: '',
  password: '',
  confirmPassword: '',
  email: '',
  nickname: '',
});

const validateUserId = () => {
  errors.userId = /^[a-zA-Z0-9]{4,20}$/.test(form.userId)
    ? '' : '4~20자 영문·숫자만 사용 가능합니다.';
};
const validatePassword = () => {
  errors.password = /^(?=.*[a-zA-Z])(?=.*\d).{8,}$/.test(form.password)
    ? '' : '8자 이상 영문+숫자 조합이어야 합니다.';
  if (form.confirmPassword) validateConfirmPassword();
};
const validateConfirmPassword = () => {
  errors.confirmPassword = form.password === form.confirmPassword
    ? '' : '비밀번호가 일치하지 않습니다.';
};
const validateEmail = () => {
  errors.email = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)
    ? '' : '올바른 이메일 형식이 아닙니다.';
};
const validateNickname = () => {
  errors.nickname = form.nickname.length >= 2 && form.nickname.length <= 20
    ? '' : '2~20자로 입력해주세요.';
};

const isFormValid = computed(() => {
  const noErrors = Object.values(errors).every((e) => e === '');
  const filled = form.userId && form.password && form.confirmPassword && form.email && form.nickname;
  return noErrors && !!filled;
});

const submit = async () => {
  validateUserId();
  validatePassword();
  validateConfirmPassword();
  validateEmail();
  validateNickname();
  if (!isFormValid.value) return;
  loading.value = true;
  serverError.value = '';
  try {
    await authStore.signup(form);
    router.push({ path: '/login', query: { registered: 'true' } });
  } catch (err) {
    serverError.value = err.response?.data?.message || '회원가입에 실패했습니다.';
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
  margin-bottom: var(--space-sm);
  text-align: center;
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
