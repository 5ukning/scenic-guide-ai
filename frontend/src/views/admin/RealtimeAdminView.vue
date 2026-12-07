<script setup lang="ts">
/**
 * A-11 实时状态维护。
 *
 * 运营在这里开 / 改 / 撤管制：封闭（CLOSED）、风险（RISK）、解除（NORMAL）。
 * 三条口径：
 * - 列表返回**全部**记录（含已失效），运营才能回头核对「上次那波封闭谁开的、什么时候撤的」；
 * - 封闭必须指明对象编号，否则不知道封哪一段，后端直接 400；
 * - 任何写操作后后端立刻失效图缓存，前台的方案置灰一分钟内生效。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { FormDialog, showToast } from '@/common'
import {
  createAdminRealtime,
  deleteAdminRealtime,
  listAdminRealtime,
  updateAdminRealtime,
  type RealtimeItem,
  type RealtimeSaveBody,
} from '@/api/guide'

const router = useRouter()

const TARGET_TYPES = [
  { label: '节点', value: 'POI' },
  { label: '路段', value: 'EDGE' },
  { label: '登山道', value: 'TRAIL' },
  { label: '入口', value: 'ENTRY' },
]

const STATUS_TEXT: Record<string, string> = {
  NORMAL: '正常',
  CLOSED: '封闭',
  RISK: '风险',
}

/** el-table 插槽作用域行是 DefaultRow，统一在函数入口收窄一次。 */
type RawRow = Record<string, unknown>

/** 列表状态：运营关心的是「现在到底生不生效」，不是数据库里存了什么。 */
type WindowState = 'ACTIVE' | 'PENDING' | 'EXPIRED' | 'OFF'

