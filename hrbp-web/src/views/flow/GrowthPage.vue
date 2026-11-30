<template>
  <el-card shadow="never">
    <PageHead icon="长" title="员工成长记录" sub="事件总线：9 个来源模块按幂等键写入，更正/撤销同步标记" :steps="[{ label: '来源模块业务操作', active: true },{ label: '成长事件（只读）', active: true }]" steps-note="幂等键 = 来源单据号 + 版本 + 事件类型" />
    <QueryForm v-model="query" :fields="fields" @search="onQuerySearch" @reset="onQuerySearch" />

    <el-row :gutter="16">
      <el-col :span="query.empId ? 10 : 24">
        <ProTable title="成长事件" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
        <el-table :data="list" border highlight-current-row @row-click="row => onEmpChange(row.empId)">
          <el-table-column prop="eventDate" label="日期" width="100" />
          <el-table-column prop="empName" label="姓名" width="80" />
          <el-table-column prop="eventType" label="类型" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="eventColor(row.eventType)">{{ row.eventType }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="事件" min-width="140" show-overflow-tooltip />
          <el-table-column prop="sourceModule" label="来源" width="90" />
          <el-table-column prop="eventStatus" label="状态" width="80">
            <template #default="{ row }">
              <el-tag size="small" :type="row.eventStatus === '有效' ? 'success' : 'info'">{{ row.eventStatus }}</el-tag>
            </template>
          </el-table-column>
        </el-table>        </ProTable>
      </el-col>
      <el-col :span="14" v-if="query.empId">
        <el-card shadow="never">
          <template #header>成长时间线</template>
          <el-timeline v-if="timeline.length">
            <el-timeline-item v-for="e in timeline" :key="e.id" :timestamp="e.eventDate" placement="top"
                              :type="timelineColor(e.eventType)" :hollow="e.eventStatus !== '有效'">
              <b>{{ e.title }}</b>
              <div style="color:#666;font-size:13px;margin-top:4px">{{ e.summary }}</div>
              <div style="color:#bbb;font-size:12px;margin-top:2px">{{ e.sourceModule }} · {{ e.sourceNo }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无成长事件" />
        </el-card>
      </el-col>
    </el-row>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getGrowthPage, getGrowthTimeline } from '../../api/flow'
import { getAllEmployees } from '../../api/employee'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import ProTable from '../../components/ProTable.vue'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = ref({ empId: undefined, eventType: undefined, keyword: undefined })
const pageNum = ref(1)
const pageSize = ref(20)
const fields = [
  { key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 标题', width: '160px' },
  { key: 'eventType', label: '事件类型', type: 'select', options: ['入职','转正','转正延期','转正未通过','调岗','晋升','降职','绩效','离职','合同签订','合同续签','合同解除'], width: '140px' },
  { key: 'empId', label: '员工时间线', type: 'employee' }
]
const employees = ref([])
const timeline = ref([])

function eventColor(t) {
  if (['入职', '转正', '晋升'].includes(t)) return 'success'
  if (['离职', '转正未通过', '降职', '合同解除'].includes(t)) return 'danger'
  if (['调岗', '合同续签'].includes(t)) return 'primary'
  return 'warning'
}
function timelineColor(t) {
  if (['入职', '转正', '晋升'].includes(t)) return 'success'
  if (['离职', '转正未通过', '降职'].includes(t)) return 'danger'
  return 'primary'
}

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getGrowthPage({ empId: query.value.empId || undefined, eventType: query.value.eventType || undefined, keyword: query.value.keyword || undefined, pageNum: pageNum.value, pageSize: 20 })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

async function onEmpChange(id) {
  query.value.empId = id ? Number(id) : null
  timeline.value = query.value.empId ? await getGrowthTimeline(query.value.empId) : []
  load(1)
}

async function onQuerySearch() {
  timeline.value = query.value.empId ? await getGrowthTimeline(query.value.empId) : []
  load(1)
}

onMounted(async () => {
  load()
  employees.value = await getAllEmployees()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; flex-wrap: wrap; }
</style>
