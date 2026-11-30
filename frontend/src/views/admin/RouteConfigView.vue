<script setup lang="ts">
import { useRouter } from 'vue-router'
import { showToast } from '@/common'

const router = useRouter()

// 展示数据；正式路线配置见 M3 管理接口
const routes = [
  { no: '01', name: '湖畔揽胜半日游', meta: '3 个讲解点 · 已启用' },
  { no: '02', name: '古城文化深度游', meta: '5 个讲解点 · 已启用' },
  { no: '03', name: '亲子探秘一日游', meta: '4 个讲解点 · 已启用' },
]
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">路线配置</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <p class="route-hint">配置游客端展示的推荐路线与讲解重点。</p>
      <div v-for="item in routes" :key="item.no" class="kb-doc" @click="showToast('编辑路线')">
        <div class="kb-icon">{{ item.no }}</div>
        <div class="kb-info">
          <h4>{{ item.name }}</h4>
          <p>{{ item.meta }}</p>
        </div>
        <span style="color: #a0a6ad">›</span>
      </div>
      <button class="btn outline sm" type="button" @click="showToast('新增路线')">新增路线</button>
    </div>
  </section>
</template>
