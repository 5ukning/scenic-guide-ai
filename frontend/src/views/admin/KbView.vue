<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { FormDialog, showToast } from '@/common'
import {
  createFaq,
  deleteFaq,
  importFaqs,
  listDocuments,
  listFaqs,
  updateFaq,
  uploadDocument,
  type DocumentItem,
  type FaqItem,
  type FaqSaveRequest,
} from '@/api/knowledge'

const router = useRouter()

type KbTab = 'doc' | 'faq'
const activeTab = ref<KbTab>('doc')

// 文档列表（对接 GET /api/knowledge/documents）
const docs = ref<DocumentItem[]>([])
const docLoading = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)
const uploading = ref(false)

const docChunkCount = computed(() => docs.value.reduce((sum, doc) => sum + (doc.chunkCount ?? 0), 0))

async function loadDocuments() {
  docLoading.value = true
  try {
    const page = await listDocuments({ current: 1, size: 100 })
    docs.value = page.records
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    docLoading.value = false
  }
}

function docMeta(doc: DocumentItem): string {
  const statusText = doc.status === 'READY' ? '已索引' : doc.status === 'FAILED' ? '解析失败' : '待解析'
  const category = doc.category ? `${doc.category} · ` : ''
  return `${category}${doc.chunkCount} 切片 · ${statusText}`
}

function pickFile() {
  fileInputRef.value?.click()
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || uploading.value) return
  uploading.value = true
  try {
    const result = await uploadDocument({ file })
    showToast(`上传成功，生成 ${result.chunkCount} 个切片`, 'success')
    await loadDocuments()
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    uploading.value = false
  }
}

// FAQ 真实数据（对接 GET/POST/PUT/DELETE /api/knowledge/faqs）
const faqs = ref<FaqItem[]>([])
const faqLoading = ref(false)

const faqEnabledCount = computed(() => faqs.value.filter((item) => item.enabled).length)

async function loadFaqs() {
  faqLoading.value = true
  try {
    const page = await listFaqs({ current: 1, size: 100 })
    faqs.value = page.records
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    faqLoading.value = false
  }
}

function switchTab(tab: KbTab) {
  activeTab.value = tab
  if (tab === 'faq') loadFaqs()
}

// FAQ 批量导入：txt 每行「问题<TAB>答案」，与后端 /knowledge/faqs/import 一致
const faqFileInputRef = ref<HTMLInputElement | null>(null)
const importing = ref(false)

function pickFaqFile() {
  faqFileInputRef.value?.click()
}

async function handleFaqFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || importing.value) return
  importing.value = true
  try {
    const result = await importFaqs(file)
    showToast(`导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`, 'success')
    if (result.errors.length) {
      await ElMessageBox.alert(
        result.errors.slice(0, 20).join('\n'),
        `导入失败明细（共 ${result.errors.length} 条）`,
        { confirmButtonText: '知道了' },
      ).catch(() => undefined)
    }
    await loadFaqs()
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    importing.value = false
  }
}

onMounted(() => {
  loadDocuments()
  // FAQ 预加载：文档 tab 的统计卡片需要 FAQ 启用数
  loadFaqs()
})

// 新增 / 编辑弹窗
const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ question: '', answer: '', enabled: true })

const rules = {
  question: [{ required: true, message: '请输入问题', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }],
}

function openCreate() {
  editingId.value = null
  form.question = ''
  form.answer = ''
  form.enabled = true
  dialogVisible.value = true
}

function openEdit(row: FaqItem) {
  editingId.value = row.id
  form.question = row.question
  form.answer = row.answer
  form.enabled = row.enabled
  dialogVisible.value = true
}

