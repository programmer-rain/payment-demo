// Copyright (c) 2026 Rain的Java大神之路
import { onUnmounted, ref, watch, type Ref } from 'vue'
import type { PaymentDetails, PaymentStatus } from '../api/contracts'
import { getPaymentDetails } from '../api/payments'
import { isApiError } from '../api/http'
import { isTerminalStatus } from '../lib/paymentState'

interface PaymentStatusOptions {
  orderNo: Ref<string | null>
  status: Ref<PaymentStatus | null>
  onDetails: (details: PaymentDetails) => void
  maxDurationMs?: number
  initialDelayMs?: number
  maxDelayMs?: number
}

export function usePaymentStatus(options: PaymentStatusOptions) {
  const maxDurationMs = options.maxDurationMs ?? 90_000
  const initialDelayMs = options.initialDelayMs ?? 800
  const maxDelayMs = options.maxDelayMs ?? 8_000
  const polling = ref(false)
  const timedOut = ref(false)
  const pollError = ref('')
  const lastCheckedAt = ref<Date | null>(null)

  let timer: ReturnType<typeof setTimeout> | null = null
  let controller: AbortController | null = null
  let running = false
  let disposed = false
  let startedAt = 0
  let attempt = 0
  let requestSequence = 0

  function clearTimer(): void {
    if (timer !== null) clearTimeout(timer)
    timer = null
  }

  function cancelInflight(): void {
    requestSequence += 1
    controller?.abort()
    controller = null
    clearTimer()
  }

  function stop(): void {
    running = false
    polling.value = false
    cancelInflight()
  }

  function nextDelay(): number {
    const exponential = Math.min(maxDelayMs, initialDelayMs * 2 ** attempt)
    const jitter = 0.75 + Math.random() * 0.5
    attempt += 1
    return Math.round(exponential * jitter)
  }

  async function tick(): Promise<void> {
    if (!running || disposed) return
    const orderNo = options.orderNo.value
    const status = options.status.value
    if (!orderNo || !status || isTerminalStatus(status)) {
      stop()
      return
    }
    if (Date.now() - startedAt >= maxDurationMs) {
      stop()
      timedOut.value = true
      return
    }

    clearTimer()
    controller?.abort()
    const currentController = new AbortController()
    controller = currentController
    const sequence = ++requestSequence
    try {
      const details = await getPaymentDetails(orderNo, currentController.signal)
      if (!running || disposed || sequence !== requestSequence || options.orderNo.value !== orderNo) return
      lastCheckedAt.value = new Date()
      pollError.value = ''
      options.onDetails(details)
    } catch (reason) {
      if (!running || disposed || sequence !== requestSequence) return
      if (isApiError(reason) && reason.code === 'REQUEST_CANCELLED') return
      pollError.value = isApiError(reason) ? reason.message : '轮询请求未完成，将继续确认。'
    } finally {
      if (controller === currentController) controller = null
    }

    if (!running || disposed || sequence !== requestSequence) return
    if (options.status.value && isTerminalStatus(options.status.value)) {
      stop()
      return
    }
    timer = setTimeout(() => void tick(), nextDelay())
  }

  function start(): void {
    if (disposed || running || !options.orderNo.value || !options.status.value) return
    if (isTerminalStatus(options.status.value)) return
    cancelInflight()
    running = true
    polling.value = true
    timedOut.value = false
    pollError.value = ''
    startedAt = Date.now()
    attempt = 0
    timer = setTimeout(() => void tick(), 0)
  }

  function restart(): void {
    stop()
    start()
  }

  function handleVisibilityChange(): void {
    if (document.visibilityState !== 'visible' || !running) return
    cancelInflight()
    void tick()
  }

  watch(options.orderNo, () => {
    stop()
    timedOut.value = false
    pollError.value = ''
    lastCheckedAt.value = null
    start()
  })

  watch(options.status, (status) => {
    if (status && isTerminalStatus(status)) {
      stop()
    } else if (status && options.orderNo.value && !running) {
      start()
    }
  })

  document.addEventListener('visibilitychange', handleVisibilityChange)
  start()

  onUnmounted(() => {
    disposed = true
    document.removeEventListener('visibilitychange', handleVisibilityChange)
    stop()
  })

  return {
    polling,
    timedOut,
    pollError,
    lastCheckedAt,
    restart,
    stop,
  }
}
