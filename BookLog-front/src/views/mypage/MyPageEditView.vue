<template>
  <section class="page edit-page">
    <h1 class="page-title">프로필 수정</h1>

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

const saveProfile = async () => {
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
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  opacity: 0;
  transition: opacity 0.18s;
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