async function handleConfirm() {
  submitting.value = true
  try {
    const payload: FaqSaveRequest = {
      question: form.question,
      answer: form.answer,
      enabled: form.enabled,
    }
    if (editingId.value == null) {
      await createFaq(payload)
      showToast('新增成功', 'success')
    } else {
      await updateFaq(editingId.value, payload)
      showToast('保存成功', 'success')
    }
    dialogVisible.value = false
    await loadFaqs()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: FaqItem) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.question}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    // 用户取消删除：ElMessageBox.confirm 拒绝，直接返回，不进入删除流程
    return
  }
  await deleteFaq(row.id)
  showToast('删除成功', 'success')
  await loadFaqs()
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">知识库管理</span>
      <div class="spacer"></div>
    </div>

    <div class="kb-tabs">
      <button class="kb-tab" type="button" :class="{ active: activeTab === 'doc' }" @click="switchTab('doc')">文档管理</button>
      <button class="kb-tab" type="button" :class="{ active: activeTab === 'faq' }" @click="switchTab('faq')">FAQ 管理</button>
    </div>

    <!-- 文档管理 -->
    <div v-if="activeTab === 'doc'" class="scroll">
      <div class="kb-stat">
        <div><strong>{{ docs.length }}</strong><span>文档</span></div>
        <div><strong>{{ docChunkCount }}</strong><span>切片</span></div>
        <div><strong>{{ faqEnabledCount }}</strong><span>FAQ</span></div>
      </div>
      <div class="kb-actions">
        <input
          ref="fileInputRef"
          type="file"
          accept=".txt,.md,.pdf"
          style="display: none"
          @change="handleFileChange"
        />
        <button class="btn outline" type="button" :disabled="uploading" @click="pickFile">
          {{ uploading ? '上传中…' : '上传文档' }}
        </button>
      </div>
      <div class="route-section-title" style="margin-top: 0">文档列表</div>
      <div v-if="docLoading" class="empty" style="padding: 30px 0"><p style="font-size: 14px">加载中…</p></div>
      <div v-else-if="docs.length === 0" class="empty" style="padding: 30px 0">
        <p style="font-size: 14px; color: var(--muted)">暂无文档，点击上方「上传文档」添加</p>
      </div>
      <div class="kb-grid">
        <div
          v-for="doc in docs"
          :key="doc.id"
          class="kb-doc"
          @click="router.push(`/admin/kb/edit?id=${doc.id}`)"
        >
          <div class="kb-icon">{{ doc.fileType.toUpperCase() }}</div>
          <div class="kb-info">
            <h4>{{ doc.title }}</h4>
            <p>{{ docMeta(doc) }}</p>
          </div>
          <span style="color: #a0a6ad">›</span>
        </div>
      </div>
    </div>

    <!-- FAQ 管理 -->
    <div v-else class="scroll">
      <div class="kb-stat">
        <div><strong>{{ faqs.length }}</strong><span>FAQ 总数</span></div>
        <div><strong>{{ faqEnabledCount }}</strong><span>已启用</span></div>
        <div><strong>{{ faqs.length - faqEnabledCount }}</strong><span>已停用</span></div>
      </div>
      <div class="kb-actions">
        <button class="btn outline" type="button" @click="openCreate">新增 FAQ</button>
        <input
          ref="faqFileInputRef"
          type="file"
          accept=".txt"
          style="display: none"
          @change="handleFaqFileChange"
        />
        <button class="btn outline" type="button" :disabled="importing" @click="pickFaqFile">
          {{ importing ? '导入中…' : '批量导入' }}
        </button>
      </div>
      <div class="route-section-title" style="margin-top: 0">FAQ 列表</div>
      <div v-if="faqLoading" class="empty" style="padding: 30px 0"><p style="font-size: 14px">加载中…</p></div>
      <div v-else-if="faqs.length === 0" class="empty" style="padding: 30px 0">
        <p style="font-size: 14px; color: var(--muted)">暂无 FAQ，点击上方「新增 FAQ」添加</p>
      </div>
      <div class="kb-grid">
        <div v-for="faq in faqs" :key="faq.id" class="faq-item" @click="openEdit(faq)">
          <h4>{{ faq.question }}</h4>
          <p>{{ faq.answer }}</p>
          <div class="faq-meta">
            <span>{{ faq.enabled ? '启用' : '停用' }}</span>
            <span @click.stop="openEdit(faq)">编辑</span>
            <span style="cursor: pointer" @click.stop="handleDelete(faq)">删除</span>
          </div>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增 FAQ' : '编辑 FAQ'"
      :model="form"
      :rules="rules"
      :loading="submitting"
      @confirm="handleConfirm"
    >
      <el-form-item label="问题" prop="question">
        <el-input v-model="form.question" maxlength="500" show-word-limit />
      </el-form-item>
      <el-form-item label="答案" prop="answer">
        <el-input v-model="form.answer" type="textarea" :rows="4" />
      </el-form-item>
      <el-form-item label="启用" prop="enabled">
        <el-switch v-model="form.enabled" />
      </el-form-item>
    </FormDialog>
  </section>
</template>
