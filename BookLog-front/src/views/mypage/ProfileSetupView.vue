<template>
  <section class="page setup-page">
    <div class="setup-header">
      <span class="page-eyebrow">New Account</span>
      <h1 class="page-title setup-title">프로필 설정</h1>
      <p class="setup-desc">
        {{ providerLabel }} 계정으로 가입되었습니다.<br />
        서비스에서 사용할 프로필을 설정해 주세요.
      </p>
    </div>

    <div class="edit-section">
      <form @submit.prevent="saveProfile">

        <!-- 닉네임 -->
        <div class="form-field">
          <label for="nickname">닉네임 <span class="required">*</span></label>
          <input
            id="nickname"
            v-model="form.nickname"
            class="input"
            :class="{ 'is-error': nicknameError }"
            placeholder="2~20자"
            maxlength="20"
            @input="nicknameAvailable = false; nicknameError = '';"
            @blur="validateNickname"
          />
          <p v-if="nicknameError" class="error-msg">{{ nicknameError }}</p>
          <p v-else-if="nicknameAvailable" class="success-msg">사용 가능한 닉네임입니다.</p>
        </div>

        <!-- 이메일 (소셜에서 이메일을 받지 못한 경우에만 입력 요청) -->
        <div v-if="!hasEmail" class="form-field">
          <label for="email">이메일 <span class="required">*</span></label>
          <EmailInput
            v-model="form.email"
            :has-error="!!emailError"
            @blur="validateEmail"
            @update:model-value="() => { emailAvailable = false; emailError = ''; }"
          />
          <p v-if="emailError" class="error-msg">{{ emailError }}</p>
          <p v-else-if="emailAvailable" class="success-msg">사용 가능한 이메일입니다.</p>
          <p class="field-hint">
            {{ providerLabel }}에서 이메일 정보를 제공하지 않았습니다. 직접 입력해 주세요.
          </p>
        </div>

        <!-- 이메일 있을 때는 읽기 전용 표시 -->
        <div v-else class="form-field">
          <label>이메일</label>
          <input
            class="input input-readonly"
            :value="form.email"
            readonly
            disabled
          />
          <p class="field-hint">
            {{ providerLabel }} 계정 이메일은 변경할 수 없습니다.
          </p>
        </div>

        <!-- 한 줄 소개 (선택) -->
        <div class="form-field">
          <label for="bio">한 줄 소개 <span class="optional">(선택)</span></label>
          <input
            id="bio"
            v-model="form.bio"
            class="input"
            placeholder="나를 한 마디로 표현해보세요."
            maxlength="200"
          />
        </div>

        <p v-if="submitError" class="error-msg">{{ submitError }}</p>

        <div class="btn-row">
          <button class="btn primary full-width" type="submit" :disabled="loading">
            {{ loading ? '저장 중...' : '프로필 저장하고 시작하기' }}
          </button>
        </div>

        <button type="button" class="skip-btn" @click="skip">
          나중에 설정하기
        </button>

      </form>
    </div>
  </section>
</template>

<script setup>
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';
import { useAuthStore } from '../../stores/auth';
import EmailInput from '../../components/common/EmailInput.vue';

const router    = useRouter();
const authStore = useAuthStore();

const providerLabel = computed(() => {
  const p = authStore.user?.provider;
  if (p === 'KAKAO') return '카카오';
  if (p === 'NAVER') return '네이버';
  return p ?? '소셜';
});

// 소셜 로그인으로 이메일을 받았는지 여부
const hasEmail = computed(() => Boolean(authStore.user?.email));

const form = reactive({
  nickname: authStore.user?.nickname ?? '',
  email:    authStore.user?.email    ?? '',
  bio:      authStore.user?.bio      ?? '',
});

const loading        = ref(false);
const submitError    = ref('');
const nicknameError  = ref('');
const nicknameAvailable = ref(false);
const emailError     = ref('');
const emailAvailable = ref(false);

const EMAIL_RE = /^[^@\s]+@[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)*\.[a-zA-Z]{2,}$/;

