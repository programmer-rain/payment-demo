// Copyright (c) 2026 Rain的Java大神之路
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import {
  closePayment,
  createPayment,
  executeDemoChannel,
  getChannels,
  getPaymentDetails,
  getProducts,
  prepay,
  queryPayment,
  reconcile,
  refundPayment,
} from '../api/payments'
import type {
  DemoScenario,
  PaymentChannel,
  PaymentDetails,
  PaymentView,
  Product,
  ReconcileResult,
} from '../api/contracts'
import { isApiError } from '../api/http'
import { canTransition, isTerminalStatus } from '../lib/paymentState'
import { multiplyFen, subtractFen } from '../lib/money'
import {
  clearPaymentOrder,
  clearRefundIdempotencyKey,
  getOrCreateMerchantOrderNo,
  getPaymentIdempotencyKey,
  getRefundIdempotencyKey,
  getRememberedPaymentOrder,
  rememberPaymentOrder,
  resetMerchantOrderNo,
} from '../lib/paymentSession'

interface StatusRecord {
  status: PaymentView['status']
  version: number
  at: string
}

type ActionName = 'details' | 'query' | 'close' | 'refund' | 'reconcile'

let submission: Promise<void> | null = null

function readableError(error: unknown): string {
  if (isApiError(error)) return error.message
  return error instanceof Error ? error.message : '操作未完成，请稍后重试。'
}

