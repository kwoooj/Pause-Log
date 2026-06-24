<template>
  <section class="page">

    <!-- 툴바 -->
    <div class="library-toolbar">
      <h1 class="page-title" style="margin:0">Library</h1>
      <select v-model="sort" class="select" style="width:auto" @change="load">
        <option value="recent">최근 등록순</option>
        <option value="title">가나다순</option>
      </select>
    </div>

    <!-- 상태 필터 탭 -->
    <div class="tab-bar">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        :class="['tab-item', { active: filter === tab.value }]"
        @click="setFilter(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <!-- 도서 그리드 -->
    <div v-if="books.length > 0" class="library-grid">
      <article
        v-for="item in books"
        :key="item.userBookId"
        class="library-card"
        @click="router.push(`/book/${item.isbn}`)"
      >
        <!-- 커버 -->
        <div class="cover-wrap">
          <img
            :src="item.coverUrl || '/default-cover.png'"
            :alt="displayBookTitle(item)"
            class="book-cover"
          />
          <!-- 호버 삭제 오버레이 -->
          <button
            class="delete-overlay"
            @click.stop="showDeleteConfirm = item.userBookId"
            title="삭제"
          >
            ✕
          </button>
        </div>

        <!-- 카드 정보 -->
        <div class="card-info">
          <!--
            [내서재 고도화 7단계 - 완성 코드: 내서재 표시 제목 우선 적용]
            역할: 사용자별 customTitle이 있으면 공용 도서 제목보다 우선 카드 제목으로 표시한다.
          -->
          <strong class="card-title">{{ displayBookTitle(item) }}</strong>
          <p class="card-author muted">{{ item.author }}</p>
          <!--
            [내서재 고도화 6단계 - 완성 코드: 내서재 별점 표시]
            역할: 사용자별로 저장된 별점을 카드에서 읽기 전용으로 보여준다.
          -->
          <div class="card-rating" :aria-label="ratingText(item.rating)">
            <span class="stars-base">★★★★★</span>
            <span class="stars-fill" :style="{ width: `${ratingFillWidth(item.rating)}%` }">
              ★★★★★
            </span>
          </div>
          <span :class="['badge', badgeClass(item.status)]">
            {{ statusLabel(item.status) }}
          </span>

          <!--
            읽는 중 상태에서는 내 서재 카드에서 현재 페이지, 유효 전체 페이지 수, 진행률을 함께 표시한다.
            effectiveTotalPages가 0 이하이면 진행률 대신 전체 페이지 수 미입력 안내를 유지한다.
          -->
          <div v-if="item.status === 'READING'" class="reading-progress-meta">
            <span>
              {{ item.currentPage ?? 0 }} /
              {{ (item.effectiveTotalPages ?? item.totalPages ?? 0) > 0
                ? item.effectiveTotalPages ?? item.totalPages
                : '-' }}쪽
            </span>
            <span v-if="(item.effectiveTotalPages ?? item.totalPages ?? 0) > 0">
              {{ item.progressRate ?? 0 }}%
            </span>
          </div>
          <button
            v-if="item.status === 'READING'"
            class="btn outline progress-edit-btn"
            @click.stop="openProgressEditModal(item)"
          >
            현재 페이지 수정
          </button>
          
          <!-- 읽는 중: 진행률 바 -->
          <!--
            item.effectiveTotalPages가 0 이하이면 진행률 바 대신 전체 페이지 수 미입력 상태를 표시한다.
            백엔드 4단계에서 progressRate는 0으로 내려오지만, 사용자에게는 0%보다 입력 필요 상태가 더 명확하다.
          -->
          <p v-if="item.status === 'READING' && (item.effectiveTotalPages ?? item.totalPages ?? 0) <= 0" class="progress-missing">
            전체 페이지 수 미입력
          </p>
        
          <div v-else-if="item.status === 'READING'" class="progress-bar-track">
            <div
              class="progress-bar-fill"
              :style="{ width: `${item.progressRate ?? 0}%` }"
            />
          </div>
        </div>
      </article>
    </div>

    <!-- 빈 상태 -->
    <div v-else class="empty-state">
      <p>서재에 담긴 책이 없습니다.</p>
      <router-link to="/book" class="btn primary">첫 도서 추가하기</router-link>
    </div>

    <!--
      내 서재에서 현재까지 읽은 페이지를 수정하는 모달을 추가한다.
      selectedProgressBook에 선택된 서재 항목을 저장하고, currentPageInput으로 현재 페이지를 입력받는다.
      저장 시 백엔드 5단계 PUT /library/{userBookId} 부분 수정 API에 { currentPage }만 전송한다.
    -->
    <div v-if="showProgressEditModal" class="modal-overlay" @click.self="closeProgressEditModal">
      <div class="modal card card-pad">
        <p class="modal-msg">현재까지 읽은 페이지를 입력해 주세요.</p>
        <input
          v-model="currentPageInput"
          type="number"
          min="0"
          class="input"
          placeholder="예: 120"
        />
        <p v-if="currentPageError" class="error">{{ currentPageError }}</p>
        <div class="modal-actions">
          <button class="btn outline" @click="closeProgressEditModal">취소</button>
          <button class="btn primary" @click="submitCurrentPage">저장</button>
        </div>
      </div>
    </div>
    
    <!-- 삭제 확인 모달 -->
    <div
      v-if="showDeleteConfirm"
      class="modal-overlay"
      @click.self="showDeleteConfirm = null"
    >
      <div class="modal card card-pad">
        <p class="modal-msg">서재에서 삭제하시겠습니까?</p>
        <div class="modal-actions">
          <button class="btn outline" @click="showDeleteConfirm = null">취소</button>
          <button class="btn danger" @click="removeBook(showDeleteConfirm)">삭제</button>
        </div>
      </div>
    </div>

  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import api from '../../api/index';

