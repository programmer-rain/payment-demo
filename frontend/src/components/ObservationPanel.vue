<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { usePaymentStore } from '../stores/payment'
import { formatFen, parseFen, yuanToFen } from '../lib/money'
import { directionLabel, formatTime } from '../lib/format'
import { statusLabels } from '../lib/paymentState'

const store = usePaymentStore()
const refundYuan = ref('0.00')
const refundFeedback = ref('')

const busy = computed(() => Boolean(store.action))
const canClose = computed(() => Boolean(store.payment && ['CREATED', 'PAYING', 'PROCESSING'].includes(store.payment.status)))
const canRefund = computed(() => Boolean(
  store.payment?.status === 'SUCCESS' && parseFen(store.remainingRefundFen) > 0n,
))
const refundRemainingYuan = computed(() => formatFen(store.remainingRefundFen).replaceAll(',', ''))

watch(() => store.payment?.orderNo, () => {
  refundYuan.value = refundRemainingYuan.value
  refundFeedback.value = ''
}, { immediate: true })

function validateRefund(amountFen: string): boolean {
  const amount = parseFen(amountFen)
  const remaining = parseFen(store.remainingRefundFen)
  if (amount <= 0n) {
    refundFeedback.value = '退款金额必须大于 0 元。'
    return false
  }
  if (amount > remaining) {
    refundFeedback.value = `最多可退 ${formatFen(store.remainingRefundFen)} 元。`
    return false
  }
  refundFeedback.value = ''
  return true
}

async function submitPartialRefund(): Promise<void> {
  try {
    const amountFen = yuanToFen(refundYuan.value)
    if (!validateRefund(amountFen)) return
    await store.refund(amountFen)
  } catch (reason) {
    refundFeedback.value = reason instanceof Error ? reason.message : '退款金额格式不正确。'
  }
}

async function submitFullRefund(): Promise<void> {
  const amountFen = store.remainingRefundFen
  if (!validateRefund(amountFen)) return
  refundYuan.value = refundRemainingYuan.value
  await store.refund(amountFen)
}
</script>

