<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import type { DemoScenario, PaymentChannel } from '../../api/contracts'
import { formatFen } from '../../lib/money'

defineProps<{
  channel: PaymentChannel
  scenario: DemoScenario
  disabled: boolean
}>()

defineEmits<{
  'update:scenario': [value: DemoScenario]
}>()
</script>

<template>
  <div class="channel-panel balance-panel">
    <div class="field-heading">
      <span class="field-label">余额渠道处理路径</span>
      <span class="field-tag">服务端余额</span>
    </div>
    <p class="field-help">
      创建与预支付后，前端会调用主动查单，由后端处理余额支付路径。余额不足等结果以服务端响应为准。
    </p>
    <p class="panel-note">回调丢失、重复与乱序等故障演示请选择 Mock 渠道。</p>
    <div class="channel-limit">
      单笔限额：{{ formatFen(BigInt(channel.minFen)) }} 至 {{ formatFen(BigInt(channel.maxFen)) }} 元
    </div>
  </div>
</template>
