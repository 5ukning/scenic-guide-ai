# 前端通用组件集（common/）

> 归属：公共能力层，由框架负责人（Owner）维护。
> 适用范围：M1 知识库 / M2 问答 / M3 路线 / M4 统计 / M5 后台，**各模块只复用、不自建同类组件**。

## 0. 复用条款（先看这里）

1. 搜索栏、表格页、分页、弹窗表单、文件上传，一律使用本目录组件；**模块内不得再出现同类自建实现**。
2. 组件字段名与分页契约只以仓库根目录 `api.yaml` 为准：分页入参 `current` / `size`，分页返回 `records` / `total` / `current` / `size`。
3. 模块发现组件能力不足时，**向 Owner 提 issue 扩展 props**，不要在模块内 fork 一份。
4. 本目录组件不发起业务请求（`TablePage` 的 `request` 由调用方注入），也不读全局 store，便于单测与复用。

技术栈依据：`doc/02-概要设计/03-技术栈说明.md`（Element Plus 2）、`doc/03-前端设计/01-前端设计说明书.md`。
当前依赖版本：`element-plus@^2.14.8`（已在 `main.ts` 全量注册并引入中文语言包）。

## 1. 组件总览

| 组件 | 职责 | 关键 props |
| --- | --- | --- |
| `SearchBar` | schema 驱动的搜索栏，查询 / 重置 / 折叠 | `items`、`modelValue`、`loading` |
| `TablePagination` | 分页条，对齐 `PageResult` | `current`、`size`、`total` |
| `TablePage` | 搜索栏 + 表格 + 分页三件套 | `columns`、`request`、`searchItems` |
| `FormDialog` | 弹窗表单，提交前统一校验 | `modelValue`、`model`、`rules` |
| `FileUpload` | 上传，扩展名白名单 + 大小上限校验 | `accept`、`maxSize`、`limit` |

```ts
// 推荐从 barrel 引入
import { TablePage, FormDialog, FileUpload, SearchBar, TablePagination } from '@/common'
import type { PageQuery, PageResult, SearchItem, TableColumn, UploadFileItem } from '@/common'
```

## 2. 类型说明（`common/types.ts`）

```ts
interface PageQuery { current: number; size: number; [key: string]: unknown }
interface PageResult<T> { records: T[]; total: number; current: number; size: number }

interface TableColumn {
  prop: string
  label: string
  width?: number | string
  minWidth?: number | string
  align?: 'left' | 'center' | 'right'
  fixed?: boolean | 'left' | 'right'
  sortable?: boolean | 'custom'
  showOverflowTooltip?: boolean
  slot?: string        // 单元格命名插槽
  headerSlot?: string  // 表头命名插槽
  formatter?: (row: Record<string, unknown>, cellValue: unknown, index: number) => string
}

type SearchControl = 'input' | 'select' | 'date' | 'daterange'

interface SearchItem {
  prop: string
  label: string
  control?: SearchControl       // 默认 'input'
  placeholder?: string
  options?: { label: string; value: string | number; disabled?: boolean }[]
  clearable?: boolean           // 默认 true
  defaultValue?: unknown        // 重置回填值，input 默认 ''，daterange 默认 []
  dateType?: 'date' | 'datetime' | 'month' | 'year'
}
```

## 3. SearchBar

### props

| 名称 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `items` | `SearchItem[]` | 必填 | 搜索项 schema |
| `modelValue` | `SearchValues` | `{}` | 外部受控值，变化时回填表单 |
| `loading` | `boolean` | `false` | 查询按钮 loading，同时禁用重置 |
| `collapsible` | `boolean` | `true` | 是否允许折叠 |
| `defaultCollapsed` | `boolean` | `false` | 初始是否折叠 |
| `visibleCount` | `number` | `3` | 折叠时展示的条数 |
| `labelWidth` | `string` | `'80px'` | 标签宽度 |
| `searchText` / `resetText` | `string` | `'查询'` / `'重置'` | 按钮文案 |

### 事件 / 插槽

| 事件 | 参数 | 说明 |
| --- | --- | --- |
| `search` | `(values: SearchValues)` | 点击查询 |
| `reset` | — | 点击重置（表单已回到默认值） |
| `update:modelValue` | `(values: SearchValues)` | 任一条件变化 |

插槽：`actions` —— 追加自定义按钮（如「导出」）。

### 示例

