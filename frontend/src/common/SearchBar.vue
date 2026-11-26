<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import type { SearchItem, SearchValues } from './types'

/**
 * 搜索栏：按 schema 渲染查询条件，统一「查询 / 重置 / 折叠」交互。
 * 取值只通过 search / update:modelValue 事件对外，不在组件内发请求。
 */
type SelectValue = string | number | boolean | null | undefined
type DateValue = string | number | Date | string[] | number[] | Date[] | null | undefined

const props = withDefaults(
  defineProps<{
    items: SearchItem[]
    modelValue?: SearchValues
    loading?: boolean
    collapsible?: boolean
    defaultCollapsed?: boolean
    labelWidth?: string
    searchText?: string
    resetText?: string
    /** 折叠时展示的条数 */
    visibleCount?: number
  }>(),
  {
    modelValue: () => ({}),
    loading: false,
    collapsible: true,
    defaultCollapsed: false,
    labelWidth: '80px',
    searchText: '查询',
    resetText: '重置',
    visibleCount: 3,
  },
)

const emit = defineEmits<{
  'update:modelValue': [values: SearchValues]
  search: [values: SearchValues]
  reset: []
}>()

const form = reactive<SearchValues>({})
const collapsed = ref(props.defaultCollapsed)

function defaultValueOf(item: SearchItem): unknown {
  if (item.defaultValue !== undefined) return item.defaultValue
  return item.control === 'daterange' ? [] : ''
}

function syncFromProps(values: SearchValues): void {
  for (const item of props.items) {
    const value = values[item.prop]
    form[item.prop] = value === undefined ? defaultValueOf(item) : value
  }
}

syncFromProps(props.modelValue)
watch(
  () => props.modelValue,
  (values) => syncFromProps(values),
  { deep: true },
)

function setValue(prop: string, value: unknown): void {
  form[prop] = value
  emit('update:modelValue', { ...form })
}

function selectValueOf(prop: string): SelectValue {
  return form[prop] as SelectValue
}

function dateValueOf(prop: string): DateValue {
  return form[prop] as DateValue
}

function textOf(prop: string): string {
  const value = form[prop]
  if (value === undefined || value === null) return ''
  return typeof value === 'string' ? value : String(value)
}

const visibleItems = computed<SearchItem[]>(() =>
  collapsed.value ? props.items.slice(0, props.visibleCount) : props.items,
)

const collapsibleVisible = computed(
  () => props.collapsible && props.items.length > props.visibleCount,
)

function snapshot(): SearchValues {
  return { ...form }
}

function handleSearch(): void {
  emit('search', snapshot())
}

function handleReset(): void {
  syncFromProps({})
  emit('update:modelValue', snapshot())
  emit('reset')
}

function toggleCollapsed(): void {
  collapsed.value = !collapsed.value
}
</script>

<template>
  <el-form class="search-bar" :model="form" :label-width="labelWidth" inline @submit.prevent>
    <el-form-item v-for="item in visibleItems" :key="item.prop" :label="item.label">
      <el-input
        v-if="!item.control || item.control === 'input'"
        :model-value="textOf(item.prop)"
        :placeholder="item.placeholder ?? `请输入${item.label}`"
        :clearable="item.clearable !== false"
        @update:model-value="(value: string) => setValue(item.prop, value)"
      />
      <el-select
        v-else-if="item.control === 'select'"
        :model-value="selectValueOf(item.prop)"
        :placeholder="item.placeholder ?? `请选择${item.label}`"
        :clearable="item.clearable !== false"
        @update:model-value="(value: SelectValue) => setValue(item.prop, value)"
      >
        <el-option
          v-for="option in item.options ?? []"
          :key="option.value"
          :label="option.label"
          :value="option.value"
          :disabled="option.disabled"
        />
      </el-select>
      <el-date-picker
        v-else-if="item.control === 'date'"
        :model-value="dateValueOf(item.prop)"
        :type="item.dateType ?? 'date'"
        value-format="YYYY-MM-DD"
        :placeholder="item.placeholder ?? `请选择${item.label}`"
        :clearable="item.clearable !== false"
        @update:model-value="(value: DateValue) => setValue(item.prop, value)"
      />
      <el-date-picker
        v-else
        :model-value="dateValueOf(item.prop)"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        :clearable="item.clearable !== false"
        @update:model-value="(value: DateValue) => setValue(item.prop, value)"
      />
    </el-form-item>

    <el-form-item label-width="0" class="search-bar__actions">
      <el-button type="primary" :loading="loading" @click="handleSearch">{{
        searchText
      }}</el-button>
      <el-button :disabled="loading" @click="handleReset">{{ resetText }}</el-button>
      <el-button v-if="collapsibleVisible" link type="primary" @click="toggleCollapsed">
        {{ collapsed ? '展开' : '收起' }}
      </el-button>
      <slot name="actions" />
    </el-form-item>
  </el-form>
</template>

<style scoped>
.search-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 8px;
  padding: 16px 16px 0;
  margin-bottom: 16px;
  border: 1px solid #e5e9f0;
  border-radius: 10px;
  background: #fff;
}

.search-bar :deep(.el-form-item) {
  margin-bottom: 16px;
}

.search-bar__actions {
  margin-left: auto;
}
</style>
