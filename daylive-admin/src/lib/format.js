export function formatNumber(n) {
  if (n === null || n === undefined) return '—'
  return new Intl.NumberFormat('zh-CN').format(n)
}

export function formatCompact(n) {
  if (n === null || n === undefined) return '—'
  if (n >= 100000000) return (n / 100000000).toFixed(1) + '亿'
  if (n >= 10000) return (n / 10000).toFixed(1) + 'w'
  return formatNumber(n)
}

export function formatCurrency(n) {
  if (n === null || n === undefined) return '—'
  return '¥' + new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(n)
}

export function formatPercent(n, digits = 1) {
  const sign = n > 0 ? '+' : ''
  return `${sign}${n.toFixed(digits)}%`
}

export function timeOnly(value) {
  if (!value) return '—'
  return String(value).split(' ')[1] || value
}

export function dateOnly(value) {
  if (!value) return '—'
  return String(value).split(' ')[0] || value
}

export function maskOpenid(value) {
  return value || '—'
}
