<script setup lang="ts">
import { computed } from 'vue'
import { getCurrentRole } from './permission'
import { filterMenuByRole, menuItems, type MenuItem } from './routes'

const props = withDefaults(defineProps<{ items?: readonly MenuItem[] }>(), {
  items: () => menuItems,
})

const visibleItems = computed<MenuItem[]>(() => filterMenuByRole(props.items, getCurrentRole()))
</script>

<template>
  <nav class="role-menu" aria-label="角色菜单">
    <div v-for="item in visibleItems" :key="item.id" class="role-menu__group">
      <RouterLink class="role-menu__link" :to="item.path">{{ item.title }}</RouterLink>
      <div v-if="item.children?.length" class="role-menu__submenu">
        <RouterLink
          v-for="child in item.children"
          :key="child.id"
          class="role-menu__sublink"
          :to="child.path"
        >
          {{ child.title }}
        </RouterLink>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.role-menu {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.role-menu__link,
.role-menu__sublink {
  display: block;
  padding: 6px 10px;
  border-radius: 4px;
  color: inherit;
  text-decoration: none;
}

.role-menu__link:hover,
.role-menu__sublink:hover {
  background: rgba(127, 127, 127, 0.12);
}

.role-menu__submenu {
  display: flex;
  flex-direction: column;
  padding-left: 12px;
}

.role-menu__sublink {
  font-size: 0.9em;
}
</style>
