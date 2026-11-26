<script setup lang="ts">
import Sidebar from './Sidebar.vue'
import MainHeader from './MainHeader.vue'
import { useAppStore } from '@/stores'

const appStore = useAppStore()
</script>

<template>
  <div class="layout" :class="{ 'layout--collapsed': appStore.sidebarCollapsed }">
    <Sidebar />
    <div class="layout__main">
      <MainHeader />
      <main class="layout__content">
        <RouterView />
      </main>
    </div>
  </div>
</template>
