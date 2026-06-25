<template>
  <section class="page edit-page">
    <span class="page-eyebrow">My Profile</span>
    <h1 class="page-title edit-view-title">프로필 수정</h1>

    <div class="edit-section">
      <form @submit.prevent="saveProfile">
        <!-- 아바타 클릭으로 파일 선택 -->
        <div class="avatar-row form-field">
          <div class="avatar-clickable" @click="$refs.fileInput.click()" title="클릭하여 이미지 변경">
            <img
              v-if="imagePreview || profile.profileImage"
              :src="imagePreview || profile.profileImage"
              class="avatar"
              alt="프로필 미리보기"
            />
            <div v-else class="avatar avatar-placeholder" />
            <div class="avatar-overlay">
              <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/>
                <circle cx="12" cy="13" r="4"/>
              </svg>
            </div>
          </div>
          <input
            ref="fileInput"
            type="file"
            accept="image/*"
            style="display:none"
            @change="onFileChange"
          />
          <p v-if="imageUploadError" class="error-msg">{{ imageUploadError }}</p>
        </div>

        <!-- 닉네임 -->
        <div class="form-field">
          <label for="nickname">닉네임</label>
          <input
            id="nickname"
            v-model="profile.nickname"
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

        <!-- 이메일 -->
        <div class="form-field">
          <label>이메일</label>
          <!-- 소셜 회원: 읽기 전용 -->
          <template v-if="isSocial">
            <input
              class="input input-readonly"
              :value="profile.email || '이메일 정보 없음'"
              readonly
              disabled
            />
            <p class="field-hint">
              {{ providerLabel }} 계정 이메일은 변경할 수 없습니다.
              이메일을 바꾸려면 {{ providerLabel }} 앱에서 직접 수정해 주세요.
            </p>
          </template>
          <!-- 일반 회원: 수정 가능 -->
          <template v-else>
            <EmailInput
              v-model="profile.email"
              :has-error="!!emailError"
              @blur="validateEmail"
              @update:model-value="() => { emailAvailable = false; emailError = ''; }"
            />
            <p v-if="emailError" class="error-msg">{{ emailError }}</p>
            <p v-else-if="emailAvailable" class="success-msg">사용 가능한 이메일입니다.</p>
          </template>
        </div>

        <!-- bio -->
        <div class="form-field">
          <label for="bio">한 줄 소개</label>
          <input
            id="bio"
            v-model="profile.bio"
            class="input"
            placeholder="나를 한 마디로 표현해보세요."
          />
        </div>

        <p v-if="profileError" class="error-msg">{{ profileError }}</p>
        <p v-if="profileSuccess" class="success-msg">{{ profileSuccess }}</p>

        <div class="btn-row">
          <button class="btn primary" type="submit" :disabled="!hasChanged || profileLoading">
            {{ profileLoading ? '저장 중...' : '저장' }}
          </button>
          <button class="btn outline" type="button" @click="router.push('/my')">취소</button>
        </div>
      </form>
    </div>

  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';
import { fetchMyInfo } from '../../api/mypage';
import { useAuthStore } from '../../stores/auth';
import EmailInput from '../../components/common/EmailInput.vue';

const router    = useRouter();
const authStore = useAuthStore();

// 소셜 로그인 여부 — 이메일 필드 잠금·저장 시 이메일 제외에 사용
const isSocial = computed(() =>
  authStore.user?.provider && authStore.user.provider !== 'LOCAL'
);
const providerLabel = computed(() => {
  const p = authStore.user?.provider;
  if (p === 'KAKAO') return '카카오';
  if (p === 'NAVER') return '네이버';
  return p ?? '';
});

const profile = reactive({
  nickname:     authStore.user?.nickname     ?? '',
  email:        authStore.user?.email        ?? '',
  profileImage: authStore.user?.profileImage ?? '',
  bio:          authStore.user?.bio          ?? '',
});
const originalProfile = ref({
  nickname:     profile.nickname,
  email:        profile.email,
  profileImage: profile.profileImage,
  bio:          profile.bio,
});
const profileLoading   = ref(false);
const profileError     = ref('');
const profileSuccess   = ref('');
const imagePreview     = ref('');
const imageUploadError = ref('');
const pendingImageFile = ref(null);
const emailError        = ref('');
const emailAvailable    = ref(false);
const nicknameError     = ref('');
const nicknameAvailable = ref(false);

// @ 뒤 도메인이 실제 형식(TLD 2자 이상)인지 검증하는 정규식
const EMAIL_RE = /^[^@\s]+@[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)*\.[a-zA-Z]{2,}$/;

const snapshotProfile = () => {
  originalProfile.value = {
    nickname:     profile.nickname,
    email:        profile.email,
    profileImage: profile.profileImage,
    bio:          profile.bio,
  };
};

const hasChanged = computed(() =>
  profile.nickname !== originalProfile.value.nickname ||
  profile.email !== originalProfile.value.email ||
  profile.bio !== originalProfile.value.bio ||
  !!pendingImageFile.value
);

const validateNickname = async () => {
  nicknameAvailable.value = false;
  if (!profile.nickname) {
    // 닉네임 비어있으면 검증 패스 (선택적으로 처리)
    nicknameError.value = '';
    return;
  }
  if (profile.nickname.length < 2) { nicknameError.value = '2자 이상 입력해주세요.'; return; }
  if (profile.nickname.length > 20) { nicknameError.value = '20자 이하로 입력해주세요.'; return; }
  try {
    await api.get('/users/check-nickname', {
      params: { nickname: profile.nickname, excludeUserId: authStore.user?.userId },
    });
    nicknameError.value = '';
    nicknameAvailable.value = true;
  } catch (err) {
    if (err.response?.status === 409) {
      nicknameError.value = '이미 사용 중인 닉네임입니다.';
    } else {
      nicknameError.value = '닉네임 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
    }
  }
};