<template>
  <section v-if="store.payment" class="observation-section" aria-labelledby="observation-title">
    <div class="section-heading observation-heading">
      <div>
        <span class="eyebrow">03 / 教学观测</span>
        <h2 id="observation-title">一笔支付内部发生了什么</h2>
      </div>
      <span class="channel-state">渠道状态 <strong>{{ store.details?.channelState ?? '待同步' }}</strong></span>
    </div>

    <div class="card operations-card">
      <div class="operation-group">
        <div class="operation-copy">
          <strong>可靠性操作</strong>
          <span>查单获取事实，关单由服务端校验状态，对账只呈现差异。</span>
        </div>
        <div class="button-row">
          <button class="secondary-button" type="button" :disabled="busy" @click="store.activeQuery">
            {{ store.action === 'query' ? '正在查单' : '主动查单' }}
          </button>
          <button class="secondary-button" type="button" :disabled="busy" @click="store.refreshDetails">
            {{ store.action === 'details' ? '正在同步' : '刷新详情' }}
          </button>
          <button class="secondary-button danger-outline" type="button" :disabled="busy || !canClose" @click="store.safeClose">
            {{ store.action === 'close' ? '正在关单' : '安全关单' }}
          </button>
          <button class="secondary-button" type="button" :disabled="busy" @click="store.runReconcile">
            {{ store.action === 'reconcile' ? '正在对账' : '发起对账' }}
          </button>
        </div>
      </div>

      <div class="refund-bar">
        <div class="operation-copy">
          <strong>退款演示</strong>
          <span>可退 ¥{{ formatFen(store.remainingRefundFen) }}；输入元，提交时精确转换为分字符串。</span>
        </div>
        <div class="refund-controls">
          <label>
            <span class="sr-only">退款金额，单位元</span>
            <span class="money-input"><span>¥</span><input v-model="refundYuan" type="text" inputmode="decimal" :disabled="busy || !canRefund" /></span>
          </label>
          <button class="secondary-button" type="button" :disabled="busy || !canRefund" @click="submitPartialRefund">
            {{ store.action === 'refund' ? '正在退款' : '退输入金额' }}
          </button>
          <button class="secondary-button" type="button" :disabled="busy || !canRefund" @click="submitFullRefund">全额退款</button>
        </div>
      </div>
      <p v-if="refundFeedback" class="field-error" role="alert">{{ refundFeedback }}</p>
      <p v-else-if="!canRefund" class="operation-note">支付成功且存在可退余额时可发起退款；退款中请等待服务端终态。</p>
    </div>

    <div v-if="store.reconcileResult" class="reconcile-panel" aria-live="polite">
      <div class="subsection-heading">
        <h3>最近一次对账结果</h3>
        <span>差异需由后续补偿流程处理</span>
      </div>
      <div class="reconcile-grid">
        <div v-for="group in [
          { title: '仅渠道有', items: store.reconcileResult.onlyInChannel },
          { title: '仅本地有', items: store.reconcileResult.onlyInLocal },
          { title: '金额不一致', items: store.reconcileResult.amountDiff },
        ]" :key="group.title" class="reconcile-item">
          <strong>{{ group.title }} <span>{{ group.items.length }}</span></strong>
          <p v-if="!group.items.length" class="empty-text">无差异</p>
          <ul v-else><li v-for="item in group.items" :key="item" class="mono">{{ item }}</li></ul>
        </div>
      </div>
    </div>

    <div class="observation-layout">
      <section class="card timeline-card" aria-labelledby="timeline-title">
        <div class="subsection-heading">
          <h3 id="timeline-title">支付状态流转</h3>
          <span>状态机与版本双重约束</span>
        </div>
        <ol class="status-timeline">
          <li v-for="(record, index) in store.statusHistory" :key="`${record.status}-${record.version}-${index}`">
            <span class="timeline-dot" :class="`dot-${record.status.toLowerCase()}`" />
            <div>
              <strong>{{ statusLabels[record.status] }}</strong>
              <span>v{{ record.version }} · {{ formatTime(record.at) }}</span>
            </div>
          </li>
        </ol>
        <p class="timeline-note">旧版本响应和非法逆向转换不会覆盖当前支付视图。</p>
      </section>

      <section class="card event-card" aria-labelledby="outbox-title">
        <div class="subsection-heading">
          <h3 id="outbox-title">Outbox 事件</h3>
          <span>{{ store.details?.outboxEvents.length ?? 0 }} 条</span>
        </div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>事件</th><th>状态 / 重试</th><th>创建 / 发送</th></tr></thead>
            <tbody>
              <tr v-for="event in store.details?.outboxEvents ?? []" :key="event.id">
                <td><strong>{{ event.eventType }}</strong><small class="mono">{{ event.id }}</small></td>
                <td><span class="table-badge">{{ event.status }}</span><small>重试 {{ event.retryCount }} 次</small></td>
                <td><span>{{ formatTime(event.createdAt) }}</span><small>{{ event.sentAt ? `发送 ${formatTime(event.sentAt)}` : '尚未发送' }}</small></td>
              </tr>
            </tbody>
          </table>
          <p v-if="!store.details?.outboxEvents.length" class="empty-table">暂无 Outbox 事件，等待详情同步。</p>
        </div>
      </section>
    </div>

    <div class="data-grid">
      <section class="card data-card">
        <div class="subsection-heading"><h3>渠道回调</h3><span>按 nonce 识别重复通知</span></div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>Nonce</th><th>结果</th><th>时间</th></tr></thead>
            <tbody><tr v-for="callback in store.details?.callbacks ?? []" :key="`${callback.nonce}-${callback.createdAt}`">
              <td class="mono breakable">{{ callback.nonce }}</td><td>{{ callback.result }}</td><td>{{ formatTime(callback.createdAt) }}</td>
            </tr></tbody>
          </table>
          <p v-if="!store.details?.callbacks.length" class="empty-table">暂无渠道回调</p>
        </div>
      </section>

      <section class="card data-card">
        <div class="subsection-heading"><h3>内部通知</h3><span>由可靠事件驱动</span></div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>事件 ID</th><th>类型</th><th>时间</th></tr></thead>
            <tbody><tr v-for="notification in store.details?.notifications ?? []" :key="notification.eventId">
              <td class="mono breakable">{{ notification.eventId }}</td><td>{{ notification.eventType }}</td><td>{{ formatTime(notification.createdAt) }}</td>
            </tr></tbody>
          </table>
          <p v-if="!store.details?.notifications.length" class="empty-table">暂无内部通知</p>
        </div>
      </section>

      <section class="card data-card ledger-card">
        <div class="subsection-heading"><h3>借贷账本</h3><span>金额始终使用整数分</span></div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>账户 / 流水</th><th>方向</th><th>金额</th><th>时间</th></tr></thead>
            <tbody><tr v-for="entry in store.details?.ledgerEntries ?? []" :key="entry.entryNo">
              <td><strong>{{ entry.accountId }}</strong><small class="mono">{{ entry.entryNo }}</small></td>
              <td><span class="ledger-direction" :class="entry.direction.toLowerCase()">{{ directionLabel(entry.direction) }}</span></td>
              <td class="money-cell">¥{{ formatFen(entry.amountFen) }}</td><td>{{ formatTime(entry.createdAt) }}</td>
            </tr></tbody>
          </table>
          <p v-if="!store.details?.ledgerEntries.length" class="empty-table">暂无账本记录</p>
        </div>
      </section>

      <section class="card data-card">
        <div class="subsection-heading"><h3>退款记录</h3><span>{{ store.details?.refunds.length ?? 0 }} 笔</span></div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>退款单号</th><th>金额</th><th>状态</th><th>时间</th></tr></thead>
            <tbody><tr v-for="refund in store.details?.refunds ?? []" :key="refund.refundNo">
              <td class="mono breakable">{{ refund.refundNo }}</td><td class="money-cell">¥{{ formatFen(refund.amountFen) }}</td><td>{{ refund.status }}</td><td>{{ formatTime(refund.createdAt) }}</td>
            </tr></tbody>
          </table>
          <p v-if="!store.details?.refunds.length" class="empty-table">暂无退款记录</p>
        </div>
      </section>
    </div>
  </section>
</template>
