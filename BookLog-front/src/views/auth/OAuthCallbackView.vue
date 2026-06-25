<template>
  <div class="callback-wrap">
    <div class="callback-brand">
      <span class="cb-logo-serif">Pause</span><span class="cb-logo-sans">Log</span>
    </div>
    <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>
    <p v-else class="loading-msg">로그인 처리 중...</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import api from '../../api/index';

const route    = useRoute();
const router   = useRouter();
const authStore = useAuthStore();
const errorMsg  = ref('');

onMounted(async () => {
  const provider = route.params.provider;   // 'kakao' | 'naver'
  const code     = route.query.code;
  const state    = route.query.state;

  if (!code || !state) {
    errorMsg.value = '잘못된 접근입니다. 다시 시도해 주세요.';
    return;
  }

  try {
    const { data } = await api.post(
      `/auth/oauth/${provider}/callback`,
      { code, state },
      { withCredentials: true },
    );
    authStore.socialLogin(data);

    // 최초 가입한 소셜 회원 → 프로필 보완 단계로 이동
    // 기존 회원 → 홈으로 이동
    if (data.isNewUser) {
      router.replace('/my/profile-setup');
    } else {
      router.replace('/');
    }
  } catch (err) {
    const msg = err.response?.data?.message || '소셜 로그인 처리 중 오류가 발생했습니다.';
    errorMsg.value = msg;
    // 3초 후 로그인 페이지로 이동
    setTimeout(() => router.replace('/login'), 3000);
  }
});
</script>

<style scoped>
.callback-wrap {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: var(--space-md);
  min-height: 60vh;
}

.callback-brand {
  display: flex;
  align-items: baseline;
  gap: 1px;
  margin-bottom: var(--space-sm);
}

.cb-logo-serif {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 22px;
  font-weight: 700;
  font-style: italic;
  color: var(--color-primary);
}

.cb-logo-sans {
  font-family: var(--font-sans, "Inter", sans-serif);
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-main);
}

.loading-msg {
  font-size: 15px;
  color: var(--color-text-sub);
  font-style: italic;
}

.error-msg {
  font-size: 15px;
  color: var(--color-danger);
  text-align: center;
}
</style>
