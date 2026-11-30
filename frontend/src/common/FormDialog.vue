<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'

/**
 * 弹窗表单：统一「打开清校验 → 提交前 validate → 防重复提交」流程。
 *
 * 组件不持有表单数据，model 由调用方传入并双向维护，
 * 这样新增与编辑可复用同一个弹窗（切换 model 即可）。
 */
const props = withDefaults(
  defineProps<{
    /** 显隐，配合 v-model 使用 */
    modelValue: boolean
    title: string
    model: Record<string, unknown>
    // eslint-disable-next-line vue/require-default-prop -- rules 可选，未传时表单不校验
    rules?: FormRules
    width?: string
    labelWidth?: string
    confirmText?: string
    cancelText?: string
    /** 提交中状态：由调用方在接口进行中置 true */
    loading?: boolean
    closeOnClickModal?: boolean
    destroyOnClose?: boolean
    /** 校验通过后的业务前置判断，返回 false 则不触发 confirm */
    // eslint-disable-next-line vue/require-default-prop -- beforeConfirm 可选回调，无需默认值
    beforeConfirm?: () => boolean | Promise<boolean>
  }>(),
  {
    width: '520px',
    labelWidth: '100px',
    confirmText: '确定',
    cancelText: '取消',
    loading: false,
    closeOnClickModal: false,
    destroyOnClose: false,
  },
)

const emit = defineEmits<{
  'update:modelValue': [visible: boolean]
  confirm: []
  cancel: []
  closed: []
}>()

const formRef = ref<FormInstance>()
const validating = ref(false)

const busy = () => props.loading || validating.value

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) return
    // 打开时清掉上一次的红色报错，避免编辑态残留
    void nextTick(() => formRef.value?.clearValidate())
  },
)

function close(): void {
  emit('update:modelValue', false)
}

function handleVisibleChange(visible: boolean): void {
  emit('update:modelValue', visible)
}

function handleCancel(): void {
  emit('cancel')
  close()
}

async function handleConfirm(): Promise<void> {
  if (busy()) return
  validating.value = true
  try {
    if (formRef.value) {
      const valid = await formRef.value.validate().catch(() => false)
      if (!valid) return
    }
    if (props.beforeConfirm) {
      const allowed = await props.beforeConfirm()
      if (!allowed) return
    }
    emit('confirm')
  } finally {
    validating.value = false
  }
}

function resetValidate(): void {
  formRef.value?.clearValidate()
}

defineExpose({ validate: () => formRef.value?.validate(), resetValidate, close })
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    :width="width"
    :close-on-click-modal="closeOnClickModal"
    :destroy-on-close="destroyOnClose"
    append-to-body
    @update:model-value="handleVisibleChange"
    @closed="emit('closed')"
  >
    <el-form ref="formRef" :model="model" :rules="rules" :label-width="labelWidth" @submit.prevent>
      <slot />
    </el-form>

    <template #footer>
      <slot name="footer" :confirm="handleConfirm" :cancel="handleCancel" :busy="busy()">
        <el-button :disabled="busy()" @click="handleCancel">{{ cancelText }}</el-button>
        <el-button type="primary" :loading="busy()" @click="handleConfirm">{{
          confirmText
        }}</el-button>
      </slot>
    </template>
  </el-dialog>
</template>
