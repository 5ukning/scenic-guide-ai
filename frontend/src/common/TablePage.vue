<script setup lang="ts" generic="Row extends Record<string, unknown> = Record<string, unknown>">
import { computed, onMounted, ref, type Ref } from 'vue'
import SearchBar from './SearchBar.vue'
import TablePagination from './TablePagination.vue'
import type { PageQuery, PageResult, SearchItem, SearchValues, TableColumn } from './types'

/**
 * 表格页：搜索栏 + 表格 + 分页三件套，一步对接后端 PageResult。
 *
 * 设计取舍：分页与筛选的字段名（current / size）由组件内部统一传给 request，
 * 调用方只关心「查询条件 + 请求函数」，避免各模块各自拼查询参数。
 */
const props = withDefaults(
  defineProps<{
    columns: TableColumn[]
    /** 分页查询函数，入参已含 current / size 与搜索条件 */
    request: (query: PageQuery) => Promise<PageResult<Row>>
    searchItems?: SearchItem[]
    rowKey?: string
    /** 是否显示多选列 */
    selection?: boolean
    /** 是否显示序号列 */
    showIndex?: boolean
    /** 挂载后是否立即查询 */
    immediate?: boolean
    pageSizes?: number[]
    defaultSize?: number
    emptyText?: string
    stripe?: boolean
    showPagination?: boolean
    maxHeight?: number | string
  }>(),
  {
    searchItems: () => [],
    rowKey: 'id',
    selection: false,
    showIndex: false,
    immediate: true,
    pageSizes: () => [10, 20, 50, 100],
    defaultSize: 10,
    emptyText: '暂无数据',
    stripe: true,
    showPagination: true,
    maxHeight: undefined,
  },
)

const emit = defineEmits<{
  loaded: [result: PageResult<Row>]
  error: [error: unknown]
  'selection-change': [rows: Row[]]
  search: [values: SearchValues]
  reset: []
}>()

const loading = ref(false)
const rows = ref([]) as Ref<Row[]>
const total = ref(0)
const current = ref(1)
const size = ref(props.defaultSize)
const searchValues = ref<SearchValues>({})
const selectionRows = ref([]) as Ref<Row[]>

const query = computed<PageQuery>(() => ({
  ...searchValues.value,
  current: current.value,
  size: size.value,
}))

async function fetchData(): Promise<void> {
  loading.value = true
  try {
    const result = await props.request(query.value)
    rows.value = (result.records ?? []) as Row[]
    total.value = result.total ?? 0
    current.value = result.current ?? current.value
    size.value = result.size ?? size.value
    emit('loaded', result)
  } catch (error) {
    // 请求层已统一提示错误，这里只向外抛出，保证表格不展示过期数据
    emit('error', error)
  } finally {
    loading.value = false
  }
}

/** 重新查询；resetPage 为 true 时回到第一页（新增/删除后的常用场景）。 */
async function reload(resetPage = false): Promise<void> {
  if (resetPage) current.value = 1
  await fetchData()
}

function handleSearch(values: SearchValues): void {
  searchValues.value = { ...values }
  current.value = 1
  emit('search', { ...values })
  void fetchData()
}

function handleReset(): void {
  searchValues.value = {}
  current.value = 1
  emit('reset')
  void fetchData()
}

function handlePageChange(payload: { current: number; size: number }): void {
  current.value = payload.current
  size.value = payload.size
  void fetchData()
}

function handleSelectionChange(selected: Row[]): void {
  selectionRows.value = selected
  emit('selection-change', selected)
}

function getSelection(): Row[] {
  return selectionRows.value
}

function clearSelection(): void {
  selectionRows.value = []
}

function cellFormatter(column: TableColumn) {
  const formatter = column.formatter
  if (!formatter) return undefined
  return (row: Row, _column: unknown, cellValue: unknown, index: number): string =>
    formatter(row, cellValue, index)
}

onMounted(() => {
  if (props.immediate) void fetchData()
})

defineExpose({ reload, getSelection, clearSelection, query })
</script>

<template>
  <div class="table-page">
    <SearchBar
      v-if="searchItems.length"
      v-model="searchValues"
      :items="searchItems"
      :loading="loading"
      @search="handleSearch"
      @reset="handleReset"
    />

    <div v-if="$slots.toolbar" class="table-page__toolbar">
      <slot name="toolbar" :selection="selectionRows" :reload="reload" />
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      :row-key="rowKey"
      :stripe="stripe"
      :max-height="maxHeight"
      border
      @selection-change="handleSelectionChange"
    >
      <el-table-column v-if="selection" type="selection" width="48" reserve-selection />
      <el-table-column v-if="showIndex" type="index" label="#" width="60" align="center" />
      <el-table-column
        v-for="column in columns"
        :key="column.prop"
        :prop="column.prop"
        :label="column.label"
        :width="column.width"
        :min-width="column.minWidth"
        :align="column.align"
        :fixed="column.fixed"
        :sortable="column.sortable"
        :show-overflow-tooltip="column.showOverflowTooltip"
        :formatter="column.slot ? undefined : cellFormatter(column)"
      >
        <!-- 注意顺序：动态具名插槽在 vue-tsc 中按「最后一个」推断 scope 类型，
             cell 插槽 scope 含 row，须放在 header 插槽之后，否则父组件拿不到 row。 -->
        <template v-if="column.headerSlot" #header="scope">
          <slot :name="column.headerSlot" v-bind="scope" />
        </template>
        <template v-if="column.slot" #default="scope">
          <slot :name="column.slot" v-bind="scope" />
        </template>
      </el-table-column>

      <template #empty>
        <slot name="empty">{{ emptyText }}</slot>
      </template>
    </el-table>

    <TablePagination
      v-if="showPagination"
      v-model:current="current"
      v-model:size="size"
      :total="total"
      :page-sizes="pageSizes"
      :disabled="loading"
      @change="handlePageChange"
    />
  </div>
</template>

<style scoped>
.table-page {
  display: flex;
  flex-direction: column;
}

.table-page__toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
