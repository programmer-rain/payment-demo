// Copyright (c) 2026 Rain的Java大神之路
import { defineAsyncComponent, markRaw, type Component } from 'vue'
import type { ChannelKind } from '../../api/contracts'

export const channelPanelRegistry: Readonly<Record<ChannelKind, Component>> = {
  MOCK: markRaw(defineAsyncComponent(() => import('./MockChannelPanel.vue'))),
  BALANCE: markRaw(defineAsyncComponent(() => import('./BalancePanel.vue'))),
}

export function resolveChannelPanel(kind: ChannelKind): Component {
  return channelPanelRegistry[kind]
}
