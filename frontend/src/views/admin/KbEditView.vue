<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '@/common'
import { deleteDocument, getDocument, updateDocument, type DocumentDetail } from '@/api/knowledge'

const route = useRoute()
const router = useRouter()

const documentId = Number(route.query.id)
const detail = ref<DocumentDetail | null>(null)
const title = ref('')
const saving = ref(false)

const sliceStatus = computed(() => {
  const doc = detail.value
  if (!doc) return '-'
  const status = doc.status === 'READY' ? '已索引' : doc.status === 'FAILED' ? '解析失败' : '待解析'
  return `${doc.chunks?.length ?? 0} 个切片 · ${status}`
})

const content = computed(() =>
  (detail.value?.chunks ?? []).map((chunk) => chunk.content).join('\n\n') || '（无切片内容）',
)

onMounted(async () => {
  if (!documentId) {
    showToast('缺少文档 ID', 'error')
    router.replace('/admin/kb')
    return
  }
  try {
    detail.value = await getDocument(documentId)
    title.value = detail.value.title
  } catch {
    router.replace('/admin/kb')
  }
})

async function save() {
  if (!documentId || saving.value) return
  saving.value = true
  try {
    await updateDocument(documentId, { title: title.value })
    showToast('保存成功', 'success')
    router.push('/admin/kb')
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    saving.value = false
  }
}

async function remove() {
  if (!documentId) return
  if (!window.confirm(`确定删除「${title.value}」及其全部切片吗？删除后不可恢复。`)) return
  try {
    await deleteDocument(documentId)
    showToast('已删除', 'success')
    router.push('/admin/kb')
  } catch {
    // 请求失败已由请求层统一提示
  }
}
</script>

<template>
  <section class="page narrow-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin/kb')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">编辑文档</span>
      <div class="spacer"></div>
    </div>
    <div v-if="detail" class="scroll">
      <div class="kb-form-field">
        <label>文档标题</label>
        <input v-model="title" />
      </div>
      <div class="kb-form-field">
        <label>切片状态</label>
        <input :value="sliceStatus" readonly />
      </div>
      <div class="kb-form-field">
        <label>文档内容（只读，按切片顺序展示）</label>
        <textarea :value="content" readonly rows="8"></textarea>
      </div>
    </div>
    <button class="btn primary" type="button" :disabled="saving" @click="save">
      {{ saving ? '保存中…' : '保存修改' }}
    </button>
    <button class="btn outline danger" type="button" style="margin-top: 10px" @click="remove">删除文档</button>
  </section>
</template>