const validateEmail = async () => {
  emailAvailable.value = false;
  if (!profile.email) {
    // 이메일은 선택 항목 — 비어 있으면 검증 패스
    emailError.value = '';
    return;
  }
  if (!EMAIL_RE.test(profile.email)) {
    emailError.value = '유효한 이메일을 입력해주세요. (예: user@gmail.com)';
    return;
  }
  // 형식 통과 → 서버 중복 확인 (본인 userId 제외)
  try {
    await api.get('/users/check-email', {
      params: { email: profile.email, excludeUserId: authStore.user?.userId },
    });
    emailError.value = '';
    emailAvailable.value = true;
  } catch (err) {
    if (err.response?.status === 409) {
      emailError.value = '이미 사용 중인 이메일입니다.';
    } else {
      emailError.value = '이메일 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
    }
  }
};

const onFileChange = (e) => {
  const file = e.target.files?.[0];
  if (!file) return;
  imageUploadError.value = '';
  pendingImageFile.value = file;
  imagePreview.value = URL.createObjectURL(file);
};

onMounted(async () => {
  try {
    const { data } = await fetchMyInfo();
    profile.nickname     = data.nickname     ?? '';
    profile.email        = data.email        ?? '';
    profile.profileImage = data.profileImage ?? '';
    profile.bio          = data.bio          ?? '';
  } catch {
    // 실패 시 authStore 값 유지
  } finally {
    snapshotProfile();
  }
});

const saveProfile = async () => {
  if (!hasChanged.value || profileLoading.value) return;

  // 저장 전 최종 검증 (소셜 회원은 이메일 검증 skip)
  await validateNickname();
  if (nicknameError.value) return;
  if (!isSocial.value) {
    await validateEmail();
    if (emailError.value) return;
  }

  profileError.value   = '';
  profileSuccess.value = '';
  profileLoading.value = true;
  try {
    if (pendingImageFile.value) {
      const formData = new FormData();
      formData.append('file', pendingImageFile.value);
      const { data: uploadRes } = await api.post('/users/me/profile-image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      profile.profileImage = uploadRes.profileImageUrl;
    }

    // 소셜 회원은 email 필드를 payload에서 제외 (백엔드도 동일하게 차단)
    const payload = {
      nickname:     profile.nickname,
      profileImage: profile.profileImage,
      bio:          profile.bio,
    };
    if (!isSocial.value) {
      payload.email = profile.email;
    }

    await api.put('/users/me', payload);
    authStore.setUser({
      ...authStore.user,
      nickname:     profile.nickname,
      profileImage: profile.profileImage,
      bio:          profile.bio,
    });
    profileSuccess.value = '프로필이 저장되었습니다.';
    setTimeout(() => router.push('/my'), 800);
  } catch (err) {
    profileError.value = err.response?.data?.message || '저장에 실패했습니다.';
  } finally {
    profileLoading.value = false;
  }
};
</script>

<style scoped>
.edit-page {
  max-width: 560px;
}

@media (max-width: 480px) {
  .avatar-row {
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
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 var(--space-lg);
  padding-bottom: var(--space-md);
  border-bottom: 1px solid var(--color-border);
  color: var(--color-text-main);
  line-height: 1.4;
}

/* ── 아바타 행 ───────────────────────────────────────────────────── */
.avatar-row {
  display: flex;
  align-items: center;
  gap: var(--space-md);
}

.avatar-clickable {
  position: relative;
  width: 72px;
  height: 72px;
  flex-shrink: 0;
  cursor: pointer;
  border-radius: 50%;
}

.avatar-clickable:hover .avatar-overlay {
  opacity: 1;
  background: rgba(0, 0, 0, 0.4);
}

.avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
  border: 1px solid var(--color-border);
}

.avatar-placeholder {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: var(--color-muted);
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.26);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  opacity: 0.72;
  transition: opacity 0.18s, background 0.18s;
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

/* ── 소셜 회원 읽기 전용 필드 ───────────────────────────────────── */
.input-readonly {
  background: var(--color-surface-alt, #f5f5f5);
  color: var(--color-text-sub);
  cursor: not-allowed;
  opacity: 0.75;
}

.field-hint {
  font-size: 12px;
  color: var(--color-text-sub);
  margin: 4px 0 0;
  line-height: 1.5;
}

/* ── 비밀번호 <details> ──────────────────────────────────────────── */
.pw-details {
  /* details 기본 마진 제거 */
}

.pw-summary {
  cursor: pointer;
  list-style: none;
  user-select: none;
}

/* WebKit 삼각형 숨김 */
.pw-summary::-webkit-details-marker {
  display: none;
}

.pw-summary::after {
  content: ' ›';
  font-size: 14px;
  color: var(--color-text-sub);
  transition: transform 0.15s;
  display: inline-block;
}

.pw-details[open] .pw-summary::after {
  transform: rotate(90deg);
}

.pw-form {
  margin-top: var(--space-lg);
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

@media (max-width: 480px) {
  .withdraw-idle {
    flex-direction: column;
    align-items: flex-start;
  }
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

.edit-view-title {
  letter-spacing: -0.01em;
}
</style>
