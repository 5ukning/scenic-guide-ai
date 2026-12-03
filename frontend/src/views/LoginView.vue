<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'

const router = useRouter()
const agreed = ref(false)

function goAccount(role: 'visitor' | 'admin') {
  if (!agreed.value) {
    showToast('请先阅读并同意用户协议', 'warning')
    return
  }
  router.push({ path: '/account', query: { role } })
}
</script>

<template>
  <section class="page login-page">
    <button class="login-help" type="button" @click="showToast('帮助中心')">帮助</button>
    <div class="login-brand">
      <div class="logo lg">
        <svg viewBox="0 0 64 64" aria-hidden="true">
          <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
          <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
        </svg>
      </div>
      <div class="name">智游</div>
    </div>
    <div class="login-bottom">
      <div class="phone-note">选择身份进入景区导览</div>
      <button class="btn outline" type="button" @click="goAccount('visitor')">
        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
        游客登录
      </button>
      <button class="btn outline" type="button" @click="goAccount('admin')">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z" />
          <path d="M9 12l2 2 4-4" />
        </svg>
        管理员登录
      </button>
      <label class="agreement">
        <input v-model="agreed" type="checkbox" aria-label="我已阅读并同意用户协议与隐私政策" />
        <span class="checkbox" aria-hidden="true"></span>
        <span>
          我已阅读并同意
          <a href="javascript:;" @click="showToast('用户协议')">用户协议</a>、
          <a href="javascript:;" @click="showToast('隐私政策')">隐私政策</a> 与
          <a href="javascript:;" @click="showToast('认证服务条款')">认证服务条款</a>
        </span>
      </label>
      <p class="demo-note">该网站仅用于演示</p>
    </div>
  </section>
</template>
