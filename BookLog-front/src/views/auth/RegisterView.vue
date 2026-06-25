<template>
  <div class="auth-page">
    <div class="auth-brand">
      <span class="auth-logo-serif">Pause</span><span class="auth-logo-sans">Log</span>
    </div>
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
          maxlength="20"
          @input="sanitizeUserId"
          @blur="validateUserId"
        />
        <p v-if="errors.userId" class="error-msg">{{ errors.userId }}</p>
        <p v-else-if="userIdAvailable" class="success-msg">사용 가능한 아이디입니다.</p>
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
        <label>이메일</label>
        <EmailInput
          v-model="form.email"
          :has-error="!!errors.email"
          @blur="validateEmail"
          @update:model-value="emailAvailable = false"
        />
        <p v-if="errors.email" class="error-msg">{{ errors.email }}</p>
        <p v-else-if="emailAvailable" class="success-msg">사용 가능한 이메일입니다.</p>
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
          maxlength="20"
          @input="nicknameAvailable = false"
          @blur="validateNickname"
        />
        <p v-if="errors.nickname" class="error-msg">{{ errors.nickname }}</p>
        <p v-else-if="nicknameAvailable" class="success-msg">사용 가능한 닉네임입니다.</p>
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
import api from '../../api/index';
import EmailInput from '../../components/common/EmailInput.vue';

const router    = useRouter();
const authStore = useAuthStore();
const loading   = ref(false);
const serverError = ref('');

const userIdAvailable   = ref(false);
const emailAvailable    = ref(false);
const nicknameAvailable = ref(false);

const form = reactive({
  userId: '', password: '', confirmPassword: '', email: '', nickname: '',
});
const errors = reactive({
  userId: '', password: '', confirmPassword: '', email: '', nickname: '',
});

const EMAIL_RE = /^[^@\s]+@[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)*\.[a-zA-Z]{2,}$/;

// ── 아이디 ───────────────────────────────────────────────────────
const sanitizeUserId = () => {
  form.userId = form.userId.replace(/[^a-zA-Z0-9]/g, '');
  userIdAvailable.value = false;
};
const validateUserId = async () => {
  userIdAvailable.value = false;
  if (!form.userId)            { errors.userId = '아이디를 입력해주세요.'; return; }
  if (form.userId.length < 4)  { errors.userId = '4자 이상 입력해주세요.'; return; }
  if (!/^[a-zA-Z0-9]+$/.test(form.userId)) { errors.userId = '영문·숫자만 사용 가능합니다.'; return; }
  try {
    await api.get('/users/check-id', { params: { userId: form.userId } });
    errors.userId = '';
    userIdAvailable.value = true;
  } catch (err) {
    errors.userId = err.response?.status === 409 ? '이미 사용 중인 아이디입니다.'
                  : err.response?.status === 400  ? '아이디 형식이 올바르지 않습니다.'
                  : '중복 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
  }
};

// ── 비밀번호 ──────────────────────────────────────────────────────
const validatePassword = () => {
  errors.password = /^(?=.*[a-zA-Z])(?=.*\d).{8,}$/.test(form.password)
    ? '' : '8자 이상 영문+숫자 조합이어야 합니다.';
  if (form.confirmPassword) validateConfirmPassword();
};
const validateConfirmPassword = () => {
  errors.confirmPassword = form.password === form.confirmPassword
    ? '' : '비밀번호가 일치하지 않습니다.';
};

// ── 이메일 ───────────────────────────────────────────────────────
const validateEmail = async () => {
  emailAvailable.value = false;
  if (!form.email)               { errors.email = '이메일을 입력해주세요.'; return; }
  if (!EMAIL_RE.test(form.email)) { errors.email = '유효한 이메일을 입력해주세요. (예: user@gmail.com)'; return; }
  try {
    await api.get('/users/check-email', { params: { email: form.email } });
    errors.email = '';
    emailAvailable.value = true;
  } catch (err) {
    errors.email = err.response?.status === 409 ? '이미 사용 중인 이메일입니다.'
                 : '이메일 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
  }
};

// ── 닉네임 ───────────────────────────────────────────────────────
const validateNickname = async () => {
  nicknameAvailable.value = false;
  if (!form.nickname || form.nickname.length < 2) { errors.nickname = '2자 이상 입력해주세요.'; return; }
  if (form.nickname.length > 20)                  { errors.nickname = '20자 이하로 입력해주세요.'; return; }
  try {
    await api.get('/users/check-nickname', { params: { nickname: form.nickname } });
    errors.nickname = '';
    nicknameAvailable.value = true;
  } catch (err) {
    errors.nickname = err.response?.status === 409 ? '이미 사용 중인 닉네임입니다.'
                    : '닉네임 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
  }
};

// ── 제출 ──────────────────────────────────────────────────────────
const isFormValid = computed(() => {
  const noErrors = Object.values(errors).every((e) => e === '');
  const filled = form.userId && form.password && form.confirmPassword && form.email && form.nickname;
  return noErrors && !!filled;
});

const submit = async () => {
  await validateUserId();
  validatePassword();
  validateConfirmPassword();
  await validateEmail();
  await validateNickname();
  if (!isFormValid.value) return;
  loading.value = true;
  serverError.value = '';
  try {
    await authStore.signup(form);
    router.push('/');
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

.success-msg {
  font-size: 12px;
  color: #22c55e;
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