export const usePaymentStore = defineStore('payment', () => {
  const products = ref<Product[]>([])
  const channels = ref<PaymentChannel[]>([])
  const catalogLoading = ref(false)
  const catalogError = ref('')
  const selectedProductCode = ref('')
  const channelCode = ref('')
  const quantity = ref(1)
  const userId = ref('demo-user')
  const merchantOrderNo = ref(getOrCreateMerchantOrderNo())
  const scenario = ref<DemoScenario>('SUCCESS')
  const payment = ref<PaymentView | null>(null)
  const details = ref<PaymentDetails | null>(null)
  const statusHistory = ref<StatusRecord[]>([])
  const submitting = ref(false)
  const action = ref<ActionName | null>(null)
  const error = ref('')
  const errorCode = ref('')
  const notice = ref('')
  const reconcileResult = ref<ReconcileResult | null>(null)

  const selectedProduct = computed(() => products.value.find((item) => item.code === selectedProductCode.value) ?? null)
  const selectedChannel = computed(() => channels.value.find((item) => item.code === channelCode.value) ?? null)
  const estimatedAmountFen = computed(() => {
    if (!selectedProduct.value) return '0'
    return multiplyFen(selectedProduct.value.priceFen, quantity.value)
  })
  const remainingRefundFen = computed(() => {
    if (!payment.value) return '0'
    return subtractFen(payment.value.amountFen, payment.value.refundedAmountFen)
  })
  const canSubmit = computed(() => Boolean(
    selectedProduct.value
    && selectedChannel.value?.enabled
    && userId.value.trim()
    && merchantOrderNo.value
    && Number.isInteger(quantity.value)
    && quantity.value > 0
    && !submitting.value,
  ))

  function setError(reason: unknown): void {
    error.value = readableError(reason)
    errorCode.value = isApiError(reason) ? reason.code : 'UNKNOWN_ERROR'
  }

  function applyPayment(incoming: PaymentView): boolean {
    const current = payment.value
    if (current && current.orderNo !== incoming.orderNo) return false
    if (current && incoming.version < current.version) return false
    if (current && !canTransition(current.status, incoming.status)) return false

    payment.value = { ...incoming }
    rememberPaymentOrder(incoming.orderNo)
    const last = statusHistory.value.at(-1)
    if (!last || last.status !== incoming.status) {
      statusHistory.value.push({
        status: incoming.status,
        version: incoming.version,
        at: incoming.updatedAt,
      })
    } else if (incoming.version >= last.version) {
      statusHistory.value[statusHistory.value.length - 1] = {
        status: incoming.status,
        version: incoming.version,
        at: incoming.updatedAt,
      }
    }
    return true
  }

  function applyDetails(incoming: PaymentDetails): boolean {
    if (!applyPayment(incoming.payment)) return false
    details.value = incoming
    return true
  }

  async function loadCatalog(): Promise<void> {
    catalogLoading.value = true
    catalogError.value = ''
    try {
      const [productList, channelList] = await Promise.all([getProducts(), getChannels()])
      products.value = productList
      channels.value = channelList
      if (!productList.some((item) => item.code === selectedProductCode.value)) {
        selectedProductCode.value = productList[0]?.code ?? ''
      }
      if (!channelList.some((item) => item.code === channelCode.value && item.enabled)) {
        channelCode.value = (channelList.find((item) => item.enabled && item.kind === 'MOCK')
          ?? channelList.find((item) => item.enabled))?.code ?? ''
      }
    } catch (reason) {
      catalogError.value = readableError(reason)
    } finally {
      catalogLoading.value = false
    }
  }

  function submitPayment(): Promise<void> {
    if (submission) return submission
    if (!canSubmit.value || !selectedProduct.value || !selectedChannel.value) return Promise.resolve()

    submitting.value = true
    error.value = ''
    errorCode.value = ''
    notice.value = '正在创建支付单，同一订单会复用幂等键。'
    const input = {
      merchantOrderNo: merchantOrderNo.value,
      userId: userId.value.trim(),
      productCode: selectedProduct.value.code,
      quantity: quantity.value,
      channel: selectedChannel.value.code,
    }
    const channelKind = selectedChannel.value.kind
    const selectedScenario = scenario.value
    const idempotencyKey = getPaymentIdempotencyKey(input.merchantOrderNo)

    submission = (async () => {
      const created = await createPayment(input, idempotencyKey)
      applyPayment(created)
      notice.value = '支付单已创建，金额以服务端返回为准，正在预支付。'

      const prepaid = await prepay(created.orderNo)
      applyPayment(prepaid)

      if (channelKind === 'MOCK') {
        notice.value = '预支付完成，正在执行所选渠道故障场景。'
        const executed = await executeDemoChannel(created.orderNo, selectedScenario)
        applyPayment(executed)
        notice.value = isTerminalStatus(executed.status)
          ? '本次演示已到达终态，可继续观察账务与事件。'
          : '渠道场景已执行，当前不是终态，请通过查单确认最终结果。'
      } else {
        notice.value = '余额渠道已预支付，正在主动查单；故障场景请使用 Mock 渠道演示。'
        const queried = await queryPayment(created.orderNo)
        applyPayment(queried)
      }
    })().catch((reason: unknown) => {
      setError(reason)
      notice.value = payment.value
        ? '请求中断不能直接判定支付失败，请主动查单；重试会复用原幂等键。'
        : '订单尚未在页面确认，可安全重试，系统会复用同一幂等键。'
    }).finally(() => {
      submitting.value = false
      submission = null
    })
    return submission
  }

  async function restoreSession(): Promise<void> {
    const orderNo = getRememberedPaymentOrder()
    if (!orderNo) return
    try {
      const restored = await getPaymentDetails(orderNo)
      applyDetails(restored)
      notice.value = '已恢复刷新前的支付会话，并同步服务端详情。'
    } catch (reason) {
      setError(reason)
      notice.value = '暂未恢复原支付详情，可使用原商户订单号重试，幂等键仍会复用。'
    }
  }

  async function refreshDetails(): Promise<void> {
    if (!payment.value || action.value) return
    action.value = 'details'
    error.value = ''
    try {
      applyDetails(await getPaymentDetails(payment.value.orderNo))
      notice.value = '已同步支付、事件、回调与账本详情。'
    } catch (reason) {
      setError(reason)
    } finally {
      action.value = null
    }
  }

  async function activeQuery(): Promise<void> {
    if (!payment.value || action.value) return
    action.value = 'query'
    error.value = ''
    try {
      const queried = await queryPayment(payment.value.orderNo)
      applyPayment(queried)
      applyDetails(await getPaymentDetails(payment.value.orderNo))
      notice.value = '查单完成：以服务端支付状态为准，不以页面等待时长推断结果。'
    } catch (reason) {
      setError(reason)
      notice.value = '本次查单未完成，不代表支付失败，请稍后重试。'
    } finally {
      action.value = null
    }
  }

  async function safeClose(): Promise<void> {
    if (!payment.value || action.value) return
    action.value = 'close'
    error.value = ''
    try {
      applyPayment(await closePayment(payment.value.orderNo))
      applyDetails(await getPaymentDetails(payment.value.orderNo))
      notice.value = '关单请求已完成，服务端会校验当前状态，已成功订单不会被误关。'
    } catch (reason) {
      setError(reason)
    } finally {
      action.value = null
    }
  }

  async function refund(amountFen: string): Promise<void> {
    if (!payment.value || action.value) return
    const orderNo = payment.value.orderNo
    const idempotencyKey = getRefundIdempotencyKey(orderNo, amountFen)
    action.value = 'refund'
    error.value = ''
    try {
      applyPayment(await refundPayment(orderNo, amountFen, idempotencyKey))
      clearRefundIdempotencyKey(orderNo, amountFen)
      applyDetails(await getPaymentDetails(orderNo))
      notice.value = '退款请求已提交，退款与支付使用独立幂等键。'
    } catch (reason) {
      setError(reason)
      notice.value = '退款结果未确认，重试将复用本次退款幂等键。'
    } finally {
      action.value = null
    }
  }

  async function runReconcile(): Promise<void> {
    if (action.value) return
    action.value = 'reconcile'
    error.value = ''
    try {
      reconcileResult.value = await reconcile()
      notice.value = '对账完成：差异仅作展示，不由前端修改支付状态。'
    } catch (reason) {
      setError(reason)
    } finally {
      action.value = null
    }
  }

  function startNewOrder(): void {
    merchantOrderNo.value = resetMerchantOrderNo(merchantOrderNo.value)
    clearPaymentOrder()
    payment.value = null
    details.value = null
    statusHistory.value = []
    scenario.value = 'SUCCESS'
    error.value = ''
    errorCode.value = ''
    notice.value = '已生成新商户订单号，下一笔支付将使用新的幂等键。'
  }

  return {
    products,
    channels,
    catalogLoading,
    catalogError,
    selectedProductCode,
    channelCode,
    quantity,
    userId,
    merchantOrderNo,
    scenario,
    payment,
    details,
    statusHistory,
    submitting,
    action,
    error,
    errorCode,
    notice,
    reconcileResult,
    selectedProduct,
    selectedChannel,
    estimatedAmountFen,
    remainingRefundFen,
    canSubmit,
    loadCatalog,
    submitPayment,
    restoreSession,
    refreshDetails,
    activeQuery,
    safeClose,
    refund,
    runReconcile,
    startNewOrder,
    applyPayment,
    applyDetails,
  }
})
