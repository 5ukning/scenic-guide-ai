<script setup lang="ts">
import { useRouter } from 'vue-router'
import { clearRole, clearToken, showToast } from '@/common'

const router = useRouter()

function logout() {
  clearToken()
  clearRole()
  showToast('已退出登录', 'success')
  router.replace('/login')
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.back()">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <span class="title">设置</span>
      <span class="placeholder"></span>
    </div>
    <div class="settings-body">
      <p class="settings-note">退出后需要重新选择身份并登录<br />才能继续使用景区导览</p>
      <button class="logout-btn" type="button" @click="logout">退出登录</button>
    </div>
  </section>
</template>
