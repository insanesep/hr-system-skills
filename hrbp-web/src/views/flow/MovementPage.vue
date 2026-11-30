<template>
  <div>
    <PageHead icon="动" title="调岗晋升" sub="异动类型按职级自动判定（晋升/降职/调岗），生效日自动回写任职记录":steps="[{ label: '入职', path: '/hr/onboarding/list' },{ label: '转正', path: '/hr/regularization/list' },{ label: '异动生效', active: true },{ label: '离职', path: '/hr/offboarding/list' }]" steps-note="原任职结束 = 生效前一日，新任职自生效日起" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button type="primary" @click="openCreate">发起异动</el-button>
      </template>
    </QueryForm>

    <ProTable title="异动台账" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="mvNo" label="异动单号" width="135" />
        <el-table-column prop="empName" label="姓名" width="80" />
        <el-table-column prop="mvType" label="类型" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 晋升: 'success', 降职: 'danger', 调岗: 'primary' }[row.mvType]">{{ row.mvType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="原职位/职级" min-width="150">
          <template #default="{ row }">{{ row.fromPosition }} / {{ row.fromLevel }}</template>
        </el-table-column>
        <el-table-column label="目标职位/职级" min-width="150">
          <template #default="{ row }">{{ row.toPosition }} / {{ row.toLevel }}</template>
        </el-table-column>
        <el-table-column prop="toDept" label="目标部门" width="120" />
        <el-table-column prop="effectiveDate" label="生效日期" width="100" />
        <el-table-column prop="docStatus" label="状态" width="85">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 草稿: 'info', 待审批: 'warning', 待生效: 'primary', 已生效: 'success', 已驳回: 'danger', 生效冲突: 'danger' }[row.docStatus]">{{ row.docStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.docStatus === '草稿'" link type="primary" @click="onSubmit(row)">提交</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="success" @click="onApprove(row, true)">通过</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="danger" @click="onApprove(row, false)">驳回</el-button>
                      <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无异动单" /></template>
      </el-table>

    <DetailDrawer v-model="detailDrawer" :title="detailTitle" :groups="detailGroups">
      <ApprovalSteps biz-type="异动" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <div v-if="detail?.verifyStatus === '生效冲突'" class="conflict-box">
        <el-alert type="error" :closable="false" title="生效冲突：目标编制缺额为负或目标部门异常，调整后点击「重新生效」" />
        <el-button size="small" type="warning" style="margin-top:8px" @click="onRetryApply">重新生效</el-button>
      </div>

      <ApprovalSteps biz-type="异动" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <div v-if="detail?.verifyStatus === '生效冲突'" class="conflict-box">
        <el-alert type="error" :closable="false" title="生效冲突：目标编制缺额为负或目标部门异常，调整后点击「重新生效」" />
        <el-button size="small" type="warning" style="margin-top:8px" @click="onRetryApply">重新生效</el-button>
      </div>

      <ApprovalTimeline biz-type="异动" :biz-id="detail?.id" />
    </DetailDrawer>
    </ProTable>

    <FormDrawer v-model="dialog" title="发起异动（类型按职级自动判定）" :width="560" submit-text="创建（草稿）" @submit="onCreate">
      <el-form :model="form" label-width="90px">
        <el-form-item label="员工" required>
          <el-select v-model="form.empId" filterable style="width:100%" @change="onEmpPick">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo} ${e.positionName}/${e.jobLevel}）`" :value="Number(e.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标部门" required>
          <el-cascader v-model="toDeptPath" :options="deptTree" :props="{ label: 'deptName', value: 'id' }" style="width:100%" />
        </el-form-item>
        <el-form-item label="目标职位" required><el-input v-model="form.toPosition" /></el-form-item>
        <el-form-item label="目标职级">
          <el-select v-model="form.toLevel" clearable>
            <el-option v-for="l in levelCodes" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="生效日期" required>
          <el-date-picker v-model="form.effectiveDate" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="异动原因"><el-input v-model="form.reason" type="textarea" :rows="2" /></el-form-item>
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
import ApprovalSteps from '../../components/ApprovalSteps.vue'
import { getMovementPage, createMovement, submitMovement, approveMovement, retryApply } from '../../api/flow'
import { getAllEmployees } from '../../api/employee'
import { getDeptTree, getLevelMatrix } from '../../api/org'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const detailDrawer = ref(false)
const detail = ref(null)
const detailTitle = computed(() => (detail.value?.empName || '') + ' 异动详情')
const detailGroups = computed(() => {
  const d = detail.value || {}
  return [
    { title: '异动信息', fields: [
      { label: '异动单号', value: d.mvNo },
      { label: '姓名', value: d.empName },
      { label: '异动类型', value: d.mvType, tag: true, tagType: 'primary' },
      { label: '生效日期', value: d.effectiveDate },
      { label: '单据状态', value: d.docStatus, tag: true, tagType: 'success' },
      { label: '异动原因', value: d.reason, full: true }
    ] },
    { title: '原信息', fields: [
      { label: '原部门', value: d.fromDept },
      { label: '原职位', value: d.fromPosition },
      { label: '原职级', value: d.fromLevel }
    ] },
    { title: '目标信息', fields: [
      { label: '目标部门', value: d.toDept },
      { label: '目标职位', value: d.toPosition },
      { label: '目标职级', value: d.toLevel },
      { label: '目标缺额', value: d.toVacancy }
    ] }
  ]
})

function openDetail(row) {
  detail.value = row
  detailDrawer.value = true
}
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ docStatus: undefined, keyword: undefined })
const fields = [
  { key: 'keyword', label: '姓名', type: 'input', width: '140px' },
  { key: 'docStatus', label: '单据状态', type: 'select', options: ['草稿', '待审批', '待生效', '已生效', '已驳回'] }
]
const dialog = ref(false)
const form = ref({})
const employees = ref([])
const deptTree = ref([])
const toDeptPath = ref(null)
const levelCodes = ref([])

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getMovementPage({ docStatus: query.value.docStatus || undefined, pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

function findDept(nodes, id) {
  for (const n of nodes) {
    if (String(n.id) === String(id)) return n
    const r = findDept(n.children || [], id); if (r) return r
  }
  return null
}

async function openCreate() {
  employees.value = await getAllEmployees()
  if (!deptTree.value.length) deptTree.value = await getDeptTree()
  const m = await getLevelMatrix()
  levelCodes.value = Object.values(m).flat().map(l => l.levelCode)
  form.value = {}
  toDeptPath.value = null
  dialog.value = true
}

function onEmpPick(id) {
  const e = employees.value.find(x => Number(x.id) === id)
  if (e) form.value.toLevel = e.jobLevel
}

async function onCreate() {
  const leaf = toDeptPath.value?.[toDeptPath.value.length - 1]
  form.value.toDeptId = leaf ? Number(leaf) : null
  form.value.toDept = leaf ? findDept(deptTree.value, leaf)?.deptName : null
  await createMovement(form.value)
  ElMessage.success('已创建，提交后进入审批')
  dialog.value = false
  load(1)
}

async function onSubmit(row) {
  await submitMovement(row.id)
  ElMessage.success('已提交')
  load()
}

async function onApprove(row, pass) {
  const { value } = await ElMessageBox.prompt('审批意见（选填）', pass ? '审批通过' : '驳回', { confirmButtonText: '确认', cancelButtonText: '取消' })
  await approveMovement(row.id, pass, value || '')
  ElMessage.success(pass ? '已通过' : '已驳回')
  load()
}

async function onRetryApply() {
  await retryApply(detail.value.id)
  ElMessage.success('已重新生效')
  detailDrawer.value = false
  load()
}

onMounted(load)
</script>
