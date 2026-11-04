<script setup>
import { onBeforeUnmount, watch } from 'vue'
import Icon from './Icon.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  eyebrow: { type: String, default: '' },
  title: { type: String, default: '' },
  width: { type: String, default: '520px' }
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
      <div v-if="modelValue" class="drawer-overlay" @click="close"></div>
    </Transition>
    <Transition name="slide">
      <aside v-if="modelValue" class="drawer" :style="{ width }" role="dialog" aria-modal="true">
        <header class="drawer-head">
          <div>
            <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
            <h2 class="drawer-title">{{ title }}</h2>
          </div>
          <div class="drawer-tools">
            <slot name="actions" />
            <button class="drawer-close" type="button" aria-label="关闭" @click="close">
              <Icon name="close" :size="16" />
            </button>
          </div>
        </header>
        <div class="drawer-body scroll-thin">
          <slot />
        </div>
        <footer v-if="$slots.footer" class="drawer-foot">
          <slot name="footer" />
        </footer>
      </aside>
    </Transition>
  </Teleport>
</template>

<style scoped>
.drawer-overlay {
  position: fixed;
  inset: 0;
  background: rgba(20, 18, 15, 0.42);
  backdrop-filter: blur(2px);
  z-index: 1000;
}

.drawer {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  max-width: 96vw;
  z-index: 1001;
  display: flex;
  flex-direction: column;
  background: var(--paper);
  border-left: 1px solid var(--rule-strong);
  box-shadow: -30px 0 80px -40px rgba(0, 0, 0, 0.65);
}

.drawer::before {
  content: '';
  position: absolute;
  inset: 0 0 auto 0;
  height: 3px;
  background: var(--vermilion);
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 26px 28px 18px;
  border-bottom: 1px solid var(--rule-strong);
}

.drawer-title {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 500;
  letter-spacing: -0.02em;
  margin-top: 6px;
  line-height: 1.15;
}

.drawer-tools {
  display: flex;
  align-items: center;
  gap: 10px;
}

.drawer-close {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid var(--rule);
  background: transparent;
  cursor: pointer;
  transition: all 0.18s ease;
}

.drawer-close:hover {
  background: var(--ink);
  color: var(--paper);
  border-color: var(--ink);
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 24px 28px 32px;
}

.drawer-foot {
  padding: 16px 28px 20px;
  border-top: 1px solid var(--rule-strong);
  background: var(--card);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: transform 0.36s cubic-bezier(0.22, 0.8, 0.24, 1);
}
.slide-enter-from,
.slide-leave-to {
  transform: translateX(102%);
}
</style>
