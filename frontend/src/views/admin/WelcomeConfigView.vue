<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'
import { getWelcomeDetail, updateWelcomeDetail } from '@/api/admin'

const router = useRouter()

// 三项文案均落库 system_config（welcome_message / welcome_first_tip / welcome_disclaimer）
const welcome = ref('')
const firstTip = ref('')
const disclaimer = ref('')
const saving = ref(false)

onMounted(async () => {
  try {
    const data = await getWelcomeDetail()
    welcome.value = data.welcomeMessage
    firstTip.value = data.firstTip
    disclaimer.value = data.disclaimer
  } catch {
    // 拉取失败保持空表单，提示由请求层统一处理
  }
})

async function save() {
  if (saving.value) return
  if (!welcome.value.trim() || !firstTip.value.trim() || !disclaimer.value.trim()) {
    showToast('三项文案都不能为空', 'warning')
    return
  }
  saving.value = true
  try {
    await updateWelcomeDetail({
      welcomeMessage: welcome.value.trim(),
      firstTip: firstTip.value.trim(),
      disclaimer: disclaimer.value.trim(),
    })
    showToast('保存成功', 'success')
    router.push('/admin')
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="page narrow-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">欢迎语配置</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <p class="route-hint">三项文案保存后立即生效：欢迎语用于对话页，首次提示与免责声明用于欢迎页。</p>
      <div class="kb-form-field">
        <label>对话页欢迎语</label>
        <textarea v-model="welcome" maxlength="200" placeholder="你好，让我带你逛景区吧"></textarea>
      </div>
      <div class="kb-form-field">
        <label>欢迎页首次使用提示</label>
        <textarea v-model="firstTip" maxlength="200"></textarea>
      </div>
      <div class="kb-form-field">
        <label>欢迎页免责声明</label>
        <textarea v-model="disclaimer" maxlength="300"></textarea>
      </div>
    </div>
    <button class="btn primary" type="button" :disabled="saving" @click="save">
      {{ saving ? '保存中…' : '保存配置' }}
    </button>
  </section>
</template>
