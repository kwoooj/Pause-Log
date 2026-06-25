<template>
  <div class="password-input-wrap">
    <input
      :id="id"
      :value="modelValue"
      class="input password-input"
      :class="{ 'is-error': hasError }"
      :type="visible ? 'text' : 'password'"
      :placeholder="placeholder"
      :autocomplete="autocomplete"
      @input="handleInput"
      @blur="emit('blur', $event)"
      @keyup.enter="emit('enter', $event)"
    />
    <button
      type="button"
      class="password-eye-btn"
      :aria-label="visible ? '비밀번호 숨기기' : '비밀번호 보기'"
      :title="visible ? '비밀번호 숨기기' : '비밀번호 보기'"
      @click="visible = !visible"
    >
      <svg
        v-if="visible"
        xmlns="http://www.w3.org/2000/svg"
        width="18"
        height="18"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
        <circle cx="12" cy="12" r="3" />
      </svg>
      <svg
        v-else
        xmlns="http://www.w3.org/2000/svg"
        width="18"
        height="18"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" />
        <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" />
        <path d="M14.12 14.12A3 3 0 0 1 9.88 9.88" />
        <line x1="1" y1="1" x2="23" y2="23" />
      </svg>
    </button>
  </div>
</template>

<script setup>
import { ref } from 'vue';

defineProps({
  id: { type: String, default: '' },
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '' },
  autocomplete: { type: String, default: 'current-password' },
  hasError: { type: Boolean, default: false },
});

const emit = defineEmits(['update:modelValue', 'blur', 'input', 'enter']);
const visible = ref(false);

const handleInput = (event) => {
  emit('update:modelValue', event.target.value);
  emit('input', event);
};
</script>

<style scoped>
.password-input-wrap {
  position: relative;
}

.password-input {
  padding-right: 44px;
}

.password-eye-btn {
  position: absolute;
  top: 50%;
  right: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--color-text-sub);
  transform: translateY(-50%);
  transition: color var(--transition-base), background var(--transition-base);
}

.password-eye-btn:hover,
.password-eye-btn:focus-visible {
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
  outline: none;
}
</style>
