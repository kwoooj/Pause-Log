<template>
  <div class="auth-page">
    <div class="auth-brand">
      <span class="auth-logo-serif">Pause</span><span class="auth-logo-sans">Log</span>
    </div>
    <h1 class="auth-title">로그인</h1>

    <form @submit.prevent="submit">
      <!-- 아이디 -->
      <div class="form-field">
        <label for="userId">아이디</label>
        <input
          id="userId"
          v-model="form.userId"
          class="input"
          placeholder="아이디"
          maxlength="20"
          @input="sanitizeUserId"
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

    <!-- 소셜 로그인 구분선 -->
    <div class="divider">
      <span>또는</span>
    </div>

    <!-- 소셜 아이콘 버튼 -->
    <div class="social-row">
      <button class="social-icon-btn kakao" @click="socialLogin('kakao')" :disabled="socialLoading" title="카카오로 시작하기">
        <img src="https://developers.kakao.com/assets/img/about/logos/kakaolink/kakaolink_btn_small.png"
             alt="카카오 로고" class="social-icon" />
      </button>
      <button class="social-icon-btn naver" @click="socialLogin('naver')" :disabled="socialLoading" title="네이버로 시작하기">
        <span class="naver-n">N</span>
      </button>
    </div>

    <p class="sub-link">
      아직 계정이 없으신가요?
      <router-link to="/register">회원가입</router-link>
      <span class="sub-sep">|</span>
      <router-link to="/find-password" class="sub-muted">비밀번호 찾기</router-link>
    </p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import api from '../../api/index';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const socialLoading = ref(false);
const errorMsg = ref('');

const form = reactive({ userId: '', password: '' });

// 영문·숫자 외 문자(한글, 특수기호 등) 실시간 제거
const sanitizeUserId = () => {
  form.userId = form.userId.replace(/[^a-zA-Z0-9]/g, '');
};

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

/** 소셜 로그인: 서버에서 인가 URL 받아 리다이렉트 */
const socialLogin = async (provider) => {
  if (socialLoading.value) return;
  socialLoading.value = true;
  try {
    const { data } = await api.get(`/auth/oauth/${provider}/authorize`, {
      withCredentials: true,
    });
    window.location.href = data.authorizationUrl;
  } catch {
    errorMsg.value = `${provider === 'kakao' ? '카카오' : '네이버'} 로그인 연결에 실패했습니다.`;
    socialLoading.value = false;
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

/* 소셜 로그인 구분선 */
.divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: var(--space-md) 0;
  color: var(--color-text-sub);
  font-size: 13px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--color-border);
}

/* 소셜 아이콘 버튼 행 */
.social-row {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-bottom: var(--space-md);
}

.social-icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  transition: opacity 0.15s, transform 0.15s;
}

.social-icon-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.social-icon-btn:hover:not(:disabled) {
  opacity: 0.85;
  transform: scale(1.07);
}

.social-icon-btn.kakao {
  background: #FEE500;
}

.social-icon-btn.naver {
  background: #03C75A;
}

.social-icon {
  width: 22px;
  height: 22px;
  object-fit: contain;
}

.naver-n {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  background: #fff;
  color: #03C75A;
  font-size: 14px;
  font-weight: 900;
  border-radius: 3px;
}

.sub-sep {
  margin: 0 6px;
  color: var(--color-text-disabled);
}

.sub-muted {
  color: var(--color-text-sub) !important;
  font-weight: 400 !important;
}
</style>
