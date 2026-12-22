// Copyright (c) 2026 Rain的Java大神之路
import type { PaymentStatus } from '../api/contracts'

export const paymentTransitions: Readonly<Record<PaymentStatus, readonly PaymentStatus[]>> = {
  CREATED: ['PAYING', 'PROCESSING', 'SUCCESS', 'FAILED', 'CLOSED'],
  PAYING: ['PROCESSING', 'SUCCESS', 'FAILED', 'CLOSED'],
  PROCESSING: ['SUCCESS', 'FAILED', 'CLOSED'],
  SUCCESS: ['REFUNDING', 'REFUNDED'],
  FAILED: [],
  CLOSED: [],
  REFUNDING: ['SUCCESS', 'REFUNDED'],
  REFUNDED: [],
}

export const terminalStatuses: readonly PaymentStatus[] = ['SUCCESS', 'FAILED', 'CLOSED', 'REFUNDED']

export function canTransition(from: PaymentStatus, to: PaymentStatus): boolean {
  return from === to || paymentTransitions[from].includes(to)
}

export function isTerminalStatus(status: PaymentStatus): boolean {
  return terminalStatuses.includes(status)
}

export const statusLabels: Readonly<Record<PaymentStatus, string>> = {
  CREATED: '已创建',
  PAYING: '待支付',
  PROCESSING: '处理中',
  SUCCESS: '支付成功',
  FAILED: '支付失败',
  CLOSED: '已关单',
  REFUNDING: '退款中',
  REFUNDED: '已退款',
}

export const statusDescriptions: Readonly<Record<PaymentStatus, string>> = {
  CREATED: '支付单已创建，尚未向渠道发起支付。',
  PAYING: '预支付已完成，等待渠道结果或执行下一步演示。',
  PROCESSING: '渠道结果尚未最终确认，请通过查单和回调继续确认。',
  SUCCESS: '服务端已确认支付成功，后续可演示退款与对账。',
  FAILED: '服务端已明确返回失败，不是由前端超时推断。',
  CLOSED: '订单已安全关闭，未完成的支付不会继续推进。',
  REFUNDING: '退款请求已受理，等待最终退款结果。',
  REFUNDED: '服务端已确认退款完成。',
}
