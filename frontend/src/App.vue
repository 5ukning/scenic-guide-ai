<script setup lang="ts">
import { computed } from 'vue'

// 状态栏时间：仅装饰，取当前时间一次
const clock = computed(() => {
  const now = new Date()
  const h = now.getHours()
  const m = now.getMinutes().toString().padStart(2, '0')
  return `${h}:${m}`
})
</script>

<template>
  <div class="app">
    <div class="statusbar">
      <span>{{ clock }}</span>
      <span class="statusbar__icons">
        <span class="dot"></span>
        <span class="dot"></span>
        <span class="dot"></span>
        <span class="battery"></span>
      </span>
    </div>
    <RouterView />
  </div>
</template>
