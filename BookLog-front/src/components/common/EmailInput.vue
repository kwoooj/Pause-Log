<template>
  <div class="email-input-wrap">
    <div class="email-row">

      <!-- 왼쪽: 로컬파트 래퍼 -->
      <div class="email-half">
        <input
          v-model="localPart"
          class="side-input"
          :class="{ 'is-error': hasError }"
          placeholder="이메일 아이디"
          autocomplete="off"
          @input="buildEmail"
          @blur="emit('blur')"
        />
      </div>

      <span class="at-sign">@</span>

      <!-- 오른쪽: 도메인 콤보박스 래퍼 -->
      <div class="email-half domain-combo" ref="comboRef">
        <div class="side-input domain-input-wrap" :class="{ 'is-error': hasError }">
          <input
            v-model="domainText"
            class="domain-text"
            placeholder="도메인 선택 또는 입력"
            autocomplete="off"
            @input="buildEmail"
            @blur="onDomainBlur"
            @focus="openDropdown"
          />
          <button
            type="button"
            class="toggle-btn"
            tabindex="-1"
            @mousedown.prevent="toggleDropdown"
          >
            <svg
              :class="{ rotated: isOpen }"
              xmlns="http://www.w3.org/2000/svg"
              width="14"
              height="14"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <polyline points="6 9 12 15 18 9" />
            </svg>
          </button>
        </div>

        <ul v-if="isOpen" class="domain-list">
          <li
            v-for="d in DOMAINS"
            :key="d"
            class="domain-item"
            :class="{ active: domainText === d }"
            @mousedown.prevent="selectDomain(d)"
          >
            {{ d }}
          </li>
        </ul>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue';

const props = defineProps({
  modelValue: { type: String, default: '' },
  hasError:   { type: Boolean, default: false },
});
const emit = defineEmits(['update:modelValue', 'blur']);

const DOMAINS = [
  'naver.com',
  'daum.net',
  'hanmail.net',
  'gmail.com',
  'kakao.com',
  'nate.com',
  'outlook.com',
  'hotmail.com',
  'icloud.com',
];

const localPart  = ref('');
const domainText = ref('');
const isOpen     = ref(false);
const comboRef   = ref(null);

watch(
  () => props.modelValue,
  (val) => {
    if (!val) { localPart.value = ''; domainText.value = ''; return; }
    const at = val.indexOf('@');
    if (at === -1) { localPart.value = val; return; }
    localPart.value  = val.slice(0, at);
    domainText.value = val.slice(at + 1);
  },
  { immediate: true },
);

function buildEmail() {
  const valid = localPart.value && domainText.value;
  emit('update:modelValue', valid ? `${localPart.value}@${domainText.value}` : '');
}

function openDropdown()   { isOpen.value = true; }
function closeDropdown()  { isOpen.value = false; }
function toggleDropdown() { isOpen.value = !isOpen.value; }

function selectDomain(d) {
  domainText.value = d;
  closeDropdown();
  buildEmail();
}

function onDomainBlur() {
  setTimeout(closeDropdown, 120);
  emit('blur');
}

function onClickOutside(e) {
  if (comboRef.value && !comboRef.value.contains(e.target)) closeDropdown();
}
onMounted(() => document.addEventListener('mousedown', onClickOutside));
onBeforeUnmount(() => document.removeEventListener('mousedown', onClickOutside));
</script>

<style scoped>
.email-input-wrap {
  width: 100%;
}

.email-row {
  display: flex;
  align-items: stretch;
  gap: 6px;
}

/* 양쪽을 동일한 div 래퍼로 감싸 완전 균등 너비 */
.email-half {
  flex: 1 1 0;
  min-width: 0;
}

.at-sign {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  font-size: 15px;
  color: var(--color-text-sub);
}

/* ── 공통 입력 박스 스타일 (.input 클래스와 동일하게) ───────── */
.side-input {
  display: block;
  width: 100%;
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-md);
  background: #fff;
  padding: 11px 14px;
  font: inherit;
  color: var(--color-text-main);
  outline: none;
  transition: border-color var(--transition-base, 0.18s ease), box-shadow var(--transition-base, 0.18s ease);
  box-sizing: border-box;
}

.side-input:focus,
.side-input:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px var(--color-primary-soft);
}

.side-input.is-error {
  border-color: var(--color-danger);
}

.side-input::placeholder {
  color: var(--color-text-disabled);
}

/* ── 도메인 콤보: side-input을 flex 컨테이너로 확장 ─────────── */
.domain-input-wrap {
  display: flex;
  align-items: center;
  padding: 0;          /* 패딩은 내부 input에서 처리 */
  overflow: hidden;
}

.domain-text {
  flex: 1 1 0;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  padding: 11px 4px 11px 14px;
  font: inherit;
  color: var(--color-text-main);
}

.domain-text::placeholder {
  color: var(--color-text-disabled);
}

.toggle-btn {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  align-self: stretch;
  border: none;
  background: transparent;
  cursor: pointer;
  color: var(--color-text-sub);
  padding: 0;
  transition: color 0.15s;
}

.toggle-btn:hover {
  color: var(--color-primary);
}

.toggle-btn svg {
  transition: transform 0.18s;
}

.toggle-btn svg.rotated {
  transform: rotate(180deg);
}

/* ── 드롭다운 ──────────────────────────────────────────────── */
.domain-combo {
  position: relative;
}

.domain-list {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  background: var(--color-surface);
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  list-style: none;
  margin: 0;
  padding: 4px 0;
  z-index: 100;
  max-height: 240px;
  overflow-y: auto;
}

.domain-item {
  padding: 9px 14px;
  font-size: 14px;
  cursor: pointer;
  color: var(--color-text-main);
  transition: background 0.1s;
}

.domain-item:hover,
.domain-item.active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}
</style>
