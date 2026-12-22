<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import { computed } from 'vue'
import { usePaymentStore } from '../stores/payment'
import { formatFen } from '../lib/money'
import { isTerminalStatus } from '../lib/paymentState'
import { resolveChannelPanel } from './channels/registry'

const store = usePaymentStore()
const fieldsLocked = computed(() => store.submitting || Boolean(store.payment))
const activePanel = computed(() => store.selectedChannel ? resolveChannelPanel(store.selectedChannel.kind) : null)
const submitDisabled = computed(() => !store.canSubmit
  || Boolean(store.payment && !store.error)
  || Boolean(store.payment && isTerminalStatus(store.payment.status)))
const submitText = computed(() => {
  if (store.submitting) return '正在推进支付链路'
  if (store.payment && store.error) return '按原幂等键重试'
  return '创建并发起支付'
})
</script>

<template>
  <section class="card checkout-card" aria-labelledby="checkout-title">
    <div class="section-heading">
      <div>
        <span class="eyebrow">01 / 收银台</span>
        <h2 id="checkout-title">创建一笔课堂支付</h2>
      </div>
      <span class="soft-badge">金额单位：分</span>
    </div>

    <div v-if="store.catalogError" class="inline-alert error-alert" role="alert">
      <span>配置加载失败：{{ store.catalogError }}</span>
      <button class="text-button" type="button" @click="store.loadCatalog">重新加载</button>
    </div>
    <div v-else-if="store.catalogLoading" class="catalog-loading" aria-live="polite">
      <span class="loading-dot" />正在读取商品与渠道配置
    </div>

    <form class="checkout-form" @submit.prevent="store.submitPayment">
      <fieldset :disabled="fieldsLocked" class="form-fieldset">
        <div class="form-block">
          <div class="field-heading">
            <span class="field-label">选择商品</span>
            <span class="field-help">价格来自后端</span>
          </div>
          <div class="product-grid">
            <button
              v-for="product in store.products"
              :key="product.code"
              class="product-option"
              :class="{ selected: store.selectedProductCode === product.code }"
              type="button"
              :aria-pressed="store.selectedProductCode === product.code"
              @click="store.selectedProductCode = product.code"
            >
              <span class="product-name">{{ product.name }}</span>
              <span class="product-code">{{ product.code }}</span>
              <strong>¥{{ formatFen(product.priceFen) }}</strong>
            </button>
          </div>
          <p v-if="!store.catalogLoading && !store.products.length && !store.catalogError" class="empty-hint">
            暂无商品，请确认后端服务已启动。
          </p>
        </div>

        <div class="form-row two-columns">
          <label class="form-block">
            <span class="field-label">购买数量</span>
            <input v-model.number="store.quantity" type="number" min="1" max="99" step="1" inputmode="numeric" />
            <span class="field-help">前端仅预估，服务端重新计价</span>
          </label>
          <label class="form-block">
            <span class="field-label">用户 ID</span>
            <input v-model.trim="store.userId" type="text" autocomplete="off" required />
            <span class="field-help">课堂演示用户标识</span>
          </label>
        </div>

        <div class="form-block">
          <label class="field-label" for="merchant-order">商户订单号</label>
          <div class="input-action-row">
            <input id="merchant-order" :value="store.merchantOrderNo" type="text" readonly aria-readonly="true" />
            <button class="secondary-button compact-button" type="button" :disabled="store.submitting" @click="store.startNewOrder">
              重置
            </button>
          </div>
          <span class="field-help">自动生成；同一订单刷新与重试均复用会话幂等键</span>
        </div>
      </fieldset>

      <div class="form-block">
        <div class="field-heading">
          <span class="field-label">支付渠道</span>
          <span class="field-help">配置经 zod 运行期校验</span>
        </div>
        <div class="channel-grid">
          <button
            v-for="channel in store.channels"
            :key="channel.code"
            class="channel-option"
            :class="{ selected: store.channelCode === channel.code, unavailable: !channel.enabled }"
            type="button"
            :disabled="!channel.enabled || fieldsLocked"
            :aria-pressed="store.channelCode === channel.code"
            @click="store.channelCode = channel.code"
          >
            <span class="channel-topline">
              <strong>{{ channel.label }}</strong>
              <span class="kind-label">{{ channel.kind }}</span>
            </span>
            <span>{{ channel.description }}</span>
            <span class="channel-enabled">{{ channel.enabled ? '当前可用' : '暂不可用' }}</span>
          </button>
        </div>
      </div>

      <component
        :is="activePanel"
        v-if="activePanel && store.selectedChannel"
        :channel="store.selectedChannel"
        :scenario="store.scenario"
        :disabled="fieldsLocked"
        @update:scenario="store.scenario = $event"
      />

      <div class="order-total">
        <div>
          <span>前端预估金额</span>
          <small>实际应付以创建支付单后的服务端金额为准</small>
        </div>
        <strong>¥{{ formatFen(store.estimatedAmountFen) }}</strong>
      </div>

      <button class="primary-button submit-button" type="submit" :disabled="submitDisabled">
        <span v-if="store.submitting" class="button-spinner" aria-hidden="true" />
        {{ submitText }}
      </button>
      <p class="submit-note">连点、刷新和失败重试不会主动更换创建支付幂等键。</p>
    </form>
  </section>
</template>
