// Copyright (c) 2026 Rain的Java大神之路
import { describe, expect, it } from 'vitest'
import { canTransition, isTerminalStatus, paymentTransitions } from './paymentState'
import type { PaymentStatus } from '../api/contracts'

describe('支付状态机', () => {
  it('允许正常支付主链路并保留同状态刷新', () => {
    expect(canTransition('CREATED', 'PAYING')).toBe(true)
    expect(canTransition('PAYING', 'PROCESSING')).toBe(true)
    expect(canTransition('PROCESSING', 'SUCCESS')).toBe(true)
    expect(canTransition('SUCCESS', 'SUCCESS')).toBe(true)
  })

  it('拒绝旧支付状态覆盖成功终态', () => {
    expect(canTransition('SUCCESS', 'PROCESSING')).toBe(false)
    expect(canTransition('SUCCESS', 'PAYING')).toBe(false)
    expect(canTransition('REFUNDED', 'SUCCESS')).toBe(false)
  })

  it('支持退款链路及退款未完成后回到支付成功', () => {
    expect(canTransition('SUCCESS', 'REFUNDING')).toBe(true)
    expect(canTransition('REFUNDING', 'REFUNDED')).toBe(true)
    expect(canTransition('REFUNDING', 'SUCCESS')).toBe(true)
  })

  it('识别支付终态，退款中和处理中仍需继续确认', () => {
    const terminal: PaymentStatus[] = ['SUCCESS', 'FAILED', 'CLOSED', 'REFUNDED']
    const pending: PaymentStatus[] = ['CREATED', 'PAYING', 'PROCESSING', 'REFUNDING']
    terminal.forEach((status) => expect(isTerminalStatus(status)).toBe(true))
    pending.forEach((status) => expect(isTerminalStatus(status)).toBe(false))
  })

  it('失败、关单与退款完成状态不可继续流转', () => {
    expect(paymentTransitions.FAILED).toHaveLength(0)
    expect(paymentTransitions.CLOSED).toHaveLength(0)
    expect(paymentTransitions.REFUNDED).toHaveLength(0)
  })
})
