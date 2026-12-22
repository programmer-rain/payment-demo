<!-- Copyright (c) 2026 Rain的Java大神之路 -->
<script setup lang="ts">
import type { DemoScenario, PaymentChannel } from '../../api/contracts'
import { formatFen } from '../../lib/money'

defineProps<{
  channel: PaymentChannel
  scenario: DemoScenario
  disabled: boolean
}>()

const emit = defineEmits<{
  'update:scenario': [value: DemoScenario]
}>()

const scenarioOptions: Array<{ value: DemoScenario; label: string; hint: string }> = [
  { value: 'SUCCESS', label: '正常成功', hint: '支付、回调、通知与账本完整闭环' },
  { value: 'FAILED', label: '渠道失败', hint: '由服务端返回明确失败终态' },
  { value: 'CALLBACK_LOST', label: '回调丢失', hint: '模拟未收到回调，需要主动查单' },
  { value: 'TIMEOUT', label: '渠道超时', hint: '进入处理中，不能按等待时间判失败' },
  { value: 'DUPLICATE_CALLBACK', label: '重复回调', hint: '观察 nonce 去重与幂等处理' },
  { value: 'OUT_OF_ORDER', label: '乱序回调', hint: '观察状态机拒绝旧状态覆盖新状态' },
]
</script>

<template>
  <div class="channel-panel">
    <div class="field-heading">
      <label for="demo-scenario">渠道故障场景</label>
      <span class="field-tag">Mock 渠道</span>
    </div>
    <select
      id="demo-scenario"
      :value="scenario"
      :disabled="disabled"
      @change="emit('update:scenario', ($event.target as HTMLSelectElement).value as DemoScenario)"
    >
      <option v-for="item in scenarioOptions" :key="item.value" :value="item.value">
        {{ item.label }}
      </option>
    </select>
    <p class="field-help">
      {{ scenarioOptions.find((item) => item.value === scenario)?.hint }}。场景仅改变后端演示路径，不由前端伪造支付结果。
    </p>
    <div class="channel-limit">
      单笔限额：{{ formatFen(BigInt(channel.minFen)) }} 至 {{ formatFen(BigInt(channel.maxFen)) }} 元
    </div>
  </div>
</template>
