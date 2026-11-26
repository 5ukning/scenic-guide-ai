<script setup lang="ts">
import { ref } from 'vue'

const message = ref('登录功能由后台模块后续接入。')
</script>

<template>
  <section class="page page--center">
    <div class="panel">
      <h1 class="panel__title">登录</h1>
      <p class="panel__desc">{{ message }}</p>
      <RouterLink class="panel__back" to="/home">返回首页</RouterLink>
    </div>
  </section>
</template>
