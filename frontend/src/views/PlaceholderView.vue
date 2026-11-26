<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => (route.meta.title as string) || '页面')
</script>

<template>
  <section class="page">
    <div class="panel">
      <h1 class="panel__title">{{ title }}</h1>
      <p class="panel__desc">该页面为骨架占位，功能由对应业务模块后续接入。</p>
      <RouterLink class="panel__back" to="/home">返回首页</RouterLink>
    </div>
  </section>
</template>