```vue
<script setup lang="ts">
import { ref } from 'vue'
import { SearchBar } from '@/common'
import type { SearchItem, SearchValues } from '@/common'

const searchItems: SearchItem[] = [
  { prop: 'keyword', label: '关键词' },
  {
    prop: 'status',
    label: '解析状态',
    control: 'select',
    options: [
      { label: '解析中', value: 'PENDING' },
      { label: '可用', value: 'READY' },
      { label: '失败', value: 'FAILED' },
    ],
  },
  { prop: 'uploadedAt', label: '上传时间', control: 'daterange' },
]

const values = ref<SearchValues>({})
const loading = ref(false)

function handleSearch(query: SearchValues) {
  console.log(query) // { keyword, status, uploadedAt: ['2026-11-01', '2026-11-26'] }
}
</script>

<template>
  <SearchBar v-model="values" :items="searchItems" :loading="loading" @search="handleSearch" />
</template>
```

## 4. TablePagination

### props

| 名称 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `current` | `number` | 必填 | 当前页，对应契约 `current` |
| `size` | `number` | 必填 | 每页条数，对应契约 `size` |
| `total` | `number` | 必填 | 总条数，对应契约 `total` |
| `pageSizes` | `number[]` | `[10, 20, 50, 100]` | 可选每页条数 |
| `layout` | `string` | `'total, sizes, prev, pager, next, jumper'` | el-pagination layout |
| `background` | `boolean` | `true` | 按钮背景 |
| `disabled` | `boolean` | `false` | 禁用（查询中） |
| `hideOnSinglePage` | `boolean` | `false` | 不足一页时隐藏 |

### 事件

| 事件 | 参数 | 说明 |
| --- | --- | --- |
| `update:current` / `update:size` | `number` | 支持 `v-model:current` / `v-model:size` |
| `change` | `{ current, size }` | 翻页或改每页条数；改条数时 `current` 回到 1 |

通常无需单独使用，`TablePage` 已内置。

## 5. TablePage

### props

| 名称 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `columns` | `TableColumn[]` | 必填 | 列配置 |
| `request` | `(query: PageQuery) => Promise<PageResult<Row>>` | 必填 | 分页查询，`query` 已含 `current` / `size` 与搜索条件 |
| `searchItems` | `SearchItem[]` | `[]` | 传入后显示搜索栏 |
| `rowKey` | `string` | `'id'` | 行主键 |
| `selection` | `boolean` | `false` | 显示多选列（保留跨页选中） |
| `showIndex` | `boolean` | `false` | 显示序号列 |
| `immediate` | `boolean` | `true` | 挂载后立即查询 |
| `defaultSize` | `number` | `10` | 初始每页条数 |
| `pageSizes` | `number[]` | `[10, 20, 50, 100]` | 分页可选条数 |
| `showPagination` | `boolean` | `true` | 是否显示分页条 |
| `stripe` | `boolean` | `true` | 斑马纹 |
| `emptyText` | `string` | `'暂无数据'` | 空态文案 |
| `maxHeight` | `number \| string` | — | 表格最大高度 |

### 事件

| 事件 | 参数 | 说明 |
| --- | --- | --- |
| `loaded` | `PageResult<Row>` | 查询成功 |
| `error` | `unknown` | 查询失败（请求层已统一提示，这里只做业务补救） |
| `search` | `SearchValues` | 触发查询的筛选条件 |
| `reset` | — | 搜索栏重置 |
| `selection-change` | `Row[]` | 多选变化 |

### 插槽

| 名称 | scope | 说明 |
| --- | --- | --- |
| `toolbar` | `{ selection, reload }` | 表格上方操作区（新增 / 批量删除） |
| `<column.slot>` | `{ row, column, $index }` | 自定义单元格，名字由 `columns[].slot` 指定 |
| `<column.headerSlot>` | `{ column, $index }` | 自定义表头 |
| `empty` | — | 空态自定义 |

### 暴露方法

| 方法 | 说明 |
| --- | --- |
| `reload(resetPage?: boolean)` | 重新查询；`true` 时回到第一页 |
| `getSelection()` / `clearSelection()` | 取 / 清多选行 |
| `query` | 当前查询参数（只读） |

### 示例（M1 文档管理）

