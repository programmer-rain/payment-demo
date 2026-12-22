<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import { onMounted } from 'vue'
import { usePaymentStore } from './stores/payment'
import CheckoutSection from './components/CheckoutSection.vue'
import PaymentSummary from './components/PaymentSummary.vue'
import ObservationPanel from './components/ObservationPanel.vue'

const store = usePaymentStore()

onMounted(() => {
  void store.loadCatalog()
  void store.restoreSession()
})
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="brand-mark" aria-hidden="true"><span>¥</span></div>
      <div class="brand-copy">
        <strong>支付教学实验室</strong>
        <span>Payment Reliability Lab</span>
      </div>
      <div class="header-meta">
        <span class="live-dot" aria-hidden="true" />
        本地教学环境
      </div>
    </header>

    <main class="page-container">
      <section class="hero-section">
        <span class="eyebrow">PAYMENT CORE / 交互式课堂演示</span>
        <h1>看见支付结果背后的<br /><span>可靠性设计</span></h1>
        <p>从幂等创建到渠道回调，从主动查单到借贷账本。所有结果均由后端确认，前端只负责呈现事实。</p>
        <div class="principle-row" aria-label="核心原则">
          <span>服务端金额权威</span><span>显式状态机</span><span>超时不等于失败</span>
        </div>
      </section>

      <div class="primary-grid">
        <CheckoutSection />

        <PaymentSummary v-if="store.payment" />
        <aside v-else class="card flow-card" aria-label="支付链路预览">
          <span class="eyebrow">02 / 支付链路</span>
          <h2>一次提交，四段清晰路径</h2>
          <ol class="flow-list">
            <li><span>1</span><div><strong>创建支付</strong><p>商户订单号绑定会话幂等键，重复请求复用结果。</p></div></li>
            <li><span>2</span><div><strong>预支付</strong><p>服务端计算金额并校验渠道、限额与业务状态。</p></div></li>
            <li><span>3</span><div><strong>渠道执行</strong><p>Mock 演示异常场景，余额渠道通过查单确认。</p></div></li>
            <li><span>4</span><div><strong>持续确认</strong><p>轮询、回调和主动查单共同推进到可靠终态。</p></div></li>
          </ol>
          <div class="flow-principle">
            <strong>课堂重点</strong>
            <p>网络超时只说明“不知道”，不能直接推导出“支付失败”。</p>
          </div>
        </aside>
      </div>

      <div class="feedback-stack">
        <div v-if="store.error" class="global-alert error-alert" role="alert">
          <div><strong>操作提示</strong><span>{{ store.error }}</span></div>
          <code v-if="store.errorCode">{{ store.errorCode }}</code>
        </div>
        <div v-if="store.notice" class="global-alert notice-alert" aria-live="polite">
          <span class="notice-line" aria-hidden="true" />{{ store.notice }}
        </div>
      </div>

      <ObservationPanel />
    </main>

    <footer class="app-footer">
      <span>支付教学演示 · 不连接真实资金渠道</span>
      <span class="footer-promo">更多项目，请关注公众号：Rain的Java大神之路</span>
      <span>技术主站:(<a href="https://www.javadashen.com" target="_blank" rel="noopener noreferrer">www.javadashen.com</a>)</span>
      <span>Vue 3 / Pinia / Zod / BigInt</span>
    </footer>
  </div>
</template>
