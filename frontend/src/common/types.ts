/**
 * 通用组件共用类型。
 *
 * 字段命名严格对齐仓库根目录 api.yaml，禁止在模块内另起别名：
 * - 分页入参：`current` / `size`（见各分页接口 query 参数）
 * - 分页返回：`PageResult` = { records, total, current, size }
 * 因此本文件不定义 `pageNum` / `pageSize` 之类的同义字段，避免与后端契约脱节。
 */

/** 分页查询参数：筛选条件与分页参数的合并体。 */
export interface PageQuery {
  current: number
  size: number
  [key: string]: unknown
}

/** 镜像 api.yaml components.schemas.PageResult。 */
export interface PageResult<T = unknown> {
  records: T[]
  total: number
  current: number
  size: number
}

/** 表格列配置，字段与 el-table-column 保持一一对应。 */
export interface TableColumn {
  prop: string
  label: string
  width?: number | string
  minWidth?: number | string
  align?: 'left' | 'center' | 'right'
  fixed?: boolean | 'left' | 'right'
  sortable?: boolean | 'custom'
  showOverflowTooltip?: boolean
  /** 命名插槽名：指定后由调用方用同名插槽自定义单元格内容 */
  slot?: string
  /** 表头插槽名：指定后由调用方用同名插槽自定义表头 */
  headerSlot?: string
  /** 纯文本格式化；需要复杂渲染时改用 slot */
  formatter?: (row: Record<string, unknown>, cellValue: unknown, index: number) => string
}

/** 搜索控件类型。 */
export type SearchControl = 'input' | 'select' | 'date' | 'daterange'

export interface SearchOption {
  label: string
  value: string | number
  disabled?: boolean
}

/** 搜索项配置：SearchBar 按此 schema 渲染表单控件。 */
export interface SearchItem {
  prop: string
  label: string
  control?: SearchControl
  placeholder?: string
  options?: SearchOption[]
  clearable?: boolean
  /** 重置时回填的值；input 默认 ''，daterange 默认 [] */
  defaultValue?: unknown
  /** control 为 date 时的日期粒度 */
  dateType?: 'date' | 'datetime' | 'month' | 'year'
}

/** 搜索表单取值集合。 */
export type SearchValues = Record<string, unknown>

/** 上传组件对外暴露的文件描述。 */
export interface UploadFileItem {
  name: string
  size: number
  /** 原始 File，供调用方组装 multipart（api.yaml 字段名固定 file） */
  raw?: File
}
