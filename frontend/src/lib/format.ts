// Copyright (c) 2026 Rain的Java大神之路
export function formatTime(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).format(date)
}

export function directionLabel(direction: string): string {
  if (direction === 'DEBIT') return '借方'
  if (direction === 'CREDIT') return '贷方'
  return direction
}
