<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'

const router = useRouter()

// 展示数据；正式欢迎语配置见 GET/PUT /api/admin/config/welcome
const welcome = ref('你好，让我带你逛景区吧')
const firstTip = ref('选择感兴趣的主题，为你生成专属游览路线。')
const disclaimer = ref('AI 回答仅供参考，游玩信息以景区现场公告为准。')

function save() {
  showToast('保存成功', 'success')
  router.push('/admin')
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">欢迎语配置</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <div class="kb-form-field">
        <label>首页欢迎语</label>
        <textarea v-model="welcome"></textarea>
      </div>
      <div class="kb-form-field">
        <label>首次使用提示</label>
        <textarea v-model="firstTip"></textarea>
      </div>
      <div class="kb-form-field">
        <label>免责声明</label>
        <textarea v-model="disclaimer"></textarea>
      </div>
    </div>
    <button class="btn primary" type="button" @click="save">保存配置</button>
  </section>
</template>
