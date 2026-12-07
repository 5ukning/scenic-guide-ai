<script setup lang="ts">
/**
 * A-10 节点与路段维护。
 *
 * 一页两签：节点（含三档讲解）与路段（含封闭 / 季节性开关）。两者共用同一批节点，
 * 分两个页签只是为了让运营改「这一段的里程」时不用先滚过 68 行节点。
 *
 * 口径提醒：
 * - 节点被路段或历史行程引用时删不掉，后端返回 400，页面直接把原因弹给用户；
 * - 三档讲解以 poi_note 为准，编辑时先拉 `/poi/{id}/notes` 预填，未填的档位不覆盖；
 * - 任何写操作后后端会失效图缓存，前台方案置灰立即生效。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { FormDialog, showToast } from '@/common'
import {
  POI_TYPES,
  createAdminEdge,
  createAdminPoi,
  deleteAdminEdge,
  deleteAdminPoi,
  getPoiNotes,
  listAdminEdge,
  listAdminPoi,
  updateAdminEdge,
  updateAdminPoi,
  type EdgeAdminItem,
  type EdgeSaveBody,
  type PoiAdminItem,
  type PoiSaveBody,
} from '@/api/guide'

const router = useRouter()

type Tab = 'poi' | 'edge'

/**
 * el-table 的插槽作用域行类型是 DefaultRow（Record<string, any>），
 * 模板里逐个加断言太吵；这里在函数入口统一收窄一次。
 */
type RawRow = Record<string, unknown>
const activeTab = ref<Tab>('poi')

const SURFACE_OPTIONS = [
  { label: '铺装', value: 'PAVED' },
  { label: '台阶', value: 'STEP' },
  { label: '土路', value: 'DIRT' },
  { label: '混合', value: 'MIXED' },
]

const ENTRY_GROUPS = [
  { label: '官方入口', value: 'OFFICIAL' },
  { label: '编外入口', value: 'EXTRA' },
]

// ==================== 节点列表 ====================

const poiRows = ref<PoiAdminItem[]>([])
const poiTotal = ref(0)
const poiCurrent = ref(1)
const poiSize = ref(10)
const poiLoading = ref(false)
const poiFilter = reactive({ keyword: '', type: '', status: '' })

async function loadPoi() {
  poiLoading.value = true
  try {
    const page = await listAdminPoi({
      keyword: poiFilter.keyword || undefined,
      type: poiFilter.type || undefined,
      status: poiFilter.status || undefined,
      current: poiCurrent.value,
      size: poiSize.value,
    })
    poiRows.value = page.records
    poiTotal.value = page.total
  } catch {
    // 请求层已统一提示
  } finally {
    poiLoading.value = false
  }
}

function resetPoiFilter() {
  poiFilter.keyword = ''
  poiFilter.type = ''
  poiFilter.status = ''
  poiCurrent.value = 1
  void loadPoi()
}

function onPoiPageChange(page: number) {
  poiCurrent.value = page
  void loadPoi()
}

function onPoiSizeChange(size: number) {
  poiSize.value = size
  poiCurrent.value = 1
  void loadPoi()
}

// ==================== 路段列表 ====================

const edgeRows = ref<EdgeAdminItem[]>([])
const edgeTotal = ref(0)
const edgeCurrent = ref(1)
const edgeSize = ref(10)
const edgeLoading = ref(false)
const edgeKeyword = ref('')

async function loadEdge() {
  edgeLoading.value = true
  try {
    const page = await listAdminEdge({
      keyword: edgeKeyword.value || undefined,
      current: edgeCurrent.value,
      size: edgeSize.value,
    })
    edgeRows.value = page.records
    edgeTotal.value = page.total
  } catch {
    // 请求层已统一提示
  } finally {
    edgeLoading.value = false
  }
}

function onEdgePageChange(page: number) {
  edgeCurrent.value = page
  void loadEdge()
}

function onEdgeSizeChange(size: number) {
  edgeSize.value = size
  edgeCurrent.value = 1
  void loadEdge()
}