/*
 * 현재 페이지 저장을 위해 updateLibraryBook도 함께 import한다.
 */
import { removeLibraryBook, updateLibraryBook } from '../../api/book';
 

const router = useRouter();
const books = ref([]);
const filter = ref('');
const sort = ref('recent');
const showDeleteConfirm = ref(null);

/*
 * 현재 페이지 수정 모달 상태를 추가한다.
 */
const showProgressEditModal = ref(false);
const selectedProgressBook = ref(null);
const currentPageInput = ref('');
const currentPageError = ref('');

const tabs = [
  { value: '',          label: '전체' },
  { value: 'WISH',      label: '읽고 싶어요' },
  { value: 'READING',   label: '읽는 중' },
  { value: 'COMPLETED', label: '다 읽었어요' },
];

const statusLabel = (s) =>
  ({ WISH: '읽고 싶어요', READING: '읽는 중', COMPLETED: '다 읽었어요' }[s] ?? s);

const badgeClass = (s) =>
  ({ WISH: 'badge-muted', READING: 'badge-soft', COMPLETED: 'badge-success' }[s] ?? 'badge-muted');

/*
 * [내서재 고도화 6단계 - 완성 코드: 내서재 별점 표시 계산]
 * 역할: 백엔드의 1~10 정수 별점 값을 카드의 별 채움 너비와 접근성 문구로 변환한다.
 */
const ratingFillWidth = (rating) => (rating ?? 0) * 10;

const ratingText = (rating) => {
  if (!rating) return '미평가';
  return `${(rating / 2).toFixed(1)}점`;
};

/*
 * [내서재 고도화 7단계 - 완성 코드: 내서재 표시 제목 계산]
 * 역할: 카드와 이미지 대체 텍스트에서 사용자별 표시 제목을 공용 제목보다 우선 사용한다.
 */
const displayBookTitle = (item) => item.customTitle || item.title;

const load = async () => {
  const params = { sort: sort.value };
  if (filter.value) params.status = filter.value;
  const { data } = await api.get('/library', { params });
  books.value = data;
};

const setFilter = (value) => {
  filter.value = value;
  load();
};

const removeBook = async (userBookId) => {
  await removeLibraryBook(userBookId);
  showDeleteConfirm.value = null;
  load();
};

/*
 * 읽는 중 카드에서 현재 페이지 수정 버튼을 누르면 모달을 열고 기존 currentPage를 입력값으로 채운다.
 */
const openProgressEditModal = (item) => {
  selectedProgressBook.value = item;
  currentPageInput.value = String(item.currentPage ?? 0);
  currentPageError.value = '';
  showProgressEditModal.value = true;
};

const closeProgressEditModal = () => {
  showProgressEditModal.value = false;
  selectedProgressBook.value = null;
  currentPageInput.value = '';
  currentPageError.value = '';
};

/*
 * 현재 페이지 입력값은 0 이상의 정수만 허용한다.
 * effectiveTotalPages가 1 이상이면 현재 페이지가 유효 전체 페이지 수를 넘지 않도록 프론트에서도 1차 검증한다.
 * 저장 성공 후 목록을 다시 불러오면 백엔드 progressRate가 반영된 진행률을 볼 수 있다.
 */
