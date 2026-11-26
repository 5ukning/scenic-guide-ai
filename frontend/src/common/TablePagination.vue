<script setup lang="ts">
import { computed } from 'vue'

/**
 * 分页条：字段名与 api.yaml 的分页契约一致（current / size / total），
 * 只负责交互与校验，不发起请求；翻页结果由父组件处理。
 */
const props = withDefaults(
  defineProps<{
    current: number
    size: number
    total: number
    pageSizes?: number[]
    layout?: string
    background?: boolean
    disabled?: boolean
    /** 总条数不足一页时隐藏分页条 */
    hideOnSinglePage?: boolean
  }>(),
  {
    pageSizes: () => [10, 20, 50, 100],
    layout: 'total, sizes, prev, pager, next, jumper',
    background: true,
    disabled: false,
    hideOnSinglePage: false,
  },
)

const emit = defineEmits<{
  'update:current': [current: number]
  'update:size': [size: number]
  change: [payload: { current: number; size: number }]
}>()

const visible = computed(() => !(props.hideOnSinglePage && props.total <= props.size))

function handleCurrentChange(current: number): void {
  // el-pagination 在 size 变化时也会联动触发 current-change，此处去重避免重复请求
  if (current === props.current) return
  emit('update:current', current)
  emit('change', { current, size: props.size })
}

function handleSizeChange(size: number): void {
  if (size === props.size) return
  // 每页条数变化后回到第一页，避免停留在已不存在的页码
  const current = 1
  emit('update:size', size)
  if (props.current !== current) emit('update:current', current)
  emit('change', { current, size })
}
</script>

<template>
  <div v-if="visible" class="table-pagination">
    <el-pagination
      :current-page="current"
      :page-size="size"
      :total="total"
      :page-sizes="pageSizes"
      :layout="layout"
      :background="background"
      :disabled="disabled"
      @current-change="handleCurrentChange"
      @size-change="handleSizeChange"
    />
  </div>
</template>

<style scoped>
.table-pagination {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0 4px;
}
</style>
