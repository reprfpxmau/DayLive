<script setup>
import { dismiss, useToasts } from '../composables/toast'

const toasts = useToasts()
</script>

<template>
  <div class="toast-stack" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="t in toasts" :key="t.id" class="toast" :data-tone="t.tone">
        <span class="seal">告</span>
        <div class="toast-body">
          <p class="toast-msg">{{ t.message }}</p>
          <p v-if="t.detail" class="toast-detail">{{ t.detail }}</p>
        </div>
        <button class="toast-x" aria-label="关闭提示" @click="dismiss(t.id)">×</button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toast-stack {
  position: fixed;
  right: 26px;
  bottom: 26px;
  z-index: 1200;
  display: flex;
  flex-direction: column;
  gap: 10px;
  pointer-events: none;
  max-width: 360px;
}

.toast {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 13px 14px;
  background: var(--card-raised);
  border: 1px solid var(--rule-strong);
  border-left: 3px solid var(--ink);
  box-shadow: var(--shadow-float);
  pointer-events: auto;
}

.toast[data-tone='red'] {
  border-left-color: var(--vermilion);
}
.toast[data-tone='olive'] {
  border-left-color: var(--olive);
}

.seal {
  flex: none;
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-size: 12px;
  color: var(--vermilion);
  border: 1px solid var(--vermilion);
  transform: rotate(-3deg);
}

.toast-msg {
  font-size: 12.5px;
  line-height: 1.55;
  font-weight: 500;
}

.toast-detail {
  margin-top: 3px;
  font-family: var(--font-mono);
  font-size: 10.5px;
  color: var(--muted);
  line-height: 1.5;
}

.toast-x {
  border: 0;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  padding: 2px 4px;
}
.toast-x:hover {
  color: var(--ink);
}

.toast-body {
  flex: 1;
}

.toast-enter-active {
  transition: transform 0.3s cubic-bezier(0.22, 0.8, 0.24, 1), opacity 0.3s ease;
}
.toast-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(0.98);
}
</style>
