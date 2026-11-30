<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import {
  ElMessage,
  type UploadFile,
  type UploadInstance,
  type UploadRawFile,
  type UploadRequestOptions,
  type UploadUserFile,
} from 'element-plus'
import type { UploadFileItem } from './types'

/**
 * 上传组件：扩展名白名单 + 单文件大小上限校验，校验不过直接拦截并提示。
 *
 * 默认值取自 api.yaml 的文档上传契约：txt / md / pdf，单文件不超过 10 MB，
 * multipart 字段名固定为 file（由调用方用 getFiles() 组装 FormData）。
 */
const props = withDefaults(
  defineProps<{
    /** 已选文件，配合 v-model 使用 */
    modelValue?: UploadFileItem[]
    /** 允许的扩展名白名单，不带点 */
    accept?: string[]
    /** 单文件大小上限（MB） */
    maxSize?: number
    multiple?: boolean
    /** 最大文件数，0 表示不限制 */
    limit?: number
    disabled?: boolean
    uploadText?: string
    /** 自定义提示文案，留空时按 accept / maxSize 自动生成 */
    tip?: string
    /** 选中即上传；需同时提供 uploadRequest */
    autoUpload?: boolean
    /** 自定义上传实现，通常内部调用 api/*.ts 的接口 */
    // eslint-disable-next-line vue/require-default-prop -- uploadRequest 为可选回调，未提供时走默认占位行为
    uploadRequest?: (file: File) => Promise<unknown>
    showFileList?: boolean
  }>(),
  {
    modelValue: () => [],
    accept: () => ['txt', 'md', 'pdf'],
    maxSize: 10,
    multiple: false,
    limit: 0,
    disabled: false,
    uploadText: '选择文件',
    tip: '',
    autoUpload: false,
    showFileList: true,
  },
)

const emit = defineEmits<{
  'update:modelValue': [files: UploadFileItem[]]
  /** 选中文件变化，直接给出原始 File，便于组装 FormData */
  change: [files: File[]]
  success: [result: unknown, file: File]
  error: [error: unknown, file: File | null]
  exceed: [files: File[], uploadFiles: UploadUserFile[]]
}>()

const uploadRef = ref<UploadInstance>()
const uploading = ref(false)
/** 本地记录已选文件，clearFiles() 不会回调 on-remove，需要自己维护 */
const selectedFiles = ref<UploadFile[]>([])

const allowedExts = computed(() => props.accept.map((ext) => ext.replace(/^\./, '').toLowerCase()))

const acceptAttr = computed(() => allowedExts.value.map((ext) => `.${ext}`).join(','))

const tipText = computed(
  () => props.tip || `支持 ${allowedExts.value.join(' / ')} 格式，单文件不超过 ${props.maxSize} MB`,
)

function extOf(name: string): string {
  const index = name.lastIndexOf('.')
  return index < 0 ? '' : name.slice(index + 1).toLowerCase()
}

/** 返回空串表示校验通过，否则返回提示文案。 */
function validateFile(file: File): string {
  if (allowedExts.value.length > 0 && !allowedExts.value.includes(extOf(file.name))) {
    return `仅支持 ${allowedExts.value.join(' / ')} 格式`
  }
  if (file.size > props.maxSize * 1024 * 1024) {
    return `文件大小不能超过 ${props.maxSize} MB`
  }
  return ''
}

function rawFilesOf(files: UploadFile[]): File[] {
  const result: File[] = []
  for (const item of files) {
    if (item.raw) result.push(item.raw)
  }
  return result
}

function syncModel(files: UploadFile[]): void {
  selectedFiles.value = files
  const items: UploadFileItem[] = []
  for (const item of files) {
    if (!item.raw) continue
    items.push({ name: item.name, size: item.size ?? item.raw.size, raw: item.raw })
  }
  emit('update:modelValue', items)
  emit('change', rawFilesOf(files))
}

function beforeUpload(rawFile: UploadRawFile): boolean {
  const message = validateFile(rawFile)
  if (message) {
    ElMessage.error(`${rawFile.name}：${message}`)
    return false
  }
  return true
}

function handleChange(file: UploadFile, files: UploadFile[]): void {
  const raw = file.raw
  if (raw) {
    const message = validateFile(raw)
    if (message) {
      ElMessage.error(`${file.name}：${message}`)
      // 校验失败的文件不进列表，避免用户误以为已选中
      uploadRef.value?.handleRemove(file)
      return
    }
  }
  syncModel(files)
  if (props.autoUpload && props.uploadRequest) {
    void uploadRef.value?.submit()
  }
}

function handleRemove(_file: UploadFile, files: UploadFile[]): void {
  syncModel(files)
}

function handleExceed(files: File[], uploadFiles: UploadUserFile[]): void {
  ElMessage.warning(`最多上传 ${props.limit} 个文件`)
  emit('exceed', files, uploadFiles)
}

async function customRequest(options: UploadRequestOptions): Promise<void> {
  if (!props.uploadRequest) return
  uploading.value = true
  try {
    const result = await props.uploadRequest(options.file)
    emit('success', result, options.file)
  } catch (error) {
    emit('error', error, options.file)
  } finally {
    uploading.value = false
  }
}

function handleUploadError(error: unknown, file: UploadFile): void {
  emit('error', error, file.raw ?? null)
}

function getFiles(): File[] {
  return rawFilesOf(selectedFiles.value)
}

function clear(): void {
  uploadRef.value?.clearFiles()
  selectedFiles.value = []
  emit('update:modelValue', [])
  emit('change', [])
}

function submit(): void {
  void uploadRef.value?.submit()
}

watch(
  () => props.modelValue,
  (files) => {
    // 父组件清空（如关闭弹窗后重置）时同步清掉内部列表
    if ((!files || files.length === 0) && selectedFiles.value.length > 0) {
      uploadRef.value?.clearFiles()
      selectedFiles.value = []
    }
  },
)

defineExpose({ getFiles, clear, submit })
</script>

<template>
  <div class="file-upload">
    <el-upload
      ref="uploadRef"
      :accept="acceptAttr"
      :auto-upload="autoUpload && Boolean(uploadRequest)"
      :limit="limit"
      :multiple="multiple"
      :disabled="disabled || uploading"
      :show-file-list="showFileList"
      :before-upload="beforeUpload"
      :http-request="uploadRequest ? customRequest : undefined"
      :on-change="handleChange"
      :on-remove="handleRemove"
      :on-exceed="handleExceed"
      :on-error="handleUploadError"
    >
      <el-button type="primary" plain :loading="uploading" :disabled="disabled">
        {{ uploadText }}
      </el-button>
      <template #tip>
        <div class="file-upload__tip">{{ tipText }}</div>
      </template>
    </el-upload>
  </div>
</template>

<style scoped>
.file-upload__tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 18px;
  color: #64748b;
}
</style>
