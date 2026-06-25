<template>
  <section class="page edit-page">
    <span class="page-eyebrow">Account</span>
    <h1 class="page-title settings-view-title">회원정보 수정</h1>

    <!-- ① 비밀번호 변경 (일반 회원만 표시) -->
    <div v-if="!isSocial" class="edit-section">
      <h2 class="edit-section-title">비밀번호 변경</h2>

      <form @submit.prevent="changePassword">
        <div class="form-field">
          <label for="currentPw">현재 비밀번호</label>
          <input
            id="currentPw"
            v-model="pw.current"
            class="input"
            type="password"
            placeholder="현재 비밀번호"
          />
        </div>

        <div class="form-field">
          <label for="newPw">새 비밀번호</label>
          <input
            id="newPw"
            v-model="pw.next"
            class="input"
            :class="{ 'is-error': pwErrors.next }"
            type="password"
            placeholder="8자 이상 영문+숫자 조합"
            @blur="validateNewPw"
            @input="pwErrors.next = ''"
          />
          <p v-if="pwErrors.next" class="error-msg">{{ pwErrors.next }}</p>
        </div>

        <div class="form-field">
          <label for="confirmPw">새 비밀번호 확인</label>
          <input
            id="confirmPw"
            v-model="pw.confirm"
            class="input"
            :class="{ 'is-error': pwErrors.confirm }"
            type="password"
            placeholder="새 비밀번호 재입력"
            @blur="validateConfirm"
            @input="pwErrors.confirm = ''"
          />
          <p v-if="pwErrors.confirm" class="error-msg">{{ pwErrors.confirm }}</p>
        </div>

        <p v-if="pwError" class="error-msg">{{ pwError }}</p>
        <p v-if="pwSuccess" class="success-msg">{{ pwSuccess }}</p>

        <div class="btn-row">
          <button class="btn primary" type="submit" :disabled="pwLoading">
            {{ pwLoading ? '변경 중...' : '변경' }}
          </button>
        </div>
      </form>
    </div>

    <!-- ② 회원 탈퇴 -->
    <div class="edit-section withdraw-section">

      <div v-if="!withdrawOpen" class="withdraw-idle">
        <p class="withdraw-desc">탈퇴 시 모든 로그, 서재, 활동 기록이 삭제되며 복구할 수 없습니다.</p>
        <button class="btn danger" @click="withdrawOpen = true">탈퇴하기</button>
      </div>

      <div v-else>
        <p class="withdraw-warn">정말로 탈퇴하시겠습니까? 이 작업은 되돌릴 수 없습니다.</p>

        <!-- 일반 회원: 비밀번호 입력 -->
        <div v-if="!isSocial" class="form-field">
          <label for="withdrawPw">비밀번호 확인</label>
          <input
            id="withdrawPw"
            v-model="withdrawPw"
            class="input"
            type="password"
            placeholder="현재 비밀번호를 입력하세요"
            @keyup.enter="deleteAccount"
          />
        </div>

        <!-- 소셜 회원: 재인증 안내 -->
        <div v-else class="social-withdraw-info">
          <p>
            <strong>{{ providerLabel }}</strong> 계정으로 가입하셨습니다.<br />
            탈퇴를 위해 {{ providerLabel }} 계정으로 본인 확인이 필요합니다.
          </p>
          <p class="social-withdraw-notice">
            아래 버튼을 누르면 {{ providerLabel }} 로그인 화면으로 이동합니다.<br />
            인증 완료 후 자동으로 탈퇴가 처리되며, 연동도 해제됩니다.
          </p>
        </div>

        <p v-if="withdrawError" class="error-msg">{{ withdrawError }}</p>
        <div class="btn-row">
          <!-- 일반 회원: 비밀번호 확인 후 탈퇴 -->
          <button
            v-if="!isSocial"
            class="btn danger"
            :disabled="withdrawLoading"
            @click="deleteAccount"
          >
            {{ withdrawLoading ? '처리 중...' : '탈퇴 확인' }}
          </button>
          <!-- 소셜 회원: 재인증 페이지로 이동 -->
          <button
            v-else
            class="btn danger"
            :disabled="withdrawLoading"
            @click="startSocialReauthWithdraw"
          >
            {{ withdrawLoading ? '이동 중...' : `${providerLabel}로 본인 확인 후 탈퇴` }}
          </button>
          <button class="btn outline" @click="resetWithdraw">취소</button>
        </div>
      </div>

    </div>

  </section>
</template>

<script setup>
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';
import { useAuthStore } from '../../stores/auth';

const router    = useRouter();
const authStore = useAuthStore();

// 소셜 로그인 여부
const isSocial = computed(() =>
  authStore.user?.provider && authStore.user.provider !== 'LOCAL'
);
const providerLabel = computed(() => {
  const p = authStore.user?.provider;
  if (p === 'KAKAO') return '카카오';
  if (p === 'NAVER') return '네이버';
  return p ?? '';
});

const pw       = reactive({ current: '', next: '', confirm: '' });
const pwErrors = reactive({ next: '', confirm: '' });
const pwLoading = ref(false);
const pwError   = ref('');
const pwSuccess = ref('');

const withdrawOpen    = ref(false);
const withdrawPw      = ref('');
const withdrawLoading = ref(false);
const withdrawError   = ref('');