const validateNickname = async () => {
  nicknameAvailable.value = false;
  if (!form.nickname) { nicknameError.value = '닉네임을 입력해주세요.'; return; }
  if (form.nickname.length < 2) { nicknameError.value = '2자 이상 입력해주세요.'; return; }
  if (form.nickname.length > 20) { nicknameError.value = '20자 이하로 입력해주세요.'; return; }
  try {
    await api.get('/users/check-nickname', {
      params: { nickname: form.nickname, excludeUserId: authStore.user?.userId },
    });
    nicknameError.value = '';
    nicknameAvailable.value = true;
  } catch (err) {
    nicknameError.value = err.response?.status === 409
      ? '이미 사용 중인 닉네임입니다.'
      : '닉네임 확인 중 오류가 발생했습니다.';
  }
};

const validateEmail = async () => {
  emailAvailable.value = false;
  if (!form.email) { emailError.value = '이메일을 입력해주세요.'; return; }
  if (!EMAIL_RE.test(form.email)) { emailError.value = '올바른 이메일 형식이 아닙니다.'; return; }
  try {
    await api.get('/users/check-email', {
      params: { email: form.email, excludeUserId: authStore.user?.userId },
    });
    emailError.value = '';
    emailAvailable.value = true;
  } catch (err) {
    emailError.value = err.response?.status === 409
      ? '이미 사용 중인 이메일입니다.'
      : '이메일 확인 중 오류가 발생했습니다.';
  }
};

const saveProfile = async () => {
  await validateNickname();
  if (nicknameError.value) return;

  // 이메일이 없는 경우 입력 필수
  if (!hasEmail.value) {
    await validateEmail();
    if (emailError.value) return;
  }

  submitError.value = '';
  loading.value     = true;
  try {
    const payload = {
      nickname: form.nickname,
      bio:      form.bio,
    };
    // 소셜 회원이어도 이메일이 없는 경우에만 이메일 전송 (백엔드 수정 범위 내)
    if (!hasEmail.value && form.email) {
      payload.email = form.email;
    }

    await api.put('/users/me', payload);
    authStore.setUser({
      ...authStore.user,
      nickname: form.nickname,
      bio:      form.bio,
      ...(payload.email ? { email: payload.email } : {}),
    });
    router.replace('/');
  } catch (err) {
    submitError.value = err.response?.data?.message || '저장에 실패했습니다.';
  } finally {
    loading.value = false;
  }
};

// 나중에 설정하기 — 홈으로 바로 이동
const skip = () => router.replace('/');
</script>

<style scoped>
.setup-page {
  max-width: 480px;
  margin: 0 auto;
}

.setup-header {
  text-align: center;
  margin-bottom: var(--space-xl);
}

.page-eyebrow {
  display: block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--color-accent, #B5763A);
  margin-bottom: 6px;
}

.setup-title {
  font-family: var(--font-serif, "Playfair Display", Georgia, serif) !important;
  font-size: 26px !important;
  letter-spacing: -0.01em;
}

.setup-desc {
  font-size: 14px;
  color: var(--color-text-sub);
  line-height: 1.6;
  margin: var(--space-sm) 0 0;
}

.edit-section {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl, 24px);
  padding: var(--space-xl);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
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

.required {
  color: var(--color-danger);
  margin-left: 2px;
}

.optional {
  font-size: 12px;
  color: var(--color-text-sub);
  font-weight: 400;
}

.btn-row {
  margin-top: var(--space-lg);
}

.error-msg {
  font-size: 12px;
  color: var(--color-danger);
  margin: 4px 0 0;
}

.success-msg {
  font-size: 12px;
  color: var(--color-primary);
  font-weight: 600;
  margin: 4px 0 0;
}

.field-hint {
  font-size: 12px;
  color: var(--color-text-sub);
  margin: 4px 0 0;
  line-height: 1.5;
}

.input-readonly {
  background: var(--color-surface-alt, #f5f5f5);
  color: var(--color-text-sub);
  cursor: not-allowed;
  opacity: 0.75;
}

.skip-btn {
  display: block;
  width: 100%;
  margin-top: var(--space-md);
  background: none;
  border: none;
  font-size: 13px;
  color: var(--color-text-sub);
  cursor: pointer;
  text-align: center;
  text-decoration: underline;
  padding: var(--space-sm) 0;
}

.skip-btn:hover {
  color: var(--color-text-main);
}
</style>