const submitCurrentPage = async () => {
  const item = selectedProgressBook.value;
  if (!item) return;

  const parsed = Number(currentPageInput.value);
  const effectiveTotalPages = item.effectiveTotalPages ?? item.totalPages ?? 0;

  if (!Number.isInteger(parsed) || parsed < 0) {
    currentPageError.value = '현재 페이지는 0 이상의 정수만 입력할 수 있습니다.';
    return;
  }
  if (effectiveTotalPages > 0 && parsed > effectiveTotalPages) {
    currentPageError.value = `현재 페이지는 전체 페이지 수(${effectiveTotalPages}쪽)를 초과할 수 없습니다.`;
    return;
  }

  await updateLibraryBook(item.userBookId, { currentPage: parsed });
  closeProgressEditModal();
  await load();
};

onMounted(load);
</script>

<style scoped>
/* ── 툴바 ────────────────────────────────────────────────────────── */
.library-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-md);
}

/* ── 도서 그리드 ─────────────────────────────────────────────────── */
.library-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: var(--space-md);
  margin-top: var(--space-md);
}

/* ── 도서 카드 ───────────────────────────────────────────────────── */
.library-card {
  position: relative;
  cursor: pointer;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  transition: box-shadow 0.15s;
}

.library-card:hover {
  box-shadow: var(--shadow-card);
}

.library-card:hover .delete-overlay {
  opacity: 1;
}

/* ── 커버 ────────────────────────────────────────────────────────── */
.cover-wrap {
  position: relative;
  overflow: hidden;
}

.book-cover {
  display: block;
  width: 100%;
  aspect-ratio: 2 / 3;
  object-fit: cover;
  background: var(--color-muted);
}

/* ── 삭제 오버레이 ───────────────────────────────────────────────── */
.delete-overlay {
  position: absolute;
  top: var(--space-sm);
  right: var(--space-sm);
  opacity: 0;
  transition: opacity 0.15s;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  border: none;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

/* ── 카드 정보 ───────────────────────────────────────────────────── */
.card-info {
  padding: var(--space-sm) var(--space-sm) var(--space-md);
  display: grid;
  gap: 4px;
}

.card-title {
  font-size: 14px;
  line-height: 1.4;
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-author {
  margin: 0;
  font-size: 12px;
}

/*
 * [내서재 고도화 6단계 - 완성 코드: 카드 별점 스타일]
 * 역할: 저장된 사용자별 별점을 작은 읽기 전용 별 표시로 보여준다.
 */
.card-rating {
  position: relative;
  display: inline-block;
  width: max-content;
  line-height: 1;
  font-size: 14px;
  letter-spacing: 0;
}

.stars-base {
  color: #d1d5db;
}

.stars-fill {
  position: absolute;
  inset: 0 auto 0 0;
  overflow: hidden;
  white-space: nowrap;
  color: #f5b301;
  pointer-events: none;
}

/* ── 진행률 바 ───────────────────────────────────────────────────── */
.progress-bar-track {
  height: 3px;
  background: var(--color-muted);
  border-radius: 2px;
  margin-top: 4px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: var(--color-primary);
  border-radius: 2px;
  transition: width 0.3s;
}

/*
 * 진행률 메타 정보와 현재 페이지 수정 버튼 스타일을 추가한다.
 */
.reading-progress-meta {
  display: flex;
  justify-content: space-between;
   gap: 8px;
  font-size: 12px;
  color: var(--color-text-sub);
}

.progress-edit-btn {
  width: 100%;
  min-height: 32px;
  font-size: 12px;
  padding: 4px 8px;
}


/*
 * 전체 페이지 수 미입력 표시용 스타일을 추가한다.
 */
.progress-missing {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--color-text-sub);
}


/* ── 삭제 확인 모달 ──────────────────────────────────────────────── */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.35);
  display: grid;
  place-items: center;
  z-index: 200;
}

.modal {
  width: min(320px, calc(100% - 32px));
}

.modal-msg {
  margin: 0 0 var(--space-md);
  font-weight: 600;
  font-size: 15px;
}

.modal-actions {
  display: flex;
  gap: var(--space-sm);
  justify-content: flex-end;
}

@media (max-width: 480px) {
  .library-toolbar {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-sm);
  }
}
</style>