const validateNewPw = () => {
  pwErrors.next = /^(?=.*[a-zA-Z])(?=.*\d).{8,}$/.test(pw.next)
    ? '' : '8자 이상 영문+숫자 조합이어야 합니다.';
};

const validateConfirm = () => {
  pwErrors.confirm = pw.next === pw.confirm ? '' : '새 비밀번호가 일치하지 않습니다.';
};

const resetWithdraw = () => {
  withdrawOpen.value  = false;
  withdrawPw.value    = '';
  withdrawError.value = '';
};

const changePassword = async () => {
  validateNewPw();
  validateConfirm();
  if (pwErrors.next || pwErrors.confirm) return;
  pwError.value   = '';
  pwSuccess.value = '';
  pwLoading.value = true;
  try {
    await api.put('/users/me', {
      currentPassword: pw.current,
      newPassword:     pw.next,
    });
    pwSuccess.value = '비밀번호가 변경되었습니다.';
    pw.current = ''; pw.next = ''; pw.confirm = '';
    setTimeout(() => router.push('/my'), 800);
  } catch (err) {
    pwError.value = err.response?.data?.message || '비밀번호 변경에 실패했습니다.';
  } finally {
    pwLoading.value = false;
  }
};

// 일반 회원 탈퇴 (비밀번호 확인)
const deleteAccount = async () => {
  if (!withdrawPw.value.trim()) {
    withdrawError.value = '비밀번호를 입력해주세요.';
    return;
  }
  withdrawError.value   = '';
  withdrawLoading.value = true;
  try {
    await api.delete('/users/me', { data: { password: withdrawPw.value } });
    await authStore.logout();
    router.push('/');
  } catch (err) {
    withdrawError.value = err.response?.data?.message || '탈퇴 처리에 실패했습니다.';
  } finally {
    withdrawLoading.value = false;
  }
};

// 소셜 회원 탈퇴: 재인증 URL 받아서 리다이렉트
const startSocialReauthWithdraw = async () => {
  const provider = authStore.user?.provider?.toLowerCase(); // 'kakao' | 'naver'
  if (!provider) {
    withdrawError.value = '소셜 계정 정보를 찾을 수 없습니다.';
    return;
  }

  withdrawError.value   = '';
  withdrawLoading.value = true;
  try {
    // 서버에서 재인증 URL + reauth state 쿠키 발급
    const { data } = await api.get(
      `/auth/oauth/${provider}/reauth-withdraw-authorize`,
      { withCredentials: true },
    );
    // 소셜 플랫폼 인가 페이지로 이동 (콜백은 OAuthReauthWithdrawCallbackView가 처리)
    window.location.href = data.authorizationUrl;
  } catch (err) {
    withdrawError.value = err.response?.data?.message || '재인증 URL 요청에 실패했습니다. 다시 시도해 주세요.';
    withdrawLoading.value = false;
  }
  // window.location.href 이동 후에는 finally가 실행되지 않으므로 별도 처리 불필요
};
</script>

<style scoped>
.page-eyebrow {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
  margin-bottom: 6px;
}

.settings-view-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif) !important;
  letter-spacing: -0.01em;
}

.edit-page {
  max-width: 560px;
}

/* ── 편집 섹션 ───────────────────────────────────────────────────── */
.edit-section {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl, 24px);
  padding: var(--space-xl);
  margin-bottom: var(--space-lg);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.07);
}

.edit-section-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif);
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 var(--space-lg);
  padding-bottom: var(--space-md);
  border-bottom: 1px solid var(--color-border);
  color: var(--color-text-main);
  letter-spacing: -0.01em;
}

/* ── 폼 필드 ─────────────────────────────────────────────────────── */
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

/* ── 버튼 행 ─────────────────────────────────────────────────────── */
.btn-row {
  display: flex;
  gap: var(--space-sm);
  margin-top: var(--space-md);
  justify-content: flex-end;
}

/* ── 메시지 ──────────────────────────────────────────────────────── */
.error-msg {
  font-size: 12px;
  color: var(--color-danger);
  margin: 4px 0 0;
}

.success-msg {
  font-size: 13px;
  color: var(--color-primary);
  font-weight: 600;
  margin: 0 0 var(--space-sm);
}

/* ── 회원 탈퇴 ───────────────────────────────────────────────────── */
.withdraw-idle {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-lg);
}

.withdraw-desc {
  font-size: 13px;
  color: var(--color-text-sub);
  margin: 0;
  line-height: 1.6;
}

.withdraw-warn {
  font-size: 13px;
  color: var(--color-text-sub);
  margin: 0 0 var(--space-md);
  line-height: 1.6;
}

.social-withdraw-info {
  font-size: 13px;
  color: var(--color-text-sub);
  margin: 0 0 var(--space-md);
  line-height: 1.6;
  padding: 10px 14px;
  background: var(--color-primary-soft, #f0f5ff);
  border-radius: var(--radius-md);
}

.social-withdraw-info p {
  margin: 0 0 8px;
}

.social-withdraw-info p:last-child {
  margin-bottom: 0;
}

.social-withdraw-notice {
  font-size: 12px;
  color: var(--color-text-sub);
  opacity: 0.85;
}

@media (max-width: 480px) {
  .withdraw-idle {
    flex-direction: column;
    align-items: flex-start;
  }

  .btn-row {
    flex-direction: column;
  }

  .btn-row .btn {
    width: 100%;
    justify-content: center;
  }
}
</style>
