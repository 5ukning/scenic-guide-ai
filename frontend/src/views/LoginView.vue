<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminLogin, visitorLogin } from '@/api/admin'
import { applyLoginData } from '@/common/permission'
import { showToast } from '@/common/toast'

type LoginRole = 'VISITOR' | 'ADMIN'

const route = useRoute()
const router = useRouter()

const role = ref<LoginRole>('VISITOR')
const username = ref('')
const password = ref('')
const loading = ref(false)

async function onSubmit(): Promise<void> {
  const name = username.value.trim()
  if (!name || !password.value) {
    showToast('请输入账号和密码', 'warning')
    return
  }
  loading.value = true
  try {
    // 游客与管理员分别调用对应登录接口（api.yaml：/api/visitor/login、/api/admin/login）
    const data =
      role.value === 'VISITOR'
        ? await visitorLogin(name, password.value)
        : await adminLogin(name, password.value)
    applyLoginData(data)
    showToast('登录成功', 'success')
    // 按后端返回 role 分流：游客进首页/问答，管理员进后台首页
    const target = data.role === 'VISITOR' ? '/home' : '/admin'
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.replace(redirect || target)
  } catch {
    // 登录失败由 request 统一 toast 提示（如「账号或密码错误」），此处仅复位状态
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="login">
    <div class="login__card">
      <p class="login__eyebrow">Scenic Guide AI</p>
      <h1 class="login__title">景区智能导览客服系统</h1>

      <div class="login__roles" role="tablist" aria-label="选择登录角色">
        <button
          type="button"
          class="login__role"
          :class="{ 'login__role--active': role === 'VISITOR' }"
          @click="role = 'VISITOR'"
        >
          游客登录
        </button>
        <button
          type="button"
          class="login__role"
          :class="{ 'login__role--active': role === 'ADMIN' }"
          @click="role = 'ADMIN'"
        >
          管理员登录
        </button>
      </div>

      <form class="login__form" @submit.prevent="onSubmit">
        <label class="login__field">
          <span class="login__label">账号</span>
          <input
            v-model="username"
            class="login__input"
            type="text"
            autocomplete="username"
            placeholder="请输入账号"
          />
        </label>
        <label class="login__field">
          <span class="login__label">密码</span>
          <input
            v-model="password"
            class="login__input"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
          />
        </label>
        <button class="login__submit" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="login__hint">演示账号：游客 visitor01 / 123456，管理员 admin / 123456</p>
    </div>
  </section>
</template>

<style scoped>
.login {
  display: grid;
  place-items: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(135deg, #1d4ed8, #0ea5e9);
}

.login__card {
  width: 100%;
  max-width: 400px;
  padding: 36px 32px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 18px 48px rgba(15, 23, 42, 0.22);
}

.login__eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #2563eb;
}

.login__title {
  margin: 0 0 24px;
  font-size: 22px;
  color: #1f2937;
}

.login__roles {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-bottom: 20px;
}

.login__role {
  padding: 10px;
  border: 1px solid #e5e9f0;
  border-radius: 8px;
  background: #f8fafc;
  color: #475569;
  font-size: 14px;
  cursor: pointer;
}

.login__role--active {
  border-color: #2563eb;
  background: #2563eb;
  color: #fff;
}

.login__form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.login__field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.login__label {
  font-size: 13px;
  color: #475569;
}

.login__input {
  padding: 10px 12px;
  border: 1px solid #e5e9f0;
  border-radius: 8px;
  font-size: 14px;
  color: #1f2937;
}

.login__input:focus {
  outline: none;
  border-color: #2563eb;
}

.login__submit {
  margin-top: 4px;
  padding: 12px;
  border: 0;
  border-radius: 8px;
  background: #2563eb;
  color: #fff;
  font-size: 15px;
  cursor: pointer;
}

.login__submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.login__hint {
  margin: 20px 0 0;
  font-size: 12px;
  color: #94a3b8;
  text-align: center;
}
</style>
