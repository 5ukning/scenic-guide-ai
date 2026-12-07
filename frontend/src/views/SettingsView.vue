<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { clearRole, clearToken, showToast } from '@/common'
import { changePassword, getProfile, type ProfileData } from '@/api/account'

const router = useRouter()

const profile = ref<ProfileData | null>(null)
const loading = ref(true)

const roleLabels: Record<string, string> = {
  VISITOR: '游客',
  ADMIN: '管理员',
  OPERATOR: '运营员',
}
const roleLabel = computed(() => (profile.value ? roleLabels[profile.value.role] ?? profile.value.role : '-'))
const isAdmin = computed(() => profile.value?.role === 'ADMIN' || profile.value?.role === 'OPERATOR')

const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const submitting = ref(false)

onMounted(async () => {
  try {
    profile.value = await getProfile()
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
})

async function submitPassword() {
  if (submitting.value) return
  if (!form.oldPassword) {
    showToast('请输入原密码', 'warning')
    return
  }
  if (form.newPassword.length < 6) {
    showToast('新密码至少 6 位', 'warning')
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    showToast('两次输入的新密码不一致', 'warning')
    return
  }
  submitting.value = true
  try {
    await changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    showToast('密码修改成功，请重新登录', 'success')
    logout()
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    submitting.value = false
  }
}

function logout() {
  clearToken()
  clearRole()
  showToast('已退出登录', 'success')
  router.replace('/login')
}
</script>

<template>
  <section class="page settings-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.back()">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <span class="title">账号设置</span>
      <span class="placeholder"></span>
    </div>

    <div class="settings-body">
      <div class="settings-card">
        <div class="settings-avatar">
          <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
        </div>
        <div class="settings-user">
          <h3>{{ loading ? '加载中…' : profile?.username ?? '未获取到账号' }}</h3>
          <p>
            <span class="role-chip">{{ roleLabel }}</span>
            <span v-if="profile?.createdAt">注册于 {{ profile.createdAt.slice(0, 10) }}</span>
          </p>
        </div>
      </div>

      <!-- 手机端没有侧栏，行程与清单从这里进 -->
      <div v-if="!isAdmin" class="trip-entry">
        <button class="trip-entry-btn" type="button" @click="router.push('/trips')">
          <span class="trip-entry-label">我的行程</span>
          <span class="trip-entry-hint">版本记录 · 下次清单 ›</span>
        </button>
      </div>

      <div class="section-title">修改密码</div>
      <div class="kb-form-field">
        <label>原密码</label>
        <input v-model="form.oldPassword" type="password" placeholder="请输入当前密码" autocomplete="current-password" />
      </div>
      <div class="kb-form-field">
        <label>新密码</label>
        <input v-model="form.newPassword" type="password" placeholder="至少 6 位" autocomplete="new-password" />
      </div>
      <div class="kb-form-field">
        <label>确认新密码</label>
        <input v-model="form.confirmPassword" type="password" placeholder="再次输入新密码" autocomplete="new-password" />
      </div>
      <button class="btn primary" type="button" :disabled="submitting" @click="submitPassword">
        {{ submitting ? '提交中…' : '保存新密码' }}
      </button>

      <p class="settings-note">{{ isAdmin ? '退出后需重新登录才能继续管理景区数据' : '退出后需要重新登录才能继续使用景区导览' }}</p>
      <button class="logout-btn" type="button" @click="logout">退出登录</button>
    </div>
  </section>
</template>

<style scoped>
/* 手机端没有侧栏，从账号设置进「我的行程」 */
.trip-entry {
  margin-bottom: 14px;
}

.trip-entry-btn {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: auto;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
  cursor: pointer;
}

.trip-entry-label {
  font-size: 14px;
  font-weight: 500;
  color: var(--text);
}

.trip-entry-hint {
  font-size: 11.5px;
  color: var(--muted);
}
</style>