/** 路段表单的起终点下拉：节点总量在百级，一次拉全比远程搜索省事。 */
const poiOptions = ref<{ label: string; value: number }[]>([])
const poiOptionsLoaded = ref(false)

async function ensurePoiOptions() {
  if (poiOptionsLoaded.value) return
  try {
    const page = await listAdminPoi({ current: 1, size: 100 })
    poiOptions.value = page.records.map((item) => ({
      label: `${item.nodeCode} ${item.name}`,
      value: item.id,
    }))
    poiOptionsLoaded.value = page.total <= page.records.length
  } catch {
    // 请求层已统一提示
  }
}

// ==================== 节点表单 ====================

const poiDialog = ref(false)
const poiSubmitting = ref(false)
const poiEditingId = ref<number | null>(null)
const poiForm = reactive({
  nodeCode: '',
  name: '',
  type: '观景',
  trail: '',
  area: '',
  elevM: null as number | null,
  lat: null as number | null,
  lng: null as number | null,
  coordStatus: '待标定',
  confidence: '中',
  entryGroup: '' as '' | 'OFFICIAL' | 'EXTRA',
  transfer: '',
  feature: '',
  noteLine: '',
  notePara: '',
  noteDeep: '',
  sortNo: 0,
  status: 'ENABLED' as 'ENABLED' | 'DISABLED',
})

const poiRules = {
  nodeCode: [{ required: true, message: '请输入节点编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入节点名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择节点类型', trigger: 'change' }],
}

const isEntryType = computed(() => poiForm.type === '入口')

function resetPoiForm() {
  poiForm.nodeCode = ''
  poiForm.name = ''
  poiForm.type = '观景'
  poiForm.trail = ''
  poiForm.area = ''
  poiForm.elevM = null
  poiForm.lat = null
  poiForm.lng = null
  poiForm.coordStatus = '待标定'
  poiForm.confidence = '中'
  poiForm.entryGroup = ''
  poiForm.transfer = ''
  poiForm.feature = ''
  poiForm.noteLine = ''
  poiForm.notePara = ''
  poiForm.noteDeep = ''
  poiForm.sortNo = 0
  poiForm.status = 'ENABLED'
}

function openCreatePoi() {
  poiEditingId.value = null
  resetPoiForm()
  poiDialog.value = true
}

async function openEditPoi(raw: RawRow) {
  const row = raw as unknown as PoiAdminItem
  poiEditingId.value = row.id
  resetPoiForm()
  poiForm.nodeCode = row.nodeCode
  poiForm.name = row.name
  poiForm.type = row.type
  poiForm.trail = row.trail ?? ''
  poiForm.area = row.area ?? ''
  poiForm.elevM = row.elevM ?? null
  poiForm.lat = row.lat ?? null
  poiForm.lng = row.lng ?? null
  poiForm.coordStatus = row.coordStatus ?? '待标定'
  poiForm.confidence = row.confidence ?? '中'
  poiForm.entryGroup = (row.entryGroup as '' | 'OFFICIAL' | 'EXTRA') ?? ''
  poiForm.transfer = row.transfer ?? ''
  poiForm.feature = row.feature ?? ''
  poiForm.status = (row.status as 'ENABLED' | 'DISABLED') ?? 'ENABLED'
  poiDialog.value = true
  // 三档讲解单独拉：poi_note 是权威来源，poi 内联列只是兜底
  try {
    const data = await getPoiNotes(row.id)
    for (const note of data.notes) {
      if (note.level === 1) poiForm.noteLine = note.text
      if (note.level === 2) poiForm.notePara = note.text
      if (note.level === 3) poiForm.noteDeep = note.text
    }
  } catch {
    // 拉不到就留空：保存时后端只覆盖非空档位，不会把已有文案冲掉
  }
}

