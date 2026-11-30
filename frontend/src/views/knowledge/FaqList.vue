<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { FormDialog, TablePage } from '@/common'
import type { PageQuery, PageResult, TableColumn } from '@/common'
import {
  createFaq,
  deleteFaq,
  listFaqs,
  updateFaq,
  type FaqItem,
  type FaqSaveRequest,
} from '@/api/knowledge'

const tableRef = ref<{ reload: (resetPage?: boolean) => void } | null>(null)

const columns: TableColumn[] = [
  { prop: 'id', label: 'ID', width: 80 },
  { prop: 'question', label: '问题', minWidth: 200, showOverflowTooltip: true },
  { prop: 'answer', label: '答案', minWidth: 260, showOverflowTooltip: true },
  { prop: 'enabled', label: '状态', width: 90, slot: 'enabled' },
  { prop: 'actions', label: '操作', width: 150, align: 'center', slot: 'actions' },
]

function fetchFaqs(query: PageQuery): Promise<PageResult<FaqItem>> {
  return listFaqs({ current: query.current, size: query.size })
}

type FaqForm = { question: string; answer: string; enabled: boolean }

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive<FaqForm>({ question: '', answer: '', enabled: true })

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
    const payload: FaqSaveRequest = { ...form }
    if (editingId.value == null) {
      await createFaq(payload)
      ElMessage.success('新增成功')
    } else {
      await updateFaq(editingId.value, payload)
      ElMessage.success('保存成功')
    }
    dialogVisible.value = false
    tableRef.value?.reload()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: FaqItem) {
  await ElMessageBox.confirm(`确定删除「${row.question}」吗？`, '删除确认', { type: 'warning' })
  await deleteFaq(row.id)
  ElMessage.success('删除成功')
  tableRef.value?.reload()
}
</script>

<template>
  <TablePage ref="tableRef" :columns="columns" :request="fetchFaqs">
    <template #toolbar="{ reload }">
      <el-button type="primary" @click="openCreate">新增 FAQ</el-button>
      <el-button @click="reload(true)">刷新</el-button>
    </template>

    <template #enabled="{ row }">
      <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
    </template>

    <template #actions="{ row }">
      <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
      <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
    </template>
  </TablePage>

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
</template>
