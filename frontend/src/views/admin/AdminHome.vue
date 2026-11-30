<script setup lang="ts">
import { getCurrentRole } from '@/common/permission'

const role = getCurrentRole()

const entries = [
  { path: '/admin/documents', title: '文档管理', desc: '上传 / 编辑 / 删除知识库文档，查看切片结果' },
  { path: '/admin/faqs', title: 'FAQ 管理', desc: '常见问题增删改查与批量导入' },
  { path: '/admin/conversations', title: '会话列表', desc: '查看游客会话记录与消息来源' },
  { path: '/admin/stats', title: '运营统计', desc: '服务人次、热门问题与满意度统计' },
  { path: '/admin/config', title: '系统配置', desc: '欢迎语编辑与推荐路线维护入口' },
]
</script>

<template>
  <section class="page">
    <div class="hero">
      <p class="hero__eyebrow">Admin Console</p>
      <h1 class="hero__title">后台管理</h1>
      <p class="hero__desc">
        当前角色：{{ role ?? '未知' }}。通过左侧菜单或下方卡片进入各管理模块，其余功能由对应模块后续接入。
      </p>
    </div>

    <div class="card-grid">
      <RouterLink v-for="entry in entries" :key="entry.path" class="card" :to="entry.path">
        <span class="card__title">{{ entry.title }}</span>
        <span class="card__desc">{{ entry.desc }}</span>
        <span class="card__more">进入 →</span>
      </RouterLink>
    </div>
  </section>
</template>
