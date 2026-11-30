<template>
  <el-drawer v-model="visible" :title="title" :size="width" class="detail-drawer">
    <div class="drawer-body">
      <div v-for="(g, gi) in groups" :key="gi" class="detail-group">
        <h4 v-if="g.title" class="group-title">{{ g.title }}</h4>
        <div class="desc-grid">
          <div v-for="f in g.fields" :key="f.label" class="desc-item" :class="{ full: f.full }">
            <span class="d-label">{{ f.label }}</span>
            <span class="d-value" :class="f.valueClass">
              <el-tag v-if="f.tag" size="small" :type="f.tagType">{{ display(f.value) }}</el-tag>
              <template v-else>{{ display(f.value) }}</template>
            </span>
          </div>
        </div>
      </div>
      <slot />
    </div>
  </el-drawer>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  title: String,
  width: { type: [String, Number], default: 600 },
  groups: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v)
})

function display(v) {
  if (v === null || v === undefined || v === '') return '—'
  return v
}
</script>

<style scoped>
.drawer-body { padding: 20px 24px; overflow-y: auto; }
.detail-group { margin-bottom: 18px; }
.group-title { margin: 0 0 10px; font-size: 14px; font-weight: 600; color: var(--p-text); }
.desc-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 0;
  border: 1px solid var(--p-line); border-radius: 8px; overflow: hidden;
}
.desc-item {
  display: flex; min-height: 40px;
  border-bottom: 1px solid var(--p-line);
}
.desc-item.full { grid-column: 1 / -1; }
.desc-item:nth-last-child(1), .desc-item:nth-last-child(2):not(.full) { border-bottom: 0; }
.d-label {
  width: 110px; flex: none; padding: 9px 12px;
  background: #f8fafc; color: var(--p-muted); font-size: 12px;
  border-right: 1px solid var(--p-line);
}
.d-value { flex: 1; padding: 9px 12px; font-size: 13px; color: var(--p-text); word-break: break-all; }
</style>
