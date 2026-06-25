<template>
  <div class="callback-wrap">
    <div class="callback-brand">
      <span class="cb-logo-serif">Pause</span><span class="cb-logo-sans">Log</span>
    </div>
    <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>
    <p v-else class="loading-msg">탈퇴 처리 중...</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '../../stores/auth';
import api from '../../api/index';

const route     = useRoute();
const router    = useRouter();
const authStore = useAuthStore();
const errorMsg  = ref('');

onMounted(async () => {
  const provider = route.params.provider;   // 'kakao' | 'naver'
  const code     = route.query.code;
  const state    = route.query.state;

  if (!code || !state) {
    errorMsg.value = '잘못된 접근입니다. 다시 시도해 주세요.';
    setTimeout(() => router.replace('/my/settings'), 3000);
    return;
  }

  // 로그인 상태가 아니면 진행 불가
  if (!authStore.isLoggedIn) {
    errorMsg.value = '로그인이 필요합니다.';
    setTimeout(() => router.replace('/login'), 3000);
    return;
  }

  try {
    // 서버: state 쿠키 검증 → providerId 일치 확인 → 연동 해제 → soft-delete
    await api.post(
      `/auth/oauth/${provider}/reauth-withdraw-callback`,
      { code, state },
      { withCredentials: true },
    );

    // 탈퇴 완료 → 로컬 세션 정리 후 홈으로 이동
    await authStore.logout();
    router.replace('/');
  } catch (err) {
    const msg = err.response?.data?.message || '탈퇴 처리 중 오류가 발생했습니다. 다시 시도해 주세요.';
    errorMsg.value = msg;
    setTimeout(() => router.replace('/my/settings'), 3000);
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