const rows = ref<RealtimeItem[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const loading = ref(false)
const filter = reactive({ targetType: '', status: '' })

async function load() {
  loading.value = true
  try {
    const page = await listAdminRealtime({
      targetType: filter.targetType || undefined,
      status: filter.status || undefined,
      current: current.value,
      size: size.value,
    })
    rows.value = page.records
    total.value = page.total
  } catch {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

function resetFilter() {
  filter.targetType = ''
  filter.status = ''
  current.value = 1
  void load()
}

function onPageChange(page: number) {
  current.value = page
  void load()
}

function onSizeChange(value: number) {
  size.value = value
  current.value = 1
  void load()
}

function windowStateOf(raw: RawRow): WindowState {
  const row = raw as unknown as RealtimeItem
  if (row.status === 'NORMAL') return 'OFF'
  const now = Date.now()
  const from = new Date(row.effectiveFrom).getTime()
  if (now < from) return 'PENDING'
  if (row.effectiveTo && now > new Date(row.effectiveTo).getTime()) return 'EXPIRED'
  return 'ACTIVE'
}

const WINDOW_TEXT: Record<WindowState, string> = {
  ACTIVE: '生效中',
  PENDING: '未生效',
  EXPIRED: '已失效',
  OFF: '已解除',
}

/** datetime-local 与 LocalDateTime 都认这个格式，不带时区后缀。 */
function nowText(offsetMinutes = 0): string {
  const date = new Date(Date.now() + offsetMinutes * 60_000)
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:00`
}

function fmtTime(value?: string | null): string {
  if (!value) return '长期'
  return value.replace('T', ' ').slice(0, 16)
}

// ==================== 表单 ====================

const dialog = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  targetType: 'TRAIL' as 'POI' | 'EDGE' | 'TRAIL' | 'ENTRY',
  targetCode: '',
  status: 'CLOSED' as 'NORMAL' | 'CLOSED' | 'RISK',
  title: '',
  detail: '',
  effectiveFrom: nowText(),
  effectiveTo: '',
})

const rules = {
  targetType: [{ required: true, message: '请选择对象类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  title: [{ required: true, message: '请填写提示标题', trigger: 'blur' }],
  effectiveFrom: [{ required: true, message: '请选择生效开始时间', trigger: 'change' }],
}

const needTargetCode = computed(() => form.status === 'CLOSED')

function resetForm() {
  form.targetType = 'TRAIL'
  form.targetCode = ''
  form.status = 'CLOSED'
  form.title = ''
  form.detail = ''
  form.effectiveFrom = nowText()
  form.effectiveTo = ''
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialog.value = true
}

function openEdit(raw: RawRow) {
  const row = raw as unknown as RealtimeItem
  editingId.value = row.id
  form.targetType = row.targetType
  form.targetCode = row.targetCode ?? ''
  form.status = row.status
  form.title = row.title
  form.detail = row.detail ?? ''
  form.effectiveFrom = row.effectiveFrom.slice(0, 19)
  form.effectiveTo = row.effectiveTo ? row.effectiveTo.slice(0, 19) : ''
  dialog.value = true
}

async function submit() {
  submitting.value = true
  try {
    const body: RealtimeSaveBody = {
      targetType: form.targetType,
      targetCode: form.targetCode || null,
      status: form.status,
      title: form.title,
      detail: form.detail || null,
      effectiveFrom: form.effectiveFrom,
      effectiveTo: form.effectiveTo || null,
    }
    if (editingId.value == null) {
      await createAdminRealtime(body)
      showToast('已发布，前台一分钟内生效', 'success')
    } else {
      await updateAdminRealtime(editingId.value, body)
      showToast('已保存', 'success')
    }
    dialog.value = false
    await load()
  } catch {
    // 请求层已统一提示（含「封闭必须指明对象编号」）
  } finally {
    submitting.value = false
  }
}

/** 解除：把 status 改 NORMAL，保留记录本身，便于事后核对。 */
async function lift(raw: RawRow) {
  const row = raw as unknown as RealtimeItem
  try {
    await ElMessageBox.confirm(`确定解除「${row.title}」吗？解除后前台不再提示。`, '解除管制', {
      type: 'warning',
      confirmButtonText: '解除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await updateAdminRealtime(row.id, {
      targetType: row.targetType,
      targetCode: row.targetCode ?? null,
      status: 'NORMAL',
      title: row.title,
      detail: row.detail ?? null,
      effectiveFrom: row.effectiveFrom.slice(0, 19),
      effectiveTo: row.effectiveTo ? row.effectiveTo.slice(0, 19) : null,
    })
    showToast('已解除', 'success')
    await load()
  } catch {
    // 请求层已统一提示
  }
}

async function remove(raw: RawRow) {
  const row = raw as unknown as RealtimeItem
  try {
    await ElMessageBox.confirm('删除后这条记录不再出现在任何列表里，确定删除吗？', '删除记录', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteAdminRealtime(row.id)
    showToast('已删除', 'success')
    await load()
  } catch {
    // 请求层已统一提示
  }
}

onMounted(load)
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">实时状态维护</span>
      <div class="spacer"></div>
    </div>

    <div class="scroll">
      <p class="hint">
        封闭会直接把相关路段从路网里摘掉，前台方案一并置灰；风险只做提示，不禁行。
        解除请用「解除」而不是删除，方便事后核对。
      </p>

      <div class="filter-bar">
        <el-select v-model="filter.targetType" placeholder="全部对象" clearable class="filter-select">
          <el-option v-for="item in TARGET_TYPES" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filter.status" placeholder="全部状态" clearable class="filter-select">
          <el-option label="封闭" value="CLOSED" />
          <el-option label="风险" value="RISK" />
          <el-option label="正常" value="NORMAL" />
        </el-select>
        <button class="btn sm outline" type="button" @click="current = 1; load()">查询</button>
        <button class="btn sm ghost" type="button" @click="resetFilter">重置</button>
        <div class="grow"></div>
        <button class="btn sm primary" type="button" @click="openCreate">新增管制</button>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" border size="small">
        <el-table-column label="对象" width="128">
          <template #default="{ row }">
            {{ TARGET_TYPES.find((item) => item.value === row.targetType)?.label ?? row.targetType }}
            <span class="code">{{ row.targetCode || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag
              :type="row.status === 'CLOSED' ? 'danger' : row.status === 'RISK' ? 'warning' : 'info'"
              size="small"
            >
              {{ STATUS_TEXT[row.status] ?? row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="detail" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="生效区间" min-width="188">
          <template #default="{ row }">
            {{ fmtTime(row.effectiveFrom) }} → {{ fmtTime(row.effectiveTo) }}
          </template>
        </el-table-column>
        <el-table-column label="当前" width="86">
          <template #default="{ row }">
            <span class="window-tag" :class="windowStateOf(row).toLowerCase()">
              {{ WINDOW_TEXT[windowStateOf(row)] }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="operator" label="录入人" width="100" show-overflow-tooltip />
        <el-table-column label="操作" width="176" align="center">
          <template #default="{ row }">
            <button class="link-btn" type="button" @click="openEdit(row)">编辑</button>
            <button v-if="row.status !== 'NORMAL'" class="link-btn" type="button" @click="lift(row)">
              解除
            </button>
            <button class="link-btn danger" type="button" @click="remove(row)">删除</button>
          </template>
        </el-table-column>
        <template #empty>
          <p class="empty-text">还没有任何管制记录。</p>
        </template>
      </el-table>

      <el-pagination
        class="pager"
        layout="total, sizes, prev, pager, next"
        :total="total"
        :current-page="current"
        :page-size="size"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="onPageChange"
        @size-change="onSizeChange"
      />
    </div>

    <FormDialog
      v-model="dialog"
      :title="editingId == null ? '新增管制' : '编辑管制'"
      :model="form"
      :rules="rules"
      :loading="submitting"
      width="620px"
      @confirm="submit"
    >
      <el-form-item label="对象类型" prop="targetType">
        <el-select v-model="form.targetType" style="width: 100%">
          <el-option v-for="item in TARGET_TYPES" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="对象编号">
        <el-input
          v-model="form.targetCode"
          maxlength="16"
          :placeholder="
            form.targetType === 'EDGE'
              ? '路段 ID'
              : form.targetType === 'TRAIL'
                ? '登山道名，如 泰山涧'
                : '节点编号，如 E1'
          "
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio-button value="CLOSED">封闭</el-radio-button>
          <el-radio-button value="RISK">风险</el-radio-button>
          <el-radio-button value="NORMAL">正常</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <p v-if="needTargetCode" class="form-tip">封闭必须指明对象编号，否则不知道封哪一段。</p>
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" maxlength="64" show-word-limit placeholder="如 泰山涧步道封闭" />
      </el-form-item>
      <el-form-item label="说明与依据">
        <el-input
          v-model="form.detail"
          type="textarea"
          :rows="2"
          maxlength="255"
          show-word-limit
          placeholder="写清依据来源与建议，如「气象台 18:00 发布雷雨大风黄色预警」"
        />
      </el-form-item>
      <el-form-item label="生效开始" prop="effectiveFrom">
        <el-date-picker
          v-model="form.effectiveFrom"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="选择开始时间"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="生效结束">
        <el-date-picker
          v-model="form.effectiveTo"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="留空表示长期有效"
          style="width: 100%"
        />
      </el-form-item>
    </FormDialog>
  </section>
</template>

<style scoped>

/* 管理端是表格页，960px 装不下 8 列（会横向滚掉「操作」列），这里放宽到 1160 */
@media (min-width: 960px) {
  .page {
    max-width: 1160px;
  }
}
.hint {
  margin: 6px 0 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--muted);
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.filter-select {
  width: 132px;
}

.grow {
  flex: 1;
}

.filter-bar .btn {
  width: auto;
  padding: 0 16px;
}

.code {
  margin-left: 4px;
  color: var(--muted);
  font-size: 12px;
}

.window-tag {
  font-size: 12px;
}

.window-tag.active {
  color: var(--danger);
  font-weight: 600;
}

.window-tag.pending {
  color: var(--brand-deep);
}

.window-tag.expired,
.window-tag.off {
  color: var(--muted);
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 4px 0 8px;
}

.empty-text {
  margin: 12px 0;
  color: var(--muted);
  font-size: 13px;
}

.form-tip {
  margin: -4px 0 10px 100px;
  font-size: 12px;
  color: var(--danger);
}

.link-btn {
  border: 0;
  background: none;
  color: var(--brand-deep);
  font-size: 13px;
  cursor: pointer;
  padding: 0 6px;
}

.link-btn.danger {
  color: var(--danger);
}
</style>
