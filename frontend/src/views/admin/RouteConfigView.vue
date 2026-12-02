<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { FormDialog, showToast } from '@/common'
import {
  createRoute,
  deleteRoute,
  getRoute,
  getRouteTags,
  listRouteRecommendations,
  updateRoute,
  type RouteItem,
  type RouteSpotItem,
} from '@/api/route'

const router = useRouter()

const routes = ref<RouteItem[]>([])
const tagOptions = ref<string[]>([])
const loading = ref(false)

async function loadRoutes() {
  loading.value = true
  try {
    const page = await listRouteRecommendations({ current: 1, size: 100 })
    routes.value = page.records
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadRoutes()
  try {
    const data = await getRouteTags()
    tagOptions.value = data.tags
  } catch {
    // 标签拉取失败保持空列表
  }
})

function metaOf(item: RouteItem): string {
  const status = item.status === 'ENABLED' ? '已启用' : '已停用'
  const tags = item.tags ? ` · ${item.tags}` : ''
  return `${status}${tags}`
}

// ---------- 新增 / 编辑 ----------

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  name: '',
  description: '',
  tags: '',
  status: 'ENABLED' as 'ENABLED' | 'DISABLED',
  spots: [] as RouteSpotItem[],
})

const rules = {
  name: [{ required: true, message: '请输入路线名称', trigger: 'blur' }],
}

function resetForm() {
  form.name = ''
  form.description = ''
  form.tags = ''
  form.status = 'ENABLED'
  form.spots = []
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

async function openEdit(item: RouteItem) {
  editingId.value = item.id
  resetForm()
  try {
    const detail = await getRoute(item.id)
    form.name = detail.name
    form.description = detail.description ?? ''
    form.tags = detail.tags ?? ''
    form.status = detail.status
    form.spots = detail.spots.map((spot) => ({
      spotName: spot.spotName,
      highlight: spot.highlight ?? '',
      sortOrder: spot.sortOrder,
      sourceRef: spot.sourceRef,
    }))
    dialogVisible.value = true
  } catch {
    // 请求失败已由请求层统一提示
  }
}

function addSpot() {
  form.spots.push({ spotName: '', highlight: '', sortOrder: form.spots.length + 1 })
}

function removeSpot(index: number) {
  form.spots.splice(index, 1)
  form.spots.forEach((spot, i) => {
    spot.sortOrder = i + 1
  })
}

function toggleTag(tag: string) {
  const tags = form.tags
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
  const index = tags.indexOf(tag)
  if (index >= 0) tags.splice(index, 1)
  else tags.push(tag)
  form.tags = tags.join(',')
}

async function handleConfirm() {
  const spots = form.spots.filter((spot) => spot.spotName.trim())
  if (form.spots.length > 0 && spots.length === 0) {
    showToast('讲解点名称不能为空', 'warning')
    return
  }
  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      description: form.description.trim() || undefined,
      tags: form.tags.trim() || undefined,
      status: form.status,
      spots: spots.map((spot, index) => ({
        spotName: spot.spotName.trim(),
        highlight: spot.highlight?.trim() || undefined,
        sortOrder: index + 1,
        sourceRef: spot.sourceRef,
      })),
    }
    if (editingId.value == null) {
      await createRoute(payload)
      showToast('路线已创建', 'success')
    } else {
      await updateRoute(editingId.value, payload)
      showToast('路线已保存', 'success')
    }
    dialogVisible.value = false
    await loadRoutes()
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    submitting.value = false
  }
}

async function removeRoute(item: RouteItem) {
  try {
    await ElMessageBox.confirm(`确定删除路线「${item.name}」吗？删除后游客端将不再展示。`, '删除路线', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteRoute(item.id)
    showToast('路线已删除', 'success')
    await loadRoutes()
  } catch {
    // 请求失败已由请求层统一提示
  }
}
</script>

<template>
  <section class="page narrow-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">路线配置</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <p class="route-hint">配置游客端展示的推荐路线与讲解重点，停用的路线不会出现在游客端。</p>
      <p v-if="loading" class="route-hint">加载中…</p>
      <div v-for="(item, index) in routes" :key="item.id" class="kb-doc" @click="openEdit(item)">
        <div class="kb-icon">{{ String(index + 1).padStart(2, '0') }}</div>
        <div class="kb-info">
          <h4>{{ item.name }}</h4>
          <p>{{ metaOf(item) }}</p>
        </div>
        <button class="link-btn danger" type="button" @click.stop="removeRoute(item)">删除</button>
      </div>
      <p v-if="!loading && routes.length === 0" class="route-hint">暂无路线，点击下方新增。</p>
      <button class="btn outline sm" type="button" @click="openCreate">新增路线</button>
    </div>

    <FormDialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增路线' : '编辑路线'"
      :model="form"
      :rules="rules"
      :loading="submitting"
      width="620px"
      @confirm="handleConfirm"
    >
      <el-form-item label="路线名称" prop="name">
        <el-input v-model="form.name" maxlength="100" show-word-limit />
      </el-form-item>
      <el-form-item label="路线简介">
        <el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" show-word-limit />
      </el-form-item>
      <el-form-item label="兴趣标签">
        <div style="width: 100%">
          <el-input v-model="form.tags" placeholder="英文逗号分隔，如：亲子,自然" />
          <div v-if="tagOptions.length" class="tag-options">
            <button
              v-for="tag in tagOptions"
              :key="tag"
              class="tag"
              type="button"
              :class="{ on: form.tags.split(',').map((item) => item.trim()).includes(tag) }"
              @click="toggleTag(tag)"
            >
              {{ tag }}
            </button>
          </div>
        </div>
      </el-form-item>
      <el-form-item label="上线状态">
        <el-radio-group v-model="form.status">
          <el-radio-button value="ENABLED">启用</el-radio-button>
          <el-radio-button value="DISABLED">停用</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="讲解点">
        <div style="width: 100%">
          <div v-for="(spot, index) in form.spots" :key="index" class="spot-edit-row">
            <span class="spot-edit-index">{{ index + 1 }}</span>
            <el-input v-model="spot.spotName" placeholder="讲解点名称" />
            <el-input v-model="spot.highlight" placeholder="讲解重点" />
            <button class="link-btn danger" type="button" @click="removeSpot(index)">移除</button>
          </div>
          <button class="btn outline sm" type="button" @click="addSpot">添加讲解点</button>
        </div>
      </el-form-item>
    </FormDialog>
  </section>
</template>