async function submitPoi() {
  poiSubmitting.value = true
  try {
    const body: PoiSaveBody = {
      nodeCode: poiForm.nodeCode,
      name: poiForm.name,
      type: poiForm.type,
      trail: poiForm.trail || null,
      area: poiForm.area || null,
      elevM: poiForm.elevM,
      lat: poiForm.lat,
      lng: poiForm.lng,
      coordStatus: poiForm.coordStatus,
      confidence: poiForm.confidence,
      entryGroup: isEntryType.value && poiForm.entryGroup ? poiForm.entryGroup : null,
      transfer: isEntryType.value ? poiForm.transfer || null : null,
      feature: poiForm.feature || null,
      noteLine: poiForm.noteLine || null,
      notePara: poiForm.notePara || null,
      noteDeep: poiForm.noteDeep || null,
      sortNo: poiForm.sortNo,
      status: poiForm.status,
    }
    if (poiEditingId.value == null) {
      await createAdminPoi(body)
      showToast('节点已新增，前台立即可查', 'success')
    } else {
      await updateAdminPoi(poiEditingId.value, body)
      showToast('节点已保存，路线缓存已刷新', 'success')
    }
    poiDialog.value = false
    poiOptionsLoaded.value = false
    poiOptions.value = []
    await loadPoi()
  } catch {
    // 请求层已统一提示（含「编号已存在」等业务错误）
  } finally {
    poiSubmitting.value = false
  }
}

