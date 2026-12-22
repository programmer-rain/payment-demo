<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import { computed } from 'vue'
import { usePaymentStore } from '../stores/payment'
import { usePaymentStatus } from '../composables/usePaymentStatus'
import { formatFen } from '../lib/money'
import { formatTime } from '../lib/format'
import { isTerminalStatus, statusDescriptions, statusLabels } from '../lib/paymentState'

const store = usePaymentStore()
const orderNo = computed(() => store.payment?.orderNo ?? null)
const status = computed(() => store.payment?.status ?? null)
const { polling, timedOut, pollError, lastCheckedAt, restart } = usePaymentStatus({
  orderNo,
  status,
  onDetails: store.applyDetails,
  maxDurationMs: 90_000,
})
</script>

<template>
  <section v-if="store.payment" class="card payment-card" aria-labelledby="payment-title">
    <div class="section-heading">
      <div>
        <span class="eyebrow">02 / 支付结果</span>
        <h2 id="payment-title">服务端支付视图</h2>
      </div>
      <span class="status-badge" :class="`status-${store.payment.status.toLowerCase()}`">
        {{ statusLabels[store.payment.status] }}
      </span>
    </div>

    <div class="server-amount">
      <span>服务端确认金额</span>
      <strong><small>{{ store.payment.currency }}</small> ¥{{ formatFen(store.payment.amountFen) }}</strong>
      <span v-if="store.payment.refundedAmountFen !== '0'" class="refunded-amount">
        已退款 ¥{{ formatFen(store.payment.refundedAmountFen) }}
      </span>
    </div>

    <p class="status-description">{{ statusDescriptions[store.payment.status] }}</p>

    <dl class="payment-facts">
      <div>
        <dt>支付订单号</dt>
        <dd class="mono">{{ store.payment.orderNo }}</dd>
      </div>
      <div>
        <dt>商户订单号</dt>
        <dd class="mono">{{ store.payment.merchantOrderNo }}</dd>
      </div>
      <div class="fact-pair">
        <div>
          <dt>渠道</dt>
          <dd>{{ store.payment.channel }}</dd>
        </div>
        <div>
          <dt>版本</dt>
          <dd>v{{ store.payment.version }}</dd>
        </div>
      </div>
      <div class="fact-pair">
        <div>
          <dt>创建时间</dt>
          <dd>{{ formatTime(store.payment.createdAt) }}</dd>
        </div>
        <div>
          <dt>更新时间</dt>
          <dd>{{ formatTime(store.payment.updatedAt) }}</dd>
        </div>
      </div>
    </dl>

    <div v-if="timedOut" class="confirmation-box warning-box" role="status">
      <strong>结果确认中</strong>
      <p>自动确认已达到本轮时长上限，这不代表支付失败。可继续确认或主动查单。</p>
      <button class="secondary-button" type="button" @click="restart">继续自动确认</button>
    </div>
    <div v-else class="polling-line" aria-live="polite">
      <span class="polling-indicator" :class="{ active: polling }" aria-hidden="true" />
      <div>
        <strong>{{ polling ? '正在自动确认服务端状态' : isTerminalStatus(store.payment.status) ? '已到终态，自动查询已停止' : '自动查询当前已暂停' }}</strong>
        <small v-if="lastCheckedAt">最近同步 {{ lastCheckedAt.toLocaleTimeString('zh-CN', { hour12: false }) }}</small>
      </div>
    </div>
    <p v-if="pollError && !timedOut" class="poll-error">{{ pollError }} 页面不会据此标记支付失败。</p>

    <button
      v-if="isTerminalStatus(store.payment.status)"
      class="secondary-button new-order-button"
      type="button"
      @click="store.startNewOrder"
    >
      开始下一笔新订单
    </button>
  </section>
</template>
