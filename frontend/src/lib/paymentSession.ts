// Copyright (c) 2026 Rain的Java大神之路
const CURRENT_MERCHANT_ORDER = 'payment-demo:current-merchant-order'
const CURRENT_PAYMENT_ORDER = 'payment-demo:current-payment-order'
const PAYMENT_KEY_PREFIX = 'payment-demo:idempotency:'
const REFUND_KEY_PREFIX = 'payment-demo:refund-idempotency:'

function createUuid(): string {
  return crypto.randomUUID()
}

function createMerchantOrderNo(): string {
  return `DEMO-${Date.now()}-${createUuid().replaceAll('-', '').slice(0, 10).toUpperCase()}`
}

export function getOrCreateMerchantOrderNo(): string {
  const existing = sessionStorage.getItem(CURRENT_MERCHANT_ORDER)
  if (existing) return existing
  const created = createMerchantOrderNo()
  sessionStorage.setItem(CURRENT_MERCHANT_ORDER, created)
  return created
}

export function resetMerchantOrderNo(previous: string): string {
  sessionStorage.removeItem(`${PAYMENT_KEY_PREFIX}${previous}`)
  const created = createMerchantOrderNo()
  sessionStorage.setItem(CURRENT_MERCHANT_ORDER, created)
  return created
}

export function getPaymentIdempotencyKey(merchantOrderNo: string): string {
  const storageKey = `${PAYMENT_KEY_PREFIX}${merchantOrderNo}`
  const existing = sessionStorage.getItem(storageKey)
  if (existing) return existing
  const created = createUuid()
  sessionStorage.setItem(storageKey, created)
  return created
}

export function getRefundIdempotencyKey(orderNo: string, amountFen: string): string {
  const storageKey = `${REFUND_KEY_PREFIX}${orderNo}:${amountFen}`
  const existing = sessionStorage.getItem(storageKey)
  if (existing) return existing
  const created = createUuid()
  sessionStorage.setItem(storageKey, created)
  return created
}

export function clearRefundIdempotencyKey(orderNo: string, amountFen: string): void {
  sessionStorage.removeItem(`${REFUND_KEY_PREFIX}${orderNo}:${amountFen}`)
}

export function rememberPaymentOrder(orderNo: string): void {
  sessionStorage.setItem(CURRENT_PAYMENT_ORDER, orderNo)
}

export function getRememberedPaymentOrder(): string | null {
  return sessionStorage.getItem(CURRENT_PAYMENT_ORDER)
}

export function clearPaymentOrder(): void {
  sessionStorage.removeItem(CURRENT_PAYMENT_ORDER)
}
