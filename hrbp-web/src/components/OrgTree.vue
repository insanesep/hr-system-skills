<template>
  <div class="org-tree">
    <OrgTreeNode v-for="node in data" :key="node.id" :node="node" :depth="0"
                 :selected-id="selectedId" @select="$emit('select', $event)" @add-child="$emit('add-child', $event)" />
    <el-empty v-if="!data?.length" description="暂无组织数据" :image-size="60" />
  </div>
</template>

<script setup>
import OrgTreeNode from './OrgTreeNode.vue'

defineProps({
  data: { type: Array, default: () => [] },
  selectedId: [String, Number]
})
defineEmits(['select', 'add-child'])
</script>

<style scoped>
.org-tree { padding: 8px 4px; }
</style>
