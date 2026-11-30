<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { FormDialog, showToast } from '@/common'
import {
  createFaq,
  deleteFaq,
  listFaqs,
  updateFaq,
  type FaqItem,
  type FaqSaveRequest,
} from '@/api/knowledge'

const router = useRouter()

type KbTab = 'doc' | 'faq'
const activeTab = ref<KbTab>('doc')

// 文档列表为展示数据；正式文档管理见 M1 文档接口
const docs = [
  { ext: 'PDF', name: '景区游览须知.pdf', meta: '2.4 MB · 128 切片 · 已索引' },
  { ext: 'MD', name: '景点讲解词.md', meta: '86 KB · 96 切片 · 已索引' },
  { ext: 'TXT', name: '常见问题汇总.txt', meta: '12 KB · 56 条 FAQ · 已索引' },
  { ext: 'PDF', name: '路线导览手册.pdf', meta: '5.1 MB · 68 切片 · 已索引' },
]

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
        <div><strong>12</strong><span>文档</span></div>
        <div><strong>348</strong><span>切片</span></div>
        <div><strong>{{ faqEnabledCount || 56 }}</strong><span>FAQ</span></div>
      </div>
      <div class="kb-actions">
        <button class="btn outline" type="button" @click="showToast('上传文档')">上传文档</button>
      </div>
      <div class="route-section-title" style="margin-top: 0">文档列表</div>
      <div v-for="doc in docs" :key="doc.name" class="kb-doc" @click="router.push('/admin/kb/edit')">
        <div class="kb-icon">{{ doc.ext }}</div>
        <div class="kb-info">
          <h4>{{ doc.name }}</h4>
          <p>{{ doc.meta }}</p>
        </div>
        <span style="color: #a0a6ad">›</span>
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
        <button class="btn outline" type="button" @click="showToast('批量导入 FAQ')">批量导入</button>
      </div>
      <div class="route-section-title" style="margin-top: 0">FAQ 列表</div>
      <div v-if="faqLoading" class="empty" style="padding: 30px 0"><p style="font-size: 14px">加载中…</p></div>
      <div v-else-if="faqs.length === 0" class="empty" style="padding: 30px 0">
        <p style="font-size: 14px; color: var(--muted)">暂无 FAQ，点击上方「新增 FAQ」添加</p>
      </div>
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
