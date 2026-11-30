<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { routes, routeTags } from './routeData'

const router = useRouter()

const selected = ref<string[]>(['自然风光'])

function toggleTag(tag: string) {
  const index = selected.value.indexOf(tag)
  if (index >= 0) selected.value.splice(index, 1)
  else selected.value.push(tag)
}
</script>

<template>
  <section class="page">
    <div class="main-tabs">
      <button class="main-tab" type="button" @click="router.push('/chat')">对话</button>
      <button class="main-tab active" type="button">查看推荐路线</button>
    </div>
    <div class="scroll">
      <p class="route-hint">选择你感兴趣的主题，为你生成专属游览路线与讲解重点。</p>
      <div class="interest-row">
        <button
          v-for="tag in routeTags"
          :key="tag"
          class="interest"
          type="button"
          :class="{ on: selected.includes(tag) }"
          @click="toggleTag(tag)"
        >
          <svg viewBox="0 0 24 24"><path d="M12 3v3M12 18v3M3 12h3M18 12h3" /><circle cx="12" cy="12" r="4" /></svg>
          {{ tag }}
        </button>
      </div>
      <div class="route-section-title">为你推荐</div>
      <div
        v-for="item in routes"
        :key="item.id"
        class="route-card"
        @click="router.push(`/route/${item.id}`)"
      >
        <h3>{{ item.name }}</h3>
        <div class="meta">
          <span>{{ item.duration }}</span>
          <span>{{ item.distance }}</span>
          <span>{{ item.level }}</span>
        </div>
        <p>{{ item.desc }}</p>
      </div>
    </div>
  </section>
</template>
