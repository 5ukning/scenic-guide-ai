<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminLogin, visitorLogin } from '@/api/auth'
import { applyLoginData, showToast } from '@/common'

const route = useRoute()
const router = useRouter()

const role = computed<'visitor' | 'admin'>(() => (route.query.role === 'admin' ? 'admin' : 'visitor'))
const isAdmin = computed(() => role.value === 'admin')
const title = computed(() => (isAdmin.value ? '管理员登录' : '游客登录'))

const username = ref('')
const password = ref('')
const showPwd = ref(false)
const loading = ref(false)

async function doLogin() {
  const name = username.value.trim()
  if (!name) {
    showToast('请输入账号', 'warning')
    return
  }
  if (!password.value) {
    showToast('请输入密码', 'warning')
    return
  }
  if (loading.value) return
  loading.value = true
  try {
    const payload = { username: name, password: password.value }
    const data = isAdmin.value ? await adminLogin(payload) : await visitorLogin(payload)
    applyLoginData(data)
    showToast('登录成功', 'success')
    await router.replace(isAdmin.value ? '/admin' : '/welcome')
  } catch {
    // 登录失败（账号或密码错误等）已由请求层统一 toast，这里仅拦截未捕获异常
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.back()">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <span class="title">{{ title }}</span>
      <span class="placeholder"></span>
    </div>
    <div class="account-body">
      <div class="account-hero">
        <div class="logo">
          <svg viewBox="0 0 64 64">
            <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
            <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
          </svg>
        </div>
        <h2>欢迎回来</h2>
        <p>使用账号密码登录智游景区</p>
      </div>
      <div class="account-form">
        <div class="field">
          <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
          <input v-model="username" placeholder="请输入账号" autocomplete="username" />
        </div>
        <div class="field">
          <svg viewBox="0 0 24 24">
            <rect x="5" y="10" width="14" height="10" rx="2" />
            <path d="M8 10V7a4 4 0 0 1 8 0v3" />
          </svg>
          <input
            v-model="password"
            :type="showPwd ? 'text' : 'password'"
            placeholder="请输入密码"
            autocomplete="current-password"
            @keyup.enter="doLogin"
          />
          <button class="field-eye" type="button" aria-label="显示密码" @click="showPwd = !showPwd">
            <svg viewBox="0 0 24 24">
              <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z" />
              <circle cx="12" cy="12" r="3" />
            </svg>
          </button>
        </div>
        <div class="account-extra"><a href="javascript:;" @click="showToast('忘记密码')">忘记密码？</a></div>
        <button class="btn primary" type="button" :disabled="loading" @click="doLogin">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </div>
      <div class="account-foot">
        登录即表示同意 <a href="javascript:;" @click="showToast('用户协议')">用户协议</a> 与
        <a href="javascript:;" @click="showToast('隐私政策')">隐私政策</a>
      </div>
    </div>
  </section>
</template>
