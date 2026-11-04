import { ref } from 'vue'

const toasts = ref([])
let seq = 0

export function pushToast(message, tone = 'ink', detail = '') {
  const id = ++seq
  toasts.value.push({ id, message, tone, detail })
  setTimeout(() => dismiss(id), 3600)
}

export function dismiss(id) {
  toasts.value = toasts.value.filter((t) => t.id !== id)
}

export function useToasts() {
  return toasts
}
