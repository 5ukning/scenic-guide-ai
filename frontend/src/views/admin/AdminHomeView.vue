<script setup lang="ts">
import { useRouter } from 'vue-router'
import { clearRole, clearToken, showToast } from '@/common'

const router = useRouter()

// 管理端退出：无状态 JWT，前端清 token 与会话状态即可（契约 POST /api/admin/logout 为空实现）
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
      <button class="icon-btn" type="button" aria-label="退出到登录页" @click="logout">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">管理后台</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <div class="admin-welcome">
        <h2>管理员，你好</h2>
        <p>管理景区知识库、导览配置与运营数据</p>
      </div>
      <div class="admin-grid">
        <div class="admin-card" @click="router.push('/admin/kb')">
          <svg viewBox="0 0 24 24"><path d="M4 5h16v14H4zM8 5v14M12 9h5M12 13h5" /></svg>
          <h4>知识库管理</h4>
          <p>文档、切片与 FAQ</p>
        </div>
        <div class="admin-card" @click="router.push('/admin/route-config')">
          <svg viewBox="0 0 24 24"><path d="M5 19V7l7-4 7 4v12M9 19v-6h6v6" /></svg>
          <h4>路线配置</h4>
          <p>推荐路线与讲解重点</p>
        </div>
        <div class="admin-card" @click="router.push('/admin/poi')">
          <svg viewBox="0 0 24 24">
            <path d="M12 3.5 4 8v8l8 4.5 8-4.5V8l-8-4.5z" />
            <path d="M4 8l8 4.5L20 8" />
            <path d="M12 12.5V21" />
          </svg>
          <h4>节点与路段</h4>
          <p>节点讲解与路段封闭</p>
        </div>
        <div class="admin-card" @click="router.push('/admin/realtime')">
          <svg viewBox="0 0 24 24">
            <path d="M12 4v3M12 17v3M4 12h3M17 12h3" />
            <circle cx="12" cy="12" r="3.5" />
          </svg>
          <h4>实时状态</h4>
          <p>封闭、天气与临时管制</p>
        </div>
        <div class="admin-card" @click="router.push('/admin/welcome-config')">
          <svg viewBox="0 0 24 24"><path d="M4 5h16v12H8l-4 3z" /><path d="M8 10h8M8 13h5" /></svg>
          <h4>欢迎语配置</h4>
          <p>首页引导文案设置</p>
        </div>
        <div class="admin-card" @click="router.push('/admin/stats')">
          <svg viewBox="0 0 24 24"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2" /></svg>
          <h4>运营统计</h4>
          <p>人次、热门问题与满意度</p>
        </div>
        <div class="admin-card" @click="router.push('/settings')">
          <svg viewBox="0 0 24 24">
            <circle cx="12" cy="8" r="4" />
            <path d="M4 21a8 8 0 0 1 16 0" />
          </svg>
          <h4>账号设置</h4>
          <p>账号信息与修改密码</p>
        </div>
      </div>
    </div>
  </section>
</template>
