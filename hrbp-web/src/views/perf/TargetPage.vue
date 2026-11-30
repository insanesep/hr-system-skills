<template>
  <el-card shadow="never">
    <PageHead icon="目" title="绩效目标管理" sub="目标设定：权重合计必须 100%，确认生效自动生成考核表与评价项快照":steps="[{ label: '参数', path: '/hr/performance/config' },{ label: '目标设定', active: true },{ label: '评价', path: '/hr/performance/review' },{ label: '通晒', path: '/hr/performance/calibration' }]" steps-note="对齐仅展示不参与计算" />
    <QueryForm v-model="query" :fields="fields" @search="load" @reset="load">
      <template #actions>
        <el-button type="primary" @click="openEdit">编辑目标</el-button>
        <el-button type="success" @click="onSubmit" :disabled="!targets.length">提交</el-button>
        <el-button type="warning" @click="onConfirm(true)" :disabled="!targets.length">确认生效</el-button>
        <span :style="{ marginLeft: '8px', fontWeight: 600, color: weightTotal === 100 ? '#67c23a' : '#f56c6c' }">
          权重合计 {{ weightTotal }}%
        </span>
      </template>
    </QueryForm>
    <el-table :data="targets" border v-loading="loading">
      <el-table-column prop="title" label="目标标题" min-width="180" />
      <el-table-column prop="metricDesc" label="指标描述" min-width="200" show-overflow-tooltip />
      <el-table-column prop="standard" label="衡量标准" min-width="160" show-overflow-tooltip />
      <el-table-column prop="weight" label="权重%" width="90" align="right" />
      <el-table-column prop="progress" label="进度%" width="90" align="right" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag size="small" :type="{ 草稿: 'info', 待确认: 'warning', 已生效: 'success', 已归档: 'info' }[row.status]">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!targets.length && !loading" description="暂无目标，点击「编辑目标」添加" />

    <FormDrawer v-model="dialog" title="编辑绩效目标（权重合计须 100%）" :width="720" submit-text="保存草稿" :disabled="editWeightTotal !== 100" @submit="onSave">
      <div v-for="(t, i) in editList" :key="i" class="target-row">
        <el-input v-model="t.title" placeholder="目标标题" style="width:180px" />
        <el-input v-model="t.metricDesc" placeholder="指标描述" style="width:200px" />
        <el-input v-model="t.standard" placeholder="衡量标准" style="width:140px" />
        <el-input-number v-model="t.weight" :min="0" :max="100" placeholder="权重" style="width:90px" />
        <el-select v-model="t.alignedTo" placeholder="对齐" clearable style="width:100px">
          <el-option v-for="a in alignOptions" :key="a.id" :label="a.title" :value="Number(a.id)" />
        </el-select>
        <el-button link type="danger" @click="editList.splice(i, 1)">删除</el-button>
      </div>
      <el-button size="small" @click="editList.push({ title: '', metricDesc: '', standard: '', weight: 0 })">+ 添加目标</el-button>
      <div style="margin-top:10px;font-weight:600" :style="{ color: editWeightTotal === 100 ? '#67c23a' : '#f56c6c' }">
        当前合计 {{ editWeightTotal }}%
      </div>
    </FormDrawer>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getPeriods, getTargets, saveTargets, submitTargets, confirmTargets } from '../../api/perf'
import { getAllEmployees } from '../../api/employee'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import FormDrawer from '../../components/FormDrawer.vue'

const periods = ref([])
const employees = ref([])
const query = ref({ periodId: undefined, empId: undefined })
const fields = ref([
  { key: 'periodId', label: '考核周期', type: 'select', options: [], width: '170px' },
  { key: 'empId', label: '员工', type: 'employee' }
])
const periodId = computed({ get: () => query.value.periodId, set: v => query.value.periodId = v })
const empId = computed({ get: () => query.value.empId, set: v => query.value.empId = v })
const targets = ref([])
const loading = ref(false)
const dialog = ref(false)
const editList = ref([])

const weightTotal = computed(() => targets.value.reduce((s, t) => s + (t.weight || 0), 0))
const editWeightTotal = computed(() => editList.value.reduce((s, t) => s + (t.weight || 0), 0))

const alignOptions = ref([])

async function load() {
  if (!periodId.value) return
  loading.value = true
  try {
    targets.value = await getTargets({ periodId: periodId.value, empId: empId.value || undefined })
    alignOptions.value = await getTargets({ periodId: periodId.value })
  } finally { loading.value = false }
}

function openEdit() {
  if (!empId.value) return ElMessage.warning('请先选择员工')
  editList.value = targets.value.length
    ? targets.value.map(t => ({ title: t.title, metricDesc: t.metricDesc, standard: t.standard, weight: t.weight }))
    : [{ title: '', metricDesc: '', standard: '', weight: 0 }]
  dialog.value = true
}

async function onSave() {
  const emp = employees.value.find(x => Number(x.id) === empId.value)
  await saveTargets({ periodId: periodId.value, empId: empId.value, empName: emp?.empName, targets: editList.value })
  ElMessage.success('已保存草稿')
  dialog.value = false
  load()
}

async function onSubmit() {
  await submitTargets(periodId.value, empId.value)
  ElMessage.success('已提交，待确认')
  load()
}

async function onConfirm(confirm) {
  await confirmTargets({ periodId: periodId.value, empId: empId.value, confirm, reason: '' })
  ElMessage.success('目标已生效，考核表已生成')
  load()
}

onMounted(async () => {
  periods.value = await getPeriods()
  fields.value[0].options = periods.value.map(p => ({ label: `${p.periodName}（${p.stage}）`, value: Number(p.id) }))
  if (periods.value.length) query.value.periodId = Number(periods.value[0].id)
  load()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; flex-wrap: wrap; align-items: center; }
.target-row { display: flex; gap: 8px; margin-bottom: 8px; }
</style>
