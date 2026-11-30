<template>
  <el-sub-menu v-if="menu.children?.length" :index="menu.path || String(menu.id)">
    <template #title>
      <el-icon v-if="!depth"><component :is="menu.icon || 'Folder'" /></el-icon>
      <span>{{ menu.menuName }}</span>
    </template>
    <MenuItem v-for="child in menu.children" :key="child.id" :menu="child" :depth="depth + 1" />
  </el-sub-menu>
  <el-menu-item v-else :index="menu.path">
    <el-icon v-if="!depth"><component :is="menu.icon || 'Document'" /></el-icon>
    <span v-if="depth" class="dot" />{{ menu.menuName }}
  </el-menu-item>
</template>

<script setup>
defineOptions({ name: 'MenuItem' })
defineProps({
  menu: { type: Object, required: true },
  depth: { type: Number, default: 0 }
})
</script>

<style scoped>
.dot {
  display: inline-block; width: 5px; height: 5px; border-radius: 50%;
  background: currentColor; opacity: .4; margin-right: 8px; vertical-align: middle;
}
</style>
