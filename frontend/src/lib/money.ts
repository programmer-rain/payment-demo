// Copyright (c) 2026 Rain的Java大神之路
export function parseFen(value: string): bigint {
  if (!/^-?\d+$/.test(value.trim())) {
    throw new Error('金额必须是整数分字符串')
  }
  return BigInt(value.trim())
}

export function formatFen(value: string | bigint): string {
  const fen = typeof value === 'bigint' ? value : parseFen(value)
  const negative = fen < 0n
  const absolute = negative ? -fen : fen
  const yuan = (absolute / 100n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  const fraction = (absolute % 100n).toString().padStart(2, '0')
  return `${negative ? '-' : ''}${yuan}.${fraction}`
}

export function multiplyFen(priceFen: string, quantity: number): string {
  if (!Number.isSafeInteger(quantity) || quantity <= 0) {
    throw new Error('数量必须是正整数')
  }
  return (parseFen(priceFen) * BigInt(quantity)).toString()
}

export function yuanToFen(value: string): string {
  const normalized = value.trim()
  const match = /^(\d+)(?:\.(\d{1,2}))?$/.exec(normalized)
  if (!match) {
    throw new Error('请输入非负金额，最多保留两位小数')
  }
  const yuan = BigInt(match[1])
  const fraction = BigInt((match[2] ?? '').padEnd(2, '0') || '0')
  return (yuan * 100n + fraction).toString()
}

export function subtractFen(left: string, right: string): string {
  return (parseFen(left) - parseFen(right)).toString()
}