```vue
<script setup lang="ts">
import { ref } from 'vue'
import { TablePage, request } from '@/common'
import type { PageQuery, PageResult, SearchItem, TableColumn } from '@/common'

interface DocumentRow extends Record<string, unknown> {
  id: number
  title: string
  fileName: string
  status: 'PENDING' | 'READY' | 'FAILED'
}

const tableRef = ref<InstanceType<typeof TablePage>>()

const searchItems: SearchItem[] = [
  { prop: 'keyword', label: '关键词' },
  {
    prop: 'status',
    label: '解析状态',
    control: 'select',
    options: [
      { label: '解析中', value: 'PENDING' },
      { label: '可用', value: 'READY' },
      { label: '失败', value: 'FAILED' },
    ],
  },
]

const columns: TableColumn[] = [
  { prop: 'title', label: '文档标题', minWidth: 200, showOverflowTooltip: true },
  { prop: 'fileName', label: '文件名', minWidth: 180 },
  { prop: 'status', label: '解析状态', width: 120, slot: 'status' },
  { prop: 'actions', label: '操作', width: 140, align: 'center', slot: 'actions' },
]

// baseURL 已是 /api，这里只写契约里的剩余路径
function fetchDocuments(query: PageQuery): Promise<PageResult<DocumentRow>> {
  return request.get<PageResult<DocumentRow>>('/knowledge/documents', { params: query })
}

const STATUS_TEXT: Record<DocumentRow['status'], string> = {
  PENDING: '解析中',
  READY: '可用',
  FAILED: '失败',
}
</script>

<template>
  <TablePage
    ref="tableRef"
    :columns="columns"
    :request="fetchDocuments"
    :search-items="searchItems"
    selection
  >
    <template #toolbar="{ reload, selection }">
      <el-button type="primary" @click="reload(true)">刷新</el-button>
      <span>已选 {{ selection.length }} 项</span>
    </template>

    <template #status="{ row }">
      <el-tag :type="row.status === 'FAILED' ? 'danger' : row.status === 'READY' ? 'success' : 'info'">
        {{ STATUS_TEXT[row.status as DocumentRow['status']] }}
      </el-tag>
    </template>

    <template #actions="{ row }">
      <el-button link type="primary" @click="tableRef?.reload()">重试</el-button>
    </template>
  </TablePage>
</template>
```

## 6. FormDialog

### props

| 名称 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | `boolean` | 必填 | 显隐，配合 `v-model` |
| `title` | `string` | 必填 | 标题 |
| `model` | `Record<string, unknown>` | 必填 | 表单数据，由调用方持有 |
| `rules` | `FormRules` | — | Element Plus 校验规则 |
| `width` | `string` | `'520px'` | 弹窗宽度 |
| `labelWidth` | `string` | `'100px'` | 标签宽度 |
| `confirmText` / `cancelText` | `string` | `'确定'` / `'取消'` | 按钮文案 |
| `loading` | `boolean` | `false` | 提交中，禁用按钮并显示 loading |
| `closeOnClickModal` | `boolean` | `false` | 点击遮罩是否关闭（表单默认关闭） |
| `destroyOnClose` | `boolean` | `false` | 关闭时销毁内部表单 |
| `beforeConfirm` | `() => boolean \| Promise<boolean>` | — | 校验通过后的业务前置判断，返回 `false` 不触发 `confirm` |

### 事件 / 插槽 / 暴露

| 类型 | 名称 | 说明 |
| --- | --- | --- |
| 事件 | `confirm` | 校验通过并点击确定（**关闭弹窗由调用方决定**） |
| 事件 | `cancel` / `closed` | 取消 / 关闭动画结束 |
| 插槽 | `default` | 表单项（`el-form-item`） |
| 插槽 | `footer` | 自定义底部，scope `{ confirm, cancel, busy }` |
| 暴露 | `validate()` / `resetValidate()` / `close()` | 手动触发校验、清校验、关闭 |

### 示例（M5 FAQ 新增）

```vue
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { FormDialog } from '@/common'

const visible = ref(false)
const submitting = ref(false)

const form = reactive({ question: '', answer: '', category: '' })

const rules = {
  question: [{ required: true, message: '请输入问题', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }],
}

function openDialog() {
  form.question = ''
  form.answer = ''
  form.category = ''
  visible.value = true
}

async function handleConfirm() {
  submitting.value = true
  try {
    // await saveFaq({ ...form })
    visible.value = false
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-button type="primary" @click="openDialog">新增 FAQ</el-button>

  <FormDialog
    v-model="visible"
    title="新增 FAQ"
    :model="form"
    :rules="rules"
    :loading="submitting"
    @confirm="handleConfirm"
  >
    <el-form-item label="问题" prop="question">
      <el-input v-model="form.question" maxlength="200" show-word-limit />
    </el-form-item>
    <el-form-item label="答案" prop="answer">
      <el-input v-model="form.answer" type="textarea" :rows="4" />
    </el-form-item>
  </FormDialog>
</template>
```

