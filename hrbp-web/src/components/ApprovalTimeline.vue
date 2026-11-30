<template>
  <div class="approval-timeline">
    <h4 class="title">审批记录</h4>
    <el-timeline v-if="records.length">
      <el-timeline-item v-for="r in records" :key="r.id" :timestamp="fmtTime(r.createTime)" placement="top"
                        :type="r.action === '通过' ? 'success' : (r.action === '驳回' ? 'danger' : 'primary')">
        <div class="line">
          <b>{{ r.stepName }}</b>
          <el-tag size="small" :type="tagType(r.action)">{{ r.action }}</el-tag>
          <span class="approver">{{ r.approver }}</span>
        </div>
        <div v-if="r.opinion" class="opinion">{{ r.opinion }}</div>
      </el-timeline-item>
    </el-timeline>
    <el-empty v-else description="暂无审批记录" :image-size="50" />
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { getApprovals } from '../api/system'

const props = defineProps({
  bizType: { type: String, required: true },
  bizId: [String, Number]
})

const records = ref([])

function fmtTime(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}
function tagType(action) {
  return { 通过: 'success', 驳回: 'danger', 提交: 'primary', 加签: 'warning' }[action] || 'info'
}

async function load() {
  if (!props.bizId) { records.value = []; return }
  records.value = await getApprovals(props.bizType, props.bizId)
}

watch(() => props.bizId, load)
onMounted(load)
</script>

<style scoped>
.title { margin: 0 0 10px; font-size: 14px; font-weight: 600; }
.line { display: flex; align-items: center; gap: 8px; }
.approver { color: var(--p-muted); font-size: 12px; }
.opinion { margin-top: 4px; font-size: 12px; color: var(--p-muted); }
</style>
