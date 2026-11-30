<template>
  <div class="org-node">
    <div class="node-row" :class="{ 'is-selected': isSelected, 'is-disabled': node.status === 0 }"
         :style="{ paddingLeft: depth * 22 + 8 + 'px' }" @click="$emit('select', node)">
      <!-- 展开箭头 -->
      <span class="arrow" :class="{ open, leaf: !hasChildren }" @click.stop="open = !open">
        <svg v-if="hasChildren" viewBox="0 0 16 16" width="12" height="12"><path d="M6 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
      </span>
      <!-- 层级图标 -->
      <span class="level-icon" :style="{ background: levelStyle.bg, color: levelStyle.color }">{{ levelStyle.char }}</span>
      <!-- 名称与编码 -->
      <span class="name">{{ node.deptName }}</span>
      <span class="code">{{ node.deptCode }}</span>
      <!-- 状态 -->
      <el-tag v-if="node.status === 0" size="small" type="info" class="status-tag">停用</el-tag>
      <!-- 右侧信息：编制 -->
      <span class="quota" v-if="node.quota != null">{{ node.quota }} 编</span>
      <!-- 悬浮操作 -->
      <span class="hover-actions" @click.stop>
        <el-tooltip content="新增下级" placement="top">
          <el-icon class="add-btn" @click="$emit('add-child', node)"><Plus /></el-icon>
        </el-tooltip>
      </span>
    </div>
    <div v-show="open" class="children" :style="{ marginLeft: depth * 22 + 19 + 'px' }">
      <OrgTreeNode v-for="child in node.children" :key="child.id" :node="child" :depth="depth + 1"
                   :selected-id="selectedId" @select="$emit('select', $event)" @add-child="$emit('add-child', $event)" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Plus } from '@element-plus/icons-vue'

defineOptions({ name: 'OrgTreeNode' })
const props = defineProps({
  node: { type: Object, required: true },
  depth: { type: Number, default: 0 },
  selectedId: [String, Number]
})
defineEmits(['select', 'add-child'])

const open = ref(props.depth < 2)
const hasChildren = computed(() => props.node.children?.length > 0)
const isSelected = computed(() => String(props.selectedId) === String(props.node.id))

const LEVELS = {
  公司: { char: '司', bg: '#eef2ff', color: '#4338ca' },
  中心: { char: '心', bg: '#eff4ff', color: '#1e40af' },
  部门: { char: '部', bg: '#eaf7ef', color: '#15803d' },
  小组: { char: '组', bg: '#fff7e6', color: '#b45309' },
  子小组: { char: '子', bg: '#f3f4f6', color: '#6b7280' }
}
const levelStyle = computed(() => LEVELS[props.node.levelType] || LEVELS.部门)
</script>

<style scoped>
.node-row {
  display: flex; align-items: center; gap: 8px;
  height: 38px; padding-right: 10px;
  border-radius: 8px; cursor: pointer;
  transition: background .12s;
  position: relative;
}
.node-row:hover { background: var(--p-primary-weak); }
.node-row.is-selected { background: var(--p-primary-weak); box-shadow: inset 2px 0 0 var(--p-primary); }
.node-row.is-disabled .name { color: var(--p-subtle); text-decoration: line-through; }
.arrow {
  width: 18px; height: 18px; flex: none;
  display: inline-flex; align-items: center; justify-content: center;
  color: var(--p-subtle); border-radius: 4px;
  transition: transform .15s;
}
.arrow.open svg { transform: rotate(90deg); }
.arrow.leaf { visibility: hidden; }
.arrow:hover { background: #e2e8f0; color: var(--p-primary); }
.level-icon {
  width: 22px; height: 22px; border-radius: 6px; flex: none;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 11px; font-weight: 600;
}
.name { font-size: 13px; color: var(--p-text); font-weight: 500; white-space: nowrap; }
.code { font-size: 11px; color: var(--p-subtle); white-space: nowrap; }
.status-tag { flex: none; }
.quota { margin-left: auto; font-size: 11px; color: var(--p-subtle); flex: none; font-variant-numeric: tabular-nums; }
.hover-actions { display: none; flex: none; }
.node-row:hover .hover-actions { display: inline-flex; }
.node-row:hover .quota { display: none; }
.add-btn {
  font-size: 14px; color: var(--p-primary);
  width: 22px; height: 22px; border-radius: 6px;
  display: inline-flex; align-items: center; justify-content: center;
}
.add-btn:hover { background: var(--p-primary); color: #fff; }
.children { border-left: 1px dashed var(--p-line); margin-left: 19px; }
</style>
