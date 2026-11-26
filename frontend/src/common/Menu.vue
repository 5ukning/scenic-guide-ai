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
      <RouterLink class="role-menu__link" :to="item.path">
        <span v-if="item.icon" class="role-menu__icon" aria-hidden="true">{{ item.icon }}</span>
        <span class="role-menu__text">{{ item.title }}</span>
      </RouterLink>
      <div v-if="item.children?.length" class="role-menu__submenu">
        <RouterLink
          v-for="child in item.children"
          :key="child.id"
          class="role-menu__sublink"
          :to="child.path"
        >
          <span class="role-menu__text">{{ child.title }}</span>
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
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 10px;
  border-radius: 4px;
  color: inherit;
  text-decoration: none;
}

.role-menu__icon {
  display: grid;
  flex: 0 0 24px;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 6px;
  background: rgba(127, 127, 127, 0.18);
  font-size: 12px;
}

.role-menu__link.router-link-exact-active {
  background: rgba(64, 128, 255, 0.24);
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
