// Copyright (c) 2026 Rain的Java大神之路
import { z } from 'zod'
import {
  channelSchema,
  paymentDetailsSchema,
  paymentViewSchema,
  productSchema,
  reconcileResultSchema,
  type CreatePaymentInput,
  type DemoScenario,
  type PaymentDetails,
  type PaymentView,
  type ReconcileResult,
} from './contracts'
import { paymentRequest, requestWithSchema } from './http'

export function getProducts() {
  return requestWithSchema({ method: 'GET', url: '/api/products' }, z.array(productSchema))
}

export function getChannels() {
  return requestWithSchema({ method: 'GET', url: '/api/payments/channels' }, z.array(channelSchema))
}

export function createPayment(input: CreatePaymentInput, idempotencyKey: string): Promise<PaymentView> {
  return paymentRequest({
    method: 'POST',
    url: '/api/payments',
    data: input,
    idempotencyKey,
    dedupeKey: `create:${input.merchantOrderNo}:${idempotencyKey}`,
  }, paymentViewSchema)
}

export function prepay(orderNo: string): Promise<PaymentView> {
  return paymentRequest({
    method: 'POST',
    url: `/api/payments/${orderNo}/prepay`,
    dedupeKey: `prepay:${orderNo}`,
  }, paymentViewSchema)
}

export function executeDemoChannel(orderNo: string, scenario: DemoScenario): Promise<PaymentView> {
  return paymentRequest({
    method: 'POST',
    url: `/api/demo/channels/${orderNo}/execute`,
    data: { scenario },
    dedupeKey: `execute:${orderNo}:${scenario}`,
  }, paymentViewSchema)
}

export function queryPayment(orderNo: string, signal?: AbortSignal): Promise<PaymentView> {
  return requestWithSchema({
    method: 'POST',
    url: `/api/payments/${orderNo}/query`,
    signal,
  }, paymentViewSchema)
}

export function closePayment(orderNo: string): Promise<PaymentView> {
  return paymentRequest({
    method: 'POST',
    url: `/api/payments/${orderNo}/close`,
    dedupeKey: `close:${orderNo}`,
  }, paymentViewSchema)
}

export function refundPayment(orderNo: string, amountFen: string, idempotencyKey: string): Promise<PaymentView> {
  return paymentRequest({
    method: 'POST',
    url: `/api/payments/${orderNo}/refunds`,
    data: { amountFen },
    idempotencyKey,
    dedupeKey: `refund:${orderNo}:${amountFen}:${idempotencyKey}`,
  }, paymentViewSchema)
}

export function getPaymentDetails(orderNo: string, signal?: AbortSignal): Promise<PaymentDetails> {
  return requestWithSchema({
    method: 'GET',
    url: `/api/payments/${orderNo}/details`,
    signal,
  }, paymentDetailsSchema)
}

export function reconcile(): Promise<ReconcileResult> {
  return paymentRequest({
    method: 'POST',
    url: '/api/demo/reconcile',
    dedupeKey: 'reconcile',
  }, reconcileResultSchema)
}
