<template>
  <div>
    <PageHead icon="离" title="离职管理" sub="确认离职四前置：审批通过 + 最后工作日≤今天 + 交接完成 + 无进行中异动":steps="[{ label: '入职', path: '/hr/onboarding/list' },{ label: '转正', path: '/hr/regularization/list' },{ label: '异动', path: '/hr/movement/list' },{ label: '离职确认', active: true }]" steps-note="回写员工离职/任职结束/合同解除/成长事件" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button type="primary" @click="openCreate">发起离职</el-button>
      </template>
    </QueryForm>

    <ProTable title="离职台账" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="offNo" label="离职单号" width="135" />
        <el-table-column prop="empName" label="姓名" width="90" />
        <el-table-column prop="positionName" label="职位" min-width="140" />
        <el-table-column prop="offType" label="离职类型" width="110" />
        <el-table-column prop="lastWorkDate" label="最后工作日" width="105" />
        <el-table-column prop="handoverStatus" label="交接" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.handoverStatus === '已完成' ? 'success' : 'warning'">{{ row.handoverStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="docStatus" label="状态" width="85">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 草稿: 'info', 待审批: 'warning', 待离职: 'primary', 待确认: 'primary', 已离职: 'success', 已撤销: 'info' }[row.docStatus]">{{ row.docStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="270" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.docStatus === '草稿'" link type="primary" @click="onSubmit(row)">提交</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="success" @click="onApprove(row, true)">通过</el-button>
            <el-button v-if="row.docStatus === '待审批'" link type="danger" @click="onApprove(row, false)">撤销</el-button>
            <el-button v-if="['待离职','待确认'].includes(row.docStatus) && row.handoverStatus !== '已完成'" link type="primary" @click="onHandover(row)">交接完成</el-button>
            <el-button v-if="['待离职','待确认'].includes(row.docStatus)" link type="success" @click="onConfirm(row)">确认离职</el-button>
                      <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无离职单" /></template>
      </el-table>

    <DetailDrawer v-model="detailDrawer" :title="detailTitle" :groups="detailGroups">
      <h4 class="group-title">交接事项</h4>
      <el-table :data="handoverItems" border size="small" style="margin-bottom:16px">
        <el-table-column prop="itemType" label="类型" width="110" />
        <el-table-column prop="itemName" label="事项" min-width="160" />
        <el-table-column label="必备" width="70">
          <template #default="{ row }">
            <el-tag v-if="row.isRequired" size="small" type="danger">必备</el-tag><span v-else style="color:#bbb">可选</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 待处理: 'warning', 已完成: 'success', 不适用: 'info' }[row.status]">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button v-if="row.status !== '已完成'" link type="success" @click="onItemDone(row)">完成</el-button>
            <el-button v-if="row.status !== '不适用'" link type="info" @click="onItemNa(row)">不适用</el-button>
          </template>
        </el-table-column>
      </el-table>

      <ApprovalSteps biz-type="离职" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <h4 class="group-title">交接事项</h4>
      <el-table :data="handoverItems" border size="small" style="margin-bottom:16px">
        <el-table-column prop="itemType" label="类型" width="110" />
        <el-table-column prop="itemName" label="事项" min-width="160" />
        <el-table-column label="必备" width="70">
          <template #default="{ row }">
            <el-tag v-if="row.isRequired" size="small" type="danger">必备</el-tag><span v-else style="color:#bbb">可选</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 待处理: 'warning', 已完成: 'success', 不适用: 'info' }[row.status]">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button v-if="row.status !== '已完成'" link type="success" @click="onItemDone(row)">完成</el-button>
            <el-button v-if="row.status !== '不适用'" link type="info" @click="onItemNa(row)">不适用</el-button>
          </template>
        </el-table-column>
      </el-table>

      <ApprovalSteps biz-type="离职" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <ApprovalTimeline biz-type="离职" :biz-id="detail?.id" />
    </DetailDrawer>
    </ProTable>

    <FormDrawer v-model="dialog" title="发起离职" :width="520" submit-text="创建（草稿）" @submit="onCreate">
      <el-form :model="form" label-width="90px">
        <el-form-item label="员工" required>
          <el-select v-model="form.empId" filterable style="width:100%">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo}）`" :value="Number(e.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="离职类型" required>
          <el-select v-model="form.offType">
            <el-option v-for="t in ['主动离职','协商一致','公司单方','合同到期不续签','试用期不通过','退休','其他']" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="最后工作日" required>
          <el-date-picker v-model="form.lastWorkDate" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="离职原因"><el-input v-model="form.offReason" type="textarea" :rows="2" /></el-form-item>
      </el-form>
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import ProTable from '../../components/ProTable.vue'
import DetailDrawer from '../../components/DetailDrawer.vue'
import ApprovalTimeline from '../../components/ApprovalTimeline.vue'
import ApprovalSteps from '../../components/ApprovalSteps.vue'
import { getOffboardingPage, createOffboarding, submitOffboarding, approveOffboarding, updateHandover, confirmOffboarding, getHandoverItems, updateHandoverItem } from '../../api/flow'
import { getAllEmployees } from '../../api/employee'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const detailDrawer = ref(false)
const detail = ref(null)
const handoverItems = ref([])
const detailTitle = computed(() => (detail.value?.empName || '') + ' 离职详情')
const detailGroups = computed(() => {
  const d = detail.value || {}
  return [
    { title: '离职信息', fields: [
      { label: '离职单号', value: d.offNo },
      { label: '姓名', value: d.empName },
      { label: '部门', value: d.deptName },
      { label: '职位', value: d.positionName },
      { label: '离职类型', value: d.offType, tag: true, tagType: 'warning' },
      { label: '最后工作日', value: d.lastWorkDate },
      { label: '交接状态', value: d.handoverStatus },
      { label: '单据状态', value: d.docStatus, tag: true, tagType: 'success' },
      { label: '离职原因', value: d.offReason, full: true }
    ] },
    { title: '联动处理', fields: [
      { label: '离职面谈', value: d.interviewNote, full: true },
      { label: '绩效处理', value: d.perfStatus },
      { label: '合同解除', value: d.contractStatus }
    ] }
  ]
})

async function openDetail(row) {
  detail.value = row
  detailDrawer.value = true
  handoverItems.value = await getHandoverItems(row.id)
}
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ keyword: undefined, docStatus: undefined })
const fields = [
  { key: 'keyword', label: '姓名', type: 'input', width: '140px' },
  { key: 'docStatus', label: '单据状态', type: 'select', options: ['草稿', '待审批', '待离职', '待确认', '已离职', '已撤销'] }
]
const dialog = ref(false)
const form = ref({})
const employees = ref([])

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getOffboardingPage({ docStatus: query.value.docStatus || undefined, keyword: query.value.keyword || undefined, pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

async function openCreate() {
  employees.value = await getAllEmployees()
  form.value = { offType: '主动离职' }
  dialog.value = true
}

async function onCreate() {
  await createOffboarding(form.value)
  ElMessage.success('已创建')
  dialog.value = false
  load(1)
}

async function onSubmit(row) { await submitOffboarding(row.id); ElMessage.success('已提交'); load() }
async function onApprove(row, pass) { await approveOffboarding(row.id, pass); ElMessage.success(pass ? '已通过' : '已撤销'); load() }
async function onHandover(row) { await updateHandover(row.id, '已完成'); ElMessage.success('交接已完成'); load() }

async function onItemDone(row) {
  await updateHandoverItem(row.id, { status: '已完成' })
  ElMessage.success('已完成')
  handoverItems.value = await getHandoverItems(detail.value.id)
}
async function onItemNa(row) {
  const { value } = await ElMessageBox.prompt('不适用原因', '标记不适用', { confirmButtonText: '确认', cancelButtonText: '取消', inputValidator: v => !!v || '原因必填' })
  await updateHandoverItem(row.id, { status: '不适用', naReason: value })
  ElMessage.success('已标记')
  handoverItems.value = await getHandoverItems(detail.value.id)
}


async function onConfirm(row) {
  await ElMessageBox.confirm(`确认 ${row.empName} 离职？将回写员工状态、结束任职并解除合同`, '确认离职', { type: 'warning' })
  await confirmOffboarding(row.id)
  ElMessage.success('已离职')
  load()
}

onMounted(load)
</script>
