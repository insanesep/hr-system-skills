<template>
  <div>
    <PageHead icon="转" title="转正管理" sub="试用期评估（1-5 分）→ 审批生效，延期以一次为限且总试用期 ≤6 个月":steps="[{ label: '入职', path: '/hr/onboarding/list' },{ label: '转正评估', active: true },{ label: '异动', path: '/hr/movement/list' },{ label: '离职', path: '/hr/offboarding/list' }]" steps-note="生效回写员工档案转正日期" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)" />

    <ProTable title="转正台账" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="regNo" label="转正单号" width="135" />
        <el-table-column prop="empName" label="姓名" width="90" />
        <el-table-column prop="deptName" label="部门" width="110" />
        <el-table-column prop="positionName" label="职位" min-width="140" />
        <el-table-column label="试用期" width="200">
          <template #default="{ row }">{{ row.trialStart }} ~ {{ row.trialEnd }}</template>
        </el-table-column>
        <el-table-column label="剩余" width="90">
          <template #default="{ row }">
            <span v-if="['待评估','待审批'].includes(row.docStatus)"
                  :style="{ color: daysLeft(row) <= 7 ? '#f56c6c' : '#67c23a' }">{{ daysLeft(row) }} 天</span>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column prop="evalScore" label="评估分" width="80" align="right">
          <template #default="{ row }">{{ row.evalScore ?? '—' }}</template>
        </el-table-column>
        <el-table-column prop="docStatus" label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 待评估: 'primary', 待审批: 'warning', 已转正: 'success', 已延期: 'warning', 未通过: 'danger' }[row.docStatus]">{{ row.docStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.docStatus === '待评估'" link type="primary" @click="openEval(row)">评估</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="success" @click="onApprove(row, true)">通过</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="danger" @click="onApprove(row, false)">不通过</el-button>
                      <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无转正单" /></template>
      </el-table>

    <DetailDrawer v-model="detailDrawer" :title="detailTitle" :groups="detailGroups">
      <ApprovalTimeline biz-type="转正" :biz-id="detail?.id" />
    </DetailDrawer>
    </ProTable>

    <FormDrawer v-model="dialog" title="转正评估" :width="480" submit-text="提交评估" @submit="onEval">
      <el-form label-width="90px">
        <el-form-item label="评估总分">
          <el-rate v-model="evalScore" :max="5" show-score />
        </el-form-item>
        <el-form-item label="评估结论">
          <el-radio-group v-model="evalConclusion">
            <el-radio value="通过">通过</el-radio><el-radio value="延期">延期（+2月，上限6月）</el-radio><el-radio value="不通过">不通过</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import ProTable from '../../components/ProTable.vue'
import DetailDrawer from '../../components/DetailDrawer.vue'
import ApprovalTimeline from '../../components/ApprovalTimeline.vue'
import { getRegPage, submitRegEval, approveReg } from '../../api/flow'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const detailDrawer = ref(false)
const detail = ref(null)
const detailTitle = computed(() => (detail.value?.empName || '') + ' 转正详情')
const detailGroups = computed(() => {
  const d = detail.value || {}
  return [{
    title: '转正信息', fields: [
      { label: '转正单号', value: d.regNo },
      { label: '姓名', value: d.empName },
      { label: '部门', value: d.deptName },
      { label: '职位', value: d.positionName },
      { label: '职级', value: d.jobLevel },
      { label: '试用期起', value: d.trialStart },
      { label: '试用期止', value: d.trialEnd },
      { label: '试用期月数', value: d.trialMonths },
      { label: '转正类型', value: d.regType },
      { label: '评估总分', value: d.evalScore },
      { label: '评估结论', value: d.evalConclusion },
      { label: '单据状态', value: d.docStatus, tag: true, tagType: 'success' },
      { label: '实际转正日期', value: d.actualDate },
      { label: '来源入职单', value: d.onboardNo, full: true }
    ]
  }]
})

function openDetail(row) {
  detail.value = row
  detailDrawer.value = true
}
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ keyword: undefined, docStatus: undefined })
const fields = [
  { key: 'keyword', label: '姓名', type: 'input', width: '140px' },
  { key: 'docStatus', label: '单据状态', type: 'select', options: ['待评估', '待审批', '已转正', '已延期', '未通过'] }
]
const dialog = ref(false)
const current = ref(null)
const evalScore = ref(4)
const evalConclusion = ref('通过')

function daysLeft(row) {
  return Math.max(0, Math.ceil((new Date(row.trialEnd) - Date.now()) / 86400000))
}

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getRegPage({ docStatus: query.value.docStatus || undefined, keyword: query.value.keyword || undefined, pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

function openEval(row) {
  current.value = row
  evalScore.value = 4
  evalConclusion.value = '通过'
  dialog.value = true
}

async function onEval() {
  await submitRegEval(current.value.id, { score: evalScore.value, conclusion: evalConclusion.value })
  ElMessage.success('评估已提交，待审批')
  dialog.value = false
  load()
}

async function onApprove(row, pass) {
  await approveReg(row.id, pass)
  ElMessage.success(pass ? '已转正' : '已标记未通过')
  load()
}

onMounted(load)
</script>
