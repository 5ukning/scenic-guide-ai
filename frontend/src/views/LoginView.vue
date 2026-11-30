<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { adminLogin, visitorLogin, type LoginData } from '@/api/auth'
import { applyLoginData } from '@/common/permission'

const route = useRoute()
const router = useRouter()

type LoginRole = 'VISITOR' | 'ADMIN'

const role = ref<LoginRole>('VISITOR')
const loading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

/**
 * 登录成功后跳转目标：
 * - 优先使用守卫带回来的 redirect；
 * - 管理员只允许回到后台路由，避免被守卫以「角色不匹配」拦在游客页；
 * - 无 redirect 时按角色落默认页（游客首页 / 管理员 FAQ 管理，概览落地后改回 /admin）。
 */
function redirectTarget(): string {
  const redirect = route.query.redirect
  const fallback = role.value === 'ADMIN' ? '/admin/faqs' : '/home'
  if (typeof redirect !== 'string' || !redirect.startsWith('/') || redirect.startsWith('//')) {
    return fallback
  }
  if (role.value === 'ADMIN' && !redirect.startsWith('/admin')) {
    return '/admin/faqs'
  }
  return redirect
}

async function handleSubmit() {
  if (loading.value || !formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const payload = { username: form.username.trim(), password: form.password }
    const data: LoginData =
      role.value === 'ADMIN' ? await adminLogin(payload) : await visitorLogin(payload)
    applyLoginData(data)
    ElMessage.success('登录成功')
    await router.replace(redirectTarget())
  } catch {
    // 登录失败（401 账号或密码错误等）已由请求层统一 toast，这里仅拦截未捕获异常
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="login-page">
    <div class="login-card">
      <header class="login-card__head">
        <h1 class="login-card__title">登录</h1>
        <p class="login-card__subtitle">景区智能导览客服系统</p>
      </header>

      <el-radio-group v-model="role" class="login-card__role">
        <el-radio-button value="VISITOR">游客</el-radio-button>
        <el-radio-button value="ADMIN">管理员</el-radio-button>
      </el-radio-group>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @keyup.enter="handleSubmit"
      >
        <el-form-item label="账号" prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入账号"
            autocomplete="username"
            clearable
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            autocomplete="current-password"
            show-password
          />
        </el-form-item>
        <el-button
          class="login-card__submit"
          type="primary"
          :loading="loading"
          @click="handleSubmit"
        >
          登录
        </el-button>
      </el-form>

      <p class="login-card__hint">演示账号 · 游客 visitor01 · 管理员 admin（密码均为 123456）</p>
    </div>
  </section>
</template>

<style scoped>
.login-page {
  display: grid;
  place-items: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(160deg, #1d4ed8 0%, #0ea5e9 100%);
}

.login-card {
  width: 100%;
  max-width: 400px;
  padding: 32px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.24);
}

.login-card__head {
  margin-bottom: 20px;
  text-align: center;
}

.login-card__title {
  margin: 0 0 6px;
  font-size: 24px;
  color: #1f2937;
}

.login-card__subtitle {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}

.login-card__role {
  display: flex;
  width: 100%;
  margin-bottom: 20px;
}

.login-card__role :deep(.el-radio-button) {
  flex: 1;
}

.login-card__role :deep(.el-radio-button__inner) {
  width: 100%;
}

.login-card__submit {
  width: 100%;
}

.login-card__hint {
  margin: 16px 0 0;
  font-size: 12px;
  color: #94a3b8;
  text-align: center;
}
</style>