async function removePoi(raw: RawRow) {
  const row = raw as unknown as PoiAdminItem
  try {
    await ElMessageBox.confirm(
      `确定删除节点「${row.nodeCode} ${row.name}」吗？被路段或历史行程引用时会拒绝删除。`,
      '删除节点',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await deleteAdminPoi(row.id)
    showToast('已删除', 'success')
    poiOptionsLoaded.value = false
    poiOptions.value = []
    await loadPoi()
  } catch {
    // 请求层已提示「已被引用，请改为停用」
  }
}

// ==================== 路段表单 ====================

const edgeDialog = ref(false)
const edgeSubmitting = ref(false)
const edgeEditingId = ref<number | null>(null)
const edgeForm = reactive({
  fromPoiId: null as number | null,
  toPoiId: null as number | null,
  name: '',
  distanceM: 1000,
  ascentM: 0,
  descentM: 0,
  durationMin: 30,
  surface: 'MIXED' as 'PAVED' | 'STEP' | 'DIRT' | 'MIXED',
  difficulty: 2,
  seasonal: false,
  closed: false,
  closeReason: '',
  bidirectional: true,
  sourceNote: '',
})

const edgeRules = {
  fromPoiId: [{ required: true, message: '请选择起点', trigger: 'change' }],
  toPoiId: [{ required: true, message: '请选择终点', trigger: 'change' }],
  distanceM: [{ required: true, message: '请输入里程', trigger: 'blur' }],
  durationMin: [{ required: true, message: '请输入耗时', trigger: 'blur' }],
  sourceNote: [{ required: true, message: '请填写数据来源', trigger: 'blur' }],
}

function resetEdgeForm() {
  edgeForm.fromPoiId = null
  edgeForm.toPoiId = null
  edgeForm.name = ''
  edgeForm.distanceM = 1000
  edgeForm.ascentM = 0
  edgeForm.descentM = 0
  edgeForm.durationMin = 30
  edgeForm.surface = 'MIXED'
  edgeForm.difficulty = 2
  edgeForm.seasonal = false
  edgeForm.closed = false
  edgeForm.closeReason = ''
  edgeForm.bidirectional = true
  edgeForm.sourceNote = ''
}

function openCreateEdge() {
  edgeEditingId.value = null
  resetEdgeForm()
  edgeDialog.value = true
  void ensurePoiOptions()
}

function openEditEdge(raw: RawRow) {
  const row = raw as unknown as EdgeAdminItem
  edgeEditingId.value = row.id
  resetEdgeForm()
  edgeForm.fromPoiId = row.fromPoiId
  edgeForm.toPoiId = row.toPoiId
  edgeForm.name = row.name ?? ''
  edgeForm.distanceM = row.distanceM
  edgeForm.ascentM = row.ascentM ?? 0
  edgeForm.descentM = row.descentM ?? 0
  edgeForm.durationMin = row.durationMin
  edgeForm.surface = (row.surface as 'PAVED' | 'STEP' | 'DIRT' | 'MIXED') ?? 'MIXED'
  edgeForm.difficulty = row.difficulty ?? 2
  edgeForm.seasonal = Boolean(row.seasonal)
  edgeForm.closed = Boolean(row.closed)
  edgeForm.closeReason = row.closeReason ?? ''
  edgeForm.bidirectional = row.bidirectional !== false
  edgeForm.sourceNote = row.sourceNote ?? ''
  edgeDialog.value = true
  void ensurePoiOptions()
}

async function submitEdge() {
  if (edgeForm.fromPoiId == null || edgeForm.toPoiId == null) return
  edgeSubmitting.value = true
  try {
    const body: EdgeSaveBody = {
      fromPoiId: edgeForm.fromPoiId,
      toPoiId: edgeForm.toPoiId,
      name: edgeForm.name || null,
      distanceM: edgeForm.distanceM,
      ascentM: edgeForm.ascentM,
      descentM: edgeForm.descentM,
      durationMin: edgeForm.durationMin,
      surface: edgeForm.surface,
      difficulty: edgeForm.difficulty,
      seasonal: edgeForm.seasonal,
      closed: edgeForm.closed,
      closeReason: edgeForm.closed ? edgeForm.closeReason || null : null,
      bidirectional: edgeForm.bidirectional,
      sourceNote: edgeForm.sourceNote,
    }
    if (edgeEditingId.value == null) {
      await createAdminEdge(body)
      showToast('路段已新增', 'success')
    } else {
      await updateAdminEdge(edgeEditingId.value, body)
      showToast('路段已保存，路线缓存已刷新', 'success')
    }
    edgeDialog.value = false
    await loadEdge()
  } catch {
    // 请求层已统一提示（含「这两个节点之间已经有路段」）
  } finally {
    edgeSubmitting.value = false
  }
}

async function removeEdge(raw: RawRow) {
  const row = raw as unknown as EdgeAdminItem
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.fromName ?? row.fromPoiId} → ${row.toName ?? row.toPoiId}」这一段吗？被历史行程引用时会拒绝删除。`,
      '删除路段',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await deleteAdminEdge(row.id)
    showToast('已删除', 'success')
    await loadEdge()
  } catch {
    // 请求层已提示「改用实时状态标记 CLOSED」
  }
}

/** 一键开关封闭：常用操作不弹窗，点一下即改，改错再点回来。 */
async function toggleEdgeClosed(raw: RawRow) {
  const row = raw as unknown as EdgeAdminItem
  const next = !row.closed
  try {
    await updateAdminEdge(row.id, {
      fromPoiId: row.fromPoiId,
      toPoiId: row.toPoiId,
      name: row.name ?? null,
      distanceM: row.distanceM,
      ascentM: row.ascentM ?? 0,
      descentM: row.descentM ?? 0,
      durationMin: row.durationMin,
      surface: (row.surface as 'PAVED' | 'STEP' | 'DIRT' | 'MIXED') ?? 'MIXED',
      difficulty: row.difficulty ?? 2,
      seasonal: Boolean(row.seasonal),
      closed: next,
      closeReason: next ? (row.closeReason || '路段维护') : null,
      bidirectional: row.bidirectional !== false,
      sourceNote: row.sourceNote || '管理端维护',
    })
    showToast(next ? '已封闭，相关方案立即置灰' : '已开放', 'success')
    await loadEdge()
  } catch {
    // 请求层已统一提示
  }
}

onMounted(async () => {
  await loadPoi()
  await loadEdge()
})
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">节点与路段维护</span>
      <div class="spacer"></div>
    </div>

    <div class="tabs">
      <button
        class="tab"
        type="button"
        :class="{ on: activeTab === 'poi' }"
        @click="activeTab = 'poi'"
      >
        节点（{{ poiTotal }}）
      </button>
      <button
        class="tab"
        type="button"
        :class="{ on: activeTab === 'edge' }"
        @click="activeTab = 'edge'"
      >
        路段（{{ edgeTotal }}）
      </button>
    </div>

    <div class="scroll">
      <!-- 节点 -->
      <div v-show="activeTab === 'poi'" class="pane">
        <div class="filter-bar">
          <el-input
            v-model="poiFilter.keyword"
            placeholder="编号或名称"
            clearable
            class="filter-input"
            @keyup.enter="poiCurrent = 1; loadPoi()"
          />
          <el-select v-model="poiFilter.type" placeholder="全部类型" clearable class="filter-select">
            <el-option v-for="type in POI_TYPES" :key="type" :label="type" :value="type" />
          </el-select>
          <el-select v-model="poiFilter.status" placeholder="全部状态" clearable class="filter-select">
            <el-option label="启用" value="ENABLED" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
          <button class="btn sm outline" type="button" @click="poiCurrent = 1; loadPoi()">查询</button>
          <button class="btn sm ghost" type="button" @click="resetPoiFilter">重置</button>
          <div class="grow"></div>
          <button class="btn sm primary" type="button" @click="openCreatePoi">新增节点</button>
        </div>

        <el-table v-loading="poiLoading" :data="poiRows" row-key="id" border size="small">
          <el-table-column prop="nodeCode" label="编号" width="88" />
          <el-table-column prop="name" label="名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="type" label="类型" width="84" />
          <el-table-column prop="trail" label="登山道" min-width="130" show-overflow-tooltip />
          <el-table-column label="海拔" width="76" align="right">
            <template #default="{ row }">{{ row.elevM == null ? '—' : `${row.elevM} m` }}</template>
          </el-table-column>
          <el-table-column label="入口分组" width="88">
            <template #default="{ row }">
              {{ row.entryGroup === 'OFFICIAL' ? '官方' : row.entryGroup === 'EXTRA' ? '编外' : '—' }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="76">
            <template #default="{ row }">
              <el-tag :type="row.status === 'DISABLED' ? 'info' : 'success'" size="small">
                {{ row.status === 'DISABLED' ? '停用' : '启用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="132" align="center">
            <template #default="{ row }">
              <button class="link-btn" type="button" @click="openEditPoi(row)">编辑</button>
              <button class="link-btn danger" type="button" @click="removePoi(row)">删除</button>
            </template>
          </el-table-column>
          <template #empty>
            <p class="empty-text">没有符合条件的节点。</p>
          </template>
        </el-table>

        <el-pagination
          class="pager"
          layout="total, sizes, prev, pager, next"
          :total="poiTotal"
          :current-page="poiCurrent"
          :page-size="poiSize"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="onPoiPageChange"
          @size-change="onPoiSizeChange"
        />
      </div>

      <!-- 路段 -->
      <div v-show="activeTab === 'edge'" class="pane">
        <div class="filter-bar">
          <el-input
            v-model="edgeKeyword"
            placeholder="路段名称"
            clearable
            class="filter-input"
            @keyup.enter="edgeCurrent = 1; loadEdge()"
          />
          <button class="btn sm outline" type="button" @click="edgeCurrent = 1; loadEdge()">查询</button>
          <button
            class="btn sm ghost"
            type="button"
            @click="edgeKeyword = ''; edgeCurrent = 1; loadEdge()"
          >
            重置
          </button>
          <div class="grow"></div>
          <button class="btn sm primary" type="button" @click="openCreateEdge">新增路段</button>
        </div>

        <el-table v-loading="edgeLoading" :data="edgeRows" row-key="id" border size="small">
          <el-table-column label="起 → 止" min-width="190">
            <template #default="{ row }">
              {{ row.fromCode }} {{ row.fromName }} → {{ row.toCode }} {{ row.toName }}
            </template>
          </el-table-column>
          <el-table-column prop="name" label="路段名" min-width="110" show-overflow-tooltip />
          <el-table-column label="里程" width="86" align="right">
            <template #default="{ row }">{{ row.distanceM }} m</template>
          </el-table-column>
          <el-table-column label="爬升" width="76" align="right">
            <template #default="{ row }">{{ row.ascentM ?? 0 }} m</template>
          </el-table-column>
          <el-table-column label="耗时" width="76" align="right">
            <template #default="{ row }">{{ row.durationMin }} 分</template>
          </el-table-column>
          <el-table-column label="路面" width="70">
            <template #default="{ row }">
              {{ SURFACE_OPTIONS.find((item) => item.value === row.surface)?.label ?? '—' }}
            </template>
          </el-table-column>
          <el-table-column label="标记" min-width="120">
            <template #default="{ row }">
              <el-tag v-if="row.closed" type="danger" size="small">封闭</el-tag>
              <el-tag v-if="row.seasonal" type="warning" size="small">季节性</el-tag>
              <el-tag v-if="row.bidirectional === false" type="info" size="small">单向</el-tag>
              <span v-if="!row.closed && !row.seasonal && row.bidirectional !== false">—</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="176" align="center">
            <template #default="{ row }">
              <button class="link-btn" type="button" @click="openEditEdge(row)">编辑</button>
              <button class="link-btn" type="button" @click="toggleEdgeClosed(row)">
                {{ row.closed ? '开放' : '封闭' }}
              </button>
              <button class="link-btn danger" type="button" @click="removeEdge(row)">删除</button>
            </template>
          </el-table-column>
          <template #empty>
            <p class="empty-text">没有符合条件的路段。</p>
          </template>
        </el-table>

        <el-pagination
          class="pager"
          layout="total, sizes, prev, pager, next"
          :total="edgeTotal"
          :current-page="edgeCurrent"
          :page-size="edgeSize"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="onEdgePageChange"
          @size-change="onEdgeSizeChange"
        />
      </div>
    </div>

    <!-- 节点弹窗 -->
    <FormDialog
      v-model="poiDialog"
      :title="poiEditingId == null ? '新增节点' : '编辑节点'"
      :model="poiForm"
      :rules="poiRules"
      :loading="poiSubmitting"
      width="720px"
      class="poi-admin-dialog"
      @confirm="submitPoi"
    >
      <el-form-item label="节点编号" prop="nodeCode">
        <el-input v-model="poiForm.nodeCode" maxlength="8" show-word-limit placeholder="如 E1 / H3 / P1" />
      </el-form-item>
      <el-form-item label="节点名称" prop="name">
        <el-input v-model="poiForm.name" maxlength="64" show-word-limit />
      </el-form-item>
      <el-form-item label="节点类型" prop="type">
        <el-select v-model="poiForm.type" style="width: 100%">
          <el-option v-for="type in POI_TYPES" :key="type" :label="type" :value="type" />
        </el-select>
      </el-form-item>
      <el-form-item label="所属登山道">
        <el-input v-model="poiForm.trail" maxlength="64" placeholder="多值用英文分号分隔" />
      </el-form-item>
      <el-form-item label="所属景区">
        <el-input v-model="poiForm.area" maxlength="32" />
      </el-form-item>
      <el-form-item label="海拔（米）">
        <el-input-number v-model="poiForm.elevM" :precision="1" :step="10" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="坐标状态">
        <el-select v-model="poiForm.coordStatus" style="width: 100%">
          <el-option label="POI" value="POI" />
          <el-option label="实测" value="实测" />
          <el-option label="待标定" value="待标定" />
          <el-option label="待核实" value="待核实" />
        </el-select>
      </el-form-item>
      <template v-if="isEntryType">
        <el-form-item label="入口分组">
          <el-select v-model="poiForm.entryGroup" clearable placeholder="非入口留空" style="width: 100%">
            <el-option v-for="group in ENTRY_GROUPS" :key="group.value" :label="group.label" :value="group.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="到达方式">
          <el-input v-model="poiForm.transfer" maxlength="128" placeholder="如 地铁 8 号线梧桐山南站 D 口" />
        </el-form-item>
      </template>
      <el-form-item label="一句特征">
        <el-input v-model="poiForm.feature" maxlength="128" placeholder="入口选择页展示的一句话" />
      </el-form-item>
      <el-form-item label="一句话讲解">
        <el-input v-model="poiForm.noteLine" maxlength="64" show-word-limit type="textarea" :rows="1" />
      </el-form-item>
      <el-form-item label="一段话讲解">
        <el-input v-model="poiForm.notePara" maxlength="255" show-word-limit type="textarea" :rows="2" />
      </el-form-item>
      <el-form-item label="深度讲解">
        <el-input v-model="poiForm.noteDeep" type="textarea" :rows="4" placeholder="300 字以上，讲透来由与看点" />
      </el-form-item>
      <el-form-item label="排序号">
        <el-input-number v-model="poiForm.sortNo" :min="0" :max="999" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="poiForm.status">
          <el-radio-button value="ENABLED">启用</el-radio-button>
          <el-radio-button value="DISABLED">停用</el-radio-button>
        </el-radio-group>
      </el-form-item>
    </FormDialog>

    <!-- 路段弹窗 -->
    <FormDialog
      v-model="edgeDialog"
      :title="edgeEditingId == null ? '新增路段' : '编辑路段'"
      :model="edgeForm"
      :rules="edgeRules"
      :loading="edgeSubmitting"
      width="680px"
      class="poi-admin-dialog"
      @confirm="submitEdge"
    >
      <el-form-item label="起点" prop="fromPoiId">
        <el-select v-model="edgeForm.fromPoiId" filterable placeholder="选择节点" style="width: 100%">
          <el-option v-for="item in poiOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="终点" prop="toPoiId">
        <el-select v-model="edgeForm.toPoiId" filterable placeholder="选择节点" style="width: 100%">
          <el-option v-for="item in poiOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="路段名称">
        <el-input v-model="edgeForm.name" maxlength="64" placeholder="如 好汉坡" />
      </el-form-item>
      <el-form-item label="里程（米）" prop="distanceM">
        <el-input-number v-model="edgeForm.distanceM" :min="1" :step="50" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="爬升（米）">
        <el-input-number v-model="edgeForm.ascentM" :min="0" :step="10" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="下降（米）">
        <el-input-number v-model="edgeForm.descentM" :min="0" :step="10" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="耗时（分）" prop="durationMin">
        <el-input-number v-model="edgeForm.durationMin" :min="1" :step="5" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="路面">
        <el-select v-model="edgeForm.surface" style="width: 100%">
          <el-option v-for="item in SURFACE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="难度（1–5）">
        <el-input-number v-model="edgeForm.difficulty" :min="1" :max="5" :controls="false" style="width: 100%" />
      </el-form-item>
      <el-form-item label="季节性与封闭">
        <el-checkbox v-model="edgeForm.seasonal">季节性路段</el-checkbox>
        <el-checkbox v-model="edgeForm.closed">封闭</el-checkbox>
        <el-checkbox v-model="edgeForm.bidirectional">双向可通行</el-checkbox>
      </el-form-item>
      <el-form-item v-if="edgeForm.closed" label="封闭原因">
        <el-input v-model="edgeForm.closeReason" maxlength="128" placeholder="如 边坡塌方，抢修中" />
      </el-form-item>
      <el-form-item label="数据来源" prop="sourceNote">
        <el-input v-model="edgeForm.sourceNote" maxlength="255" placeholder="如 路段实测 / 05-路段与距离.md" />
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
.tabs {
  display: flex;
  gap: 6px;
  flex: none;
  margin: 6px 0 10px;
}

.tab {
  padding: 7px 16px;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: #fff;
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
}

.tab.on {
  border-color: var(--brand);
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-weight: 600;
}

.pane {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.filter-input {
  width: 180px;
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

<style>
/*
 * 弹窗表单多（节点含三档讲解 12 项），内容会顶出视口把底部按钮挤没。
 * 这里让弹窗正文自己滚，标题与按钮始终可见。非 scoped：el-dialog 被 teleport 到 body。
 */
.poi-admin-dialog .el-dialog__body {
  max-height: 62vh;
  overflow-y: auto;
  padding-right: 6px;
}
</style>
