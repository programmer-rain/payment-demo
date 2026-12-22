// Copyright (c) 2026 Rain的Java大神之路
import { z } from 'zod'

const fenSchema = z.string().regex(/^-?\d+$/, '金额必须是整数分字符串')
const dateTimeSchema = z.string().min(1)

export const productSchema = z.object({
  code: z.string().min(1),
  name: z.string().min(1),
  priceFen: fenSchema.regex(/^\d+$/, '商品价格不能为负数'),
})

export const channelSchema = z.object({
  code: z.string().min(1),
  label: z.string().min(1),
  description: z.string(),
  enabled: z.boolean(),
  minFen: z.number().int().nonnegative(),
  maxFen: z.number().int().nonnegative(),
  kind: z.enum(['MOCK', 'BALANCE']),
})

export const paymentStatusSchema = z.enum([
  'CREATED',
  'PAYING',
  'PROCESSING',
  'SUCCESS',
  'FAILED',
  'CLOSED',
  'REFUNDING',
  'REFUNDED',
])

export const paymentViewSchema = z.object({
  orderNo: z.string().min(1),
  merchantOrderNo: z.string().min(1),
  userId: z.string().min(1),
  amountFen: fenSchema,
  currency: z.string().min(1),
  status: paymentStatusSchema,
  channel: z.string().min(1),
  version: z.number().int().nonnegative(),
  createdAt: dateTimeSchema,
  updatedAt: dateTimeSchema,
  refundedAmountFen: fenSchema,
})

export const paymentDetailsSchema = z.object({
  payment: paymentViewSchema,
  ledgerEntries: z.array(z.object({
    entryNo: z.string(),
    accountId: z.string(),
    direction: z.string(),
    amountFen: fenSchema,
    createdAt: dateTimeSchema,
  })),
  outboxEvents: z.array(z.object({
    id: z.string(),
    eventType: z.string(),
    status: z.string(),
    retryCount: z.number().int().nonnegative(),
    createdAt: dateTimeSchema,
    sentAt: dateTimeSchema.nullable(),
  })),
  callbacks: z.array(z.object({
    nonce: z.string(),
    result: z.string(),
    createdAt: dateTimeSchema,
  })),
  notifications: z.array(z.object({
    eventId: z.string(),
    eventType: z.string(),
    createdAt: dateTimeSchema,
  })),
  channelState: z.string(),
  refunds: z.array(z.object({
    refundNo: z.string(),
    amountFen: fenSchema,
    status: z.string(),
    createdAt: dateTimeSchema,
  })),
})

export const reconcileResultSchema = z.object({
  onlyInChannel: z.array(z.string()),
  onlyInLocal: z.array(z.string()),
  amountDiff: z.array(z.string()),
})

export const demoScenarios = [
  'SUCCESS',
  'FAILED',
  'CALLBACK_LOST',
  'TIMEOUT',
  'DUPLICATE_CALLBACK',
  'OUT_OF_ORDER',
] as const

export type Product = z.infer<typeof productSchema>
export type PaymentChannel = z.infer<typeof channelSchema>
export type ChannelKind = PaymentChannel['kind']
export type PaymentStatus = z.infer<typeof paymentStatusSchema>
export type PaymentView = z.infer<typeof paymentViewSchema>
export type PaymentDetails = z.infer<typeof paymentDetailsSchema>
export type ReconcileResult = z.infer<typeof reconcileResultSchema>
export type DemoScenario = typeof demoScenarios[number]

export interface CreatePaymentInput {
  merchantOrderNo: string
  userId: string
  productCode: string
  quantity: number
  channel: string
}
