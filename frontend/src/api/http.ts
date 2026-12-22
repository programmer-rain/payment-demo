// Copyright (c) 2026 Rain的Java大神之路
import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import type { ZodType } from 'zod'

const errorMessages: Readonly<Record<string, string>> = {
  PAY_DUPLICATE: '检测到重复支付请求，服务端已按幂等规则处理，请查单确认原支付结果。',
  RISK_REJECT: '本次请求未通过风控校验，服务端未继续支付，请检查订单信息。',
  PAYMENT_NOT_FOUND: '未找到该支付单，请核对订单号。',
  INVALID_STATE: '当前支付状态不允许执行此操作，请刷新详情后再试。',
  INSUFFICIENT_BALANCE: '余额不足，服务端未扣款。',
  REFUND_AMOUNT_EXCEEDED: '退款金额超过可退余额，请调整后重试。',
  REQUEST_TIMEOUT: '网络请求超时，支付结果尚未确认，请主动查单，不要重复支付。',
  NETWORK_ERROR: '网络连接异常，支付结果尚未确认，请主动查单或稍后重试。',
  REQUEST_CANCELLED: '请求已取消。',
  INVALID_RESPONSE: '服务端返回的数据格式不符合接口契约，已停止更新页面。',
}

export class ApiError extends Error {
  constructor(
    public readonly code: string,
    message: string,
    public readonly status?: number,
    public readonly traceId?: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

interface ErrorPayload {
  code?: unknown
  message?: unknown
  error?: unknown
}

function normalizeAxiosError(error: AxiosError): ApiError {
  if (axios.isCancel(error) || error.code === 'ERR_CANCELED') {
    return new ApiError('REQUEST_CANCELLED', errorMessages.REQUEST_CANCELLED)
  }

  const payload = error.response?.data as ErrorPayload | undefined
  const payloadCode = [payload?.code, payload?.error].find((value) => typeof value === 'string')
  const code = typeof payloadCode === 'string'
    ? payloadCode
    : error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT'
      ? 'REQUEST_TIMEOUT'
      : error.response
        ? `HTTP_${error.response.status}`
        : 'NETWORK_ERROR'
  const serverMessage = typeof payload?.message === 'string' ? payload.message : ''
  const message = errorMessages[code]
    ?? serverMessage
    ?? (error.response ? `服务端请求失败（HTTP ${error.response.status}），请稍后重试。` : errorMessages.NETWORK_ERROR)
  const traceHeader = error.response?.headers['x-trace-id']
  const traceId = typeof traceHeader === 'string' ? traceHeader : undefined
  return new ApiError(code, message, error.response?.status, traceId)
}

const http = axios.create({
  baseURL: '/',
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  config.headers.set('X-Trace-Id', crypto.randomUUID())
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => Promise.reject(
    axios.isAxiosError(error)
      ? normalizeAxiosError(error)
      : new ApiError('UNKNOWN_ERROR', '发生未知错误，请稍后重试。'),
  ),
)

export async function requestWithSchema<T>(
  config: AxiosRequestConfig,
  schema: ZodType<T>,
): Promise<T> {
  const response = await http.request<unknown>(config)
  const parsed = schema.safeParse(response.data)
  if (!parsed.success) {
    throw new ApiError('INVALID_RESPONSE', errorMessages.INVALID_RESPONSE)
  }
  return parsed.data
}

export interface PaymentRequestConfig extends AxiosRequestConfig {
  idempotencyKey?: string
  dedupeKey: string
}

const paymentInflight = new Map<string, Promise<unknown>>()

export function paymentRequest<T>(config: PaymentRequestConfig, schema: ZodType<T>): Promise<T> {
  const requestIdentity = `${config.method ?? 'POST'}:${config.url}:${config.dedupeKey}`
  const existing = paymentInflight.get(requestIdentity)
  if (existing) return existing as Promise<T>

  const { idempotencyKey, dedupeKey: _dedupeKey, ...axiosConfig } = config
  const promise = requestWithSchema<T>({
    ...axiosConfig,
    headers: {
      ...axiosConfig.headers,
      ...(idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {}),
    },
  }, schema).finally(() => {
    paymentInflight.delete(requestIdentity)
  })
  paymentInflight.set(requestIdentity, promise)
  return promise
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError
}
