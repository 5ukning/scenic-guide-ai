<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from '@/stores'

const route = useRoute()
const appStore = useAppStore()
const title = computed(() => (route.meta.title as string) || '首页')
const appTitle = import.meta.env.VITE_APP_TITLE
</script>

<template>
  <header class="header">
    <button class="header__toggle" type="button" @click="appStore.toggleSidebar()">
      ☰
    </button>
    <span class="header__title">{{ title }}</span>
    <span class="header__spacer" />
    <span class="header__app">{{ appTitle }}</span>
  </header>
</template>
