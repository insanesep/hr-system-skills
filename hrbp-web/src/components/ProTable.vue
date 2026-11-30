<template>
  <div class="pro-table" :class="`pro-density-${density}`">
    <!-- 表格标题栏 -->
    <div class="pro-head">
      <div class="pro-title">
        <slot name="title">
          <span class="title-text">{{ title }}</span>
          <span v-if="total != null" class="title-count">共 {{ total }} 条</span>
        </slot>
      </div>
      <div class="pro-tools">
        <slot name="tools" />
        <el-tooltip content="刷新" placement="top">
          <el-icon class="tool-icon" @click="$emit('refresh')"><Refresh /></el-icon>
        </el-tooltip>
        <el-tooltip content="密度" placement="top">
          <el-dropdown trigger="click" @command="d => density = d">
            <el-icon class="tool-icon"><Grid /></el-icon>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="comfort" :class="{ active: density === 'comfort' }">宽松</el-dropdown-item>
                <el-dropdown-item command="default" :class="{ active: density === 'default' }">默认</el-dropdown-item>
                <el-dropdown-item command="compact" :class="{ active: density === 'compact' }">紧凑</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-tooltip>
      </div>
    </div>
    <!-- 表格主体 -->
    <div class="pro-body" v-loading="loading">
      <slot />
    </div>
    <!-- 分页 -->
    <div v-if="total != null" class="pro-pager">
      <el-pagination background layout="total, sizes, prev, pager, next, jumper"
                     :total="total" :current-page="pageNum" :page-size="pageSize"
                     :page-sizes="[10, 20, 50]"
                     @update:current-page="v => $emit('update:pageNum', v)"
                     @update:page-size="v => $emit('update:pageSize', v)"
                     @current-change="$emit('page-change')"
                     @size-change="$emit('size-change')" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Refresh, Grid } from '@element-plus/icons-vue'

defineProps({
  title: String,
  total: { type: Number, default: null },
  pageNum: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 },
  loading: Boolean
})
defineEmits(['update:pageNum', 'update:pageSize', 'refresh', 'page-change', 'size-change'])

const density = ref('default')
</script>

<style scoped>
.pro-table {
  background: #fff;
  border: 1px solid var(--p-line);
  border-radius: var(--p-radius);
  box-shadow: var(--p-shadow);
  overflow: hidden;
}
.pro-head {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 12px 16px; border-bottom: 1px solid var(--p-line); min-height: 48px;
}
.pro-title .title-text { font-size: 14px; font-weight: 600; color: var(--p-text); }
.pro-title .title-count { font-size: 12px; color: var(--p-subtle); margin-left: 8px; }
.pro-tools { display: flex; align-items: center; gap: 12px; }
.tool-icon { font-size: 16px; color: var(--p-muted); cursor: pointer; transition: color .15s; }
.tool-icon:hover { color: var(--p-primary); }
.pro-body { padding: 0 16px; overflow-x: auto; }
.pro-body :deep(.el-table--border) { border: none !important; }
.pro-pager {
  display: flex; justify-content: flex-end;
  padding: 12px 16px; border-top: 1px solid var(--p-line);
}
.pro-tools :deep(.el-dropdown) { display: flex; }
.pro-tools :deep(.active) { color: var(--p-primary); font-weight: 600; }
</style>
