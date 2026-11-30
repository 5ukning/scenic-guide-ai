<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'

const router = useRouter()

// 展示数据；正式字段见 api.yaml 文档管理接口
const name = ref('景点讲解词.md')
const content = ref('在此查看或编辑文档内容，原型仅作布局展示。')
const sliceStatus = ref('96 个切片 · 已建立索引')

function save() {
  showToast('保存成功', 'success')
  router.push('/admin/kb')
}

function remove() {
  showToast('已删除', 'success')
  router.push('/admin/kb')
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin/kb')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">编辑文档</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <div class="kb-form-field">
        <label>文档名称</label>
        <input v-model="name" />
      </div>
      <div class="kb-form-field">
        <label>文档内容</label>
        <textarea v-model="content"></textarea>
      </div>
      <div class="kb-form-field">
        <label>切片状态</label>
        <input v-model="sliceStatus" readonly />
      </div>
    </div>
    <button class="btn primary" type="button" @click="save">保存修改</button>
    <button class="btn outline danger" type="button" style="margin-top: 10px" @click="remove">删除文档</button>
  </section>
</template>
