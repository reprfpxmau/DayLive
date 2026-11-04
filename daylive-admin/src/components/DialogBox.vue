<script setup>
import { onBeforeUnmount, watch } from 'vue'
import Icon from './Icon.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  eyebrow: { type: String, default: '' },
  title: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue'])

function close() {
  emit('update:modelValue', false)
}

function onKey(e) {
  if (e.key === 'Escape') close()
}

watch(
  () => props.modelValue,
  (open) => {
    document.body.style.overflow = open ? 'hidden' : ''
    if (open) window.addEventListener('keydown', onKey)
    else window.removeEventListener('keydown', onKey)
  }
)

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', onKey)
})
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="modelValue" class="dlg-overlay" @click="close"></div>
    </Transition>
    <Transition name="pop">
      <div v-if="modelValue" class="dlg" role="dialog" aria-modal="true">
        <div class="dlg-head">
          <div>
            <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
            <h2 class="dlg-title">{{ title }}</h2>
          </div>
          <button class="dlg-close" type="button" aria-label="关闭" @click="close">
            <Icon name="close" :size="15" />
          </button>
        </div>
        <div class="dlg-body">
          <slot />
        </div>
        <div v-if="$slots.footer" class="dlg-foot">
          <slot name="footer" />
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.dlg-overlay {
  position: fixed;
  inset: 0;
  background: rgba(20, 18, 15, 0.45);
  backdrop-filter: blur(2px);
  z-index: 1100;
}

.dlg {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: min(460px, 94vw);
  z-index: 1101;
  background: var(--card);
  border: 1px solid var(--rule-strong);
  box-shadow: var(--shadow-float);
  border-top: 3px solid var(--vermilion);
}

.dlg-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 24px 14px;
}

.dlg-title {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 500;
  letter-spacing: -0.02em;
  margin-top: 5px;
}

.dlg-close {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 1px solid var(--rule);
  background: transparent;
  cursor: pointer;
}

.dlg-close:hover {
  background: var(--ink);
  color: var(--paper);
}

.dlg-body {
  padding: 8px 24px 20px;
}

.dlg-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 14px 24px 20px;
  border-top: 1px solid var(--rule);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.22s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.pop-enter-active,
.pop-leave-active {
  transition: opacity 0.22s ease, transform 0.22s cubic-bezier(0.22, 0.8, 0.24, 1);
}
.pop-enter-from,
.pop-leave-to {
  opacity: 0;
  transform: translate(-50%, -48%) scale(0.97);
}
</style>
