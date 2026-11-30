<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '@/stores'
import { LOGIN_PATH, clearRole, clearToken } from '@/common'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const title = computed(() => (route.meta.title as string) || '首页')
const appTitle = import.meta.env.VITE_APP_TITLE

/** 登出：无状态 JWT，前端清 token 与角色后回登录页即可。 */
function handleLogout() {
  clearToken()
  clearRole()
  router.replace(LOGIN_PATH)
}
</script>

<template>
  <header class="header">
    <button class="header__toggle" type="button" @click="appStore.toggleSidebar()">☰</button>
    <span class="header__title">{{ title }}</span>
    <span class="header__spacer" />
    <span class="header__app">{{ appTitle }}</span>
    <el-button size="small" text @click="handleLogout">退出</el-button>
  </header>
</template>
