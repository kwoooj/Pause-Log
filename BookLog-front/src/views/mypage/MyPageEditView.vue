<template>
  <section class="page edit-page">
    <h1 class="page-title">설정</h1>

    <!-- ① 프로필 수정 -->
    <div class="edit-section">
      <h2 class="edit-section-title">프로필 수정</h2>

      <form @submit.prevent="saveProfile">
        <!-- 아바타 미리보기 + 파일 업로드 -->
        <div class="avatar-row form-field">
          <img
            v-if="imagePreview || profile.profileImage"
            :src="imagePreview || profile.profileImage"
            class="avatar"
            alt="프로필 미리보기"
          />
          <div v-else class="avatar avatar-placeholder" />
          <div style="flex:1">
            <label for="profileImageFile">프로필 이미지</label>
            <input
              id="profileImageFile"
              type="file"
              accept="image/*"
              class="input"
              @change="onFileChange"
            />
            <p v-if="imageUploadError" class="error-msg">{{ imageUploadError }}</p>
          </div>
        </div>

        <!-- 닉네임 -->
        <div class="form-field">
          <label for="nickname">닉네임</label>
          <input
            id="nickname"
            v-model="profile.nickname"
            class="input"
            placeholder="닉네임"
          />
        </div>

        <!-- 이메일 -->
        <div class="form-field">
          <label for="email">이메일</label>
          <input
            id="email"
            v-model="profile.email"
            class="input"
            type="email"
            placeholder="이메일"
          />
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
          <button class="btn primary" type="submit" :disabled="profileLoading">
            {{ profileLoading ? '저장 중...' : '저장' }}
          </button>
          <button class="btn outline" type="button" @click="router.push('/my')">취소</button>
        </div>
      </form>
    </div>

    <!-- ② 비밀번호 변경 -->
    <div class="edit-section">
      <details class="pw-details">
        <summary class="edit-section-title pw-summary">비밀번호 변경</summary>

        <form class="pw-form" @submit.prevent="changePassword">
          <!-- 현재 비밀번호 -->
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

          <!-- 새 비밀번호 -->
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

          <!-- 새 비밀번호 확인 -->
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
      </details>
    </div>

    <!-- ③ 회원 탈퇴 -->
    <div class="edit-section withdraw-section">

      <!-- 기본 상태 -->
      <div v-if="!withdrawOpen" class="withdraw-idle">
        <p class="withdraw-desc">탈퇴 시 모든 로그, 서재, 활동 기록이 삭제되며 복구할 수 없습니다.</p>
        <button class="btn outline" @click="withdrawOpen = true">탈퇴하기</button>
      </div>

      <!-- 확인 상태 -->
      <div v-else>
        <p class="withdraw-warn">정말로 탈퇴하시겠습니까? 이 작업은 되돌릴 수 없습니다.</p>
        <div class="form-field">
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
        <p v-if="withdrawError" class="error-msg">{{ withdrawError }}</p>
        <div class="btn-row">
          <button class="btn outline" :disabled="withdrawLoading" @click="deleteAccount">
            {{ withdrawLoading ? '처리 중...' : '탈퇴 확인' }}
          </button>
          <button class="btn outline" @click="resetWithdraw">취소</button>
        </div>
      </div>

    </div>

  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';
import { fetchMyInfo } from '../../api/mypage';
import { useAuthStore } from '../../stores/auth';

const router = useRouter();
const authStore = useAuthStore();

const profile = reactive({
  nickname:     authStore.user?.nickname     ?? '',
  email:        authStore.user?.email        ?? '',
  profileImage: authStore.user?.profileImage ?? '',
  bio:          authStore.user?.bio          ?? '',
});
const profileLoading   = ref(false);
const profileError     = ref('');
const profileSuccess   = ref('');
const imagePreview     = ref('');
const imageUploadError = ref('');
const pendingImageFile = ref(null);

const onFileChange = (e) => {
  const file = e.target.files?.[0];
  if (!file) return;
  imageUploadError.value = '';
  pendingImageFile.value = file;
  imagePreview.value = URL.createObjectURL(file);
};

const pw = reactive({ current: '', next: '', confirm: '' });
const pwErrors = reactive({ next: '', confirm: '' });
const pwLoading = ref(false);
const pwError   = ref('');
const pwSuccess = ref('');

const withdrawOpen    = ref(false);
const withdrawPw      = ref('');
const withdrawLoading = ref(false);
const withdrawError   = ref('');

// 마운트 시 서버에서 최신 사용자 정보를 가져와 폼 초기화 (email 포함)
onMounted(async () => {
  try {
    const { data } = await fetchMyInfo();
    profile.nickname     = data.nickname     ?? '';
    profile.email        = data.email        ?? '';
    profile.profileImage = data.profileImage ?? '';
    profile.bio          = data.bio          ?? '';
  } catch {
    // 실패 시 authStore 값 유지
  }
});

const resetWithdraw = () => {
  withdrawOpen.value    = false;
  withdrawPw.value      = '';
  withdrawError.value   = '';
};

const validateNewPw = () => {
  pwErrors.next = pw.next.length >= 8 && /^(?=.*[a-zA-Z])(?=.*\d).{8,}$/.test(pw.next)
    ? '' : '8자 이상 영문+숫자 조합이어야 합니다.';
};

const validateConfirm = () => {
  pwErrors.confirm = pw.next === pw.confirm ? '' : '새 비밀번호가 일치하지 않습니다.';
};

const saveProfile = async () => {
  profileError.value   = '';
  profileSuccess.value = '';
  profileLoading.value = true;
  try {
    // 파일이 선택된 경우 먼저 업로드하여 URL 획득
    if (pendingImageFile.value) {
      const formData = new FormData();
      formData.append('file', pendingImageFile.value);
      const { data: uploadRes } = await api.post('/users/me/profile-image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      profile.profileImage = uploadRes.profileImageUrl;
    }

    await api.put('/users/me', {
      nickname:     profile.nickname,
      email:        profile.email,
      profileImage: profile.profileImage,
      bio:          profile.bio,
    });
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

const deleteAccount = async () => {
  if (!withdrawPw.value.trim()) {
    withdrawError.value = '비밀번호를 입력해주세요.';
    return;
  }
  withdrawError.value   = '';
  withdrawLoading.value = true;
  try {
    await api.delete('/users/me', { data: { password: withdrawPw.value } });
    authStore.logout();
    router.push('/');
  } catch (err) {
    withdrawError.value = err.response?.data?.message || '탈퇴 처리에 실패했습니다.';
  } finally {
    withdrawLoading.value = false;
  }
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
    pw.current = '';
    pw.next    = '';
    pw.confirm = '';
    setTimeout(() => router.push('/my'), 800);
  } catch (err) {
    pwError.value = err.response?.data?.message || '비밀번호 변경에 실패했습니다.';
  } finally {
    pwLoading.value = false;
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
  border-radius: var(--radius-lg);
  padding: var(--space-xl);
  margin-bottom: var(--space-lg);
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

.avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid var(--color-border);
}

.avatar-placeholder {
  background: var(--color-muted);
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
</style>