## 7. FileUpload

### props

| 名称 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | `UploadFileItem[]` | `[]` | 已选文件，配合 `v-model` |
| `accept` | `string[]` | `['txt', 'md', 'pdf']` | 扩展名白名单（不带点），默认值取自 `api.yaml` 文档上传契约 |
| `maxSize` | `number` | `10` | 单文件大小上限（MB），默认值与契约一致 |
| `multiple` | `boolean` | `false` | 是否多选 |
| `limit` | `number` | `0` | 最大文件数，`0` 为不限 |
| `disabled` | `boolean` | `false` | 禁用 |
| `uploadText` | `string` | `'选择文件'` | 按钮文案 |
| `tip` | `string` | — | 自定义提示，留空按白名单与大小自动生成 |
| `autoUpload` | `boolean` | `false` | 选中即上传，需同时提供 `uploadRequest` |
| `uploadRequest` | `(file: File) => Promise<unknown>` | — | 自定义上传实现 |
| `showFileList` | `boolean` | `true` | 显示文件列表 |

### 校验规则

- 扩展名不在 `accept` 白名单 → 拦截并提示「仅支持 xxx 格式」；
- 文件大小 > `maxSize` → 拦截并提示「文件大小不能超过 N MB」；
- 被拦截的文件**不会进入文件列表**，避免用户误以为已选中；
- 超出 `limit` → `exceed` 事件 + 警告提示。

### 事件 / 暴露

| 类型 | 名称 | 说明 |
| --- | --- | --- |
| 事件 | `update:modelValue` | `UploadFileItem[]`（含 `raw`) |
| 事件 | `change` | `File[]`，直接用于组装 `FormData` |
| 事件 | `success` / `error` | 自动上传的结果 |
| 事件 | `exceed` | 超出数量上限 |
| 暴露 | `getFiles()` / `clear()` / `submit()` | 取原始文件、清空、手动提交 |

### 示例（M1 文档上传，multipart 字段名固定 `file`）

```vue
<script setup lang="ts">
import { ref } from 'vue'
import { FileUpload, request } from '@/common'

const uploadRef = ref<InstanceType<typeof FileUpload>>()
const files = ref([])

async function submit() {
  const raw = uploadRef.value?.getFiles()[0]
  if (!raw) return

  const data = new FormData()
  data.append('file', raw) // 契约字段名固定为 file
  await request.post('/knowledge/documents', data)
  uploadRef.value?.clear()
}
</script>

<template>
  <FileUpload ref="uploadRef" v-model="files" :max-size="10" />
  <el-button type="primary" @click="submit">上传</el-button>
</template>
```

FAQ 批量导入只允许 txt：

```vue
<FileUpload :accept="['txt']" :limit="1" tip="仅支持 txt，每行一条「问题<TAB>答案」" />
```

## 8. 组合用法：表格 + 弹窗 + 上传

```vue
<template>
  <TablePage ref="tableRef" :columns="columns" :request="fetchDocuments" :search-items="searchItems">
    <template #toolbar="{ reload }">
      <el-button type="primary" @click="openCreate">新增文档</el-button>
      <el-button @click="reload(true)">刷新</el-button>
    </template>
  </TablePage>

  <FormDialog
    v-model="dialogVisible"
    title="上传文档"
    :model="form"
    :rules="rules"
    :loading="submitting"
    @confirm="handleConfirm"
  >
    <el-form-item label="文档标题" prop="title">
      <el-input v-model="form.title" />
    </el-form-item>
    <el-form-item label="文档文件" prop="fileId">
      <FileUpload ref="uploadRef" v-model="form.files" />
    </el-form-item>
  </FormDialog>
</template>
```

## 9. 变更记录

| 日期 | 变更 | 说明 |
| --- | --- | --- |
| 2026-11-26 | 初版 | 新增 SearchBar / TablePagination / TablePage / FormDialog / FileUpload，待评审后入库 |
