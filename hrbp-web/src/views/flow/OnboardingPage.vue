<template>
  <div>
    <PageHead icon="入" title="入职管理" sub="确认入职四前置：计划日期≤今天 + 采集已提交 + 材料已交齐 + 必备准备完成":steps="[{ label: 'Offer 接受', path: '/hr/recruit/workbench' },{ label: '入职确认', active: true },{ label: '转正', path: '/hr/regularization/list' }]" steps-note="确认后自动建档/任职/转正单/待签合同/成长事件" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button type="primary" @click="openCreate">新建入职单</el-button>
      </template>
    </QueryForm>

    <ProTable title="入职台账" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="onboardNo" label="入职单号" width="135" />
        <el-table-column prop="empName" label="姓名" width="90" />
        <el-table-column prop="deptName" label="部门" width="110" />
        <el-table-column prop="positionName" label="职位" min-width="150" />
        <el-table-column prop="planDate" label="计划入职" width="100" />
        <el-table-column prop="collectStatus" label="信息采集" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.collectStatus === '已提交' ? 'success' : 'info'">{{ row.collectStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="materialStatus" label="材料" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.materialStatus === '已交齐' ? 'success' : 'warning'">{{ row.materialStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="docStatus" label="状态" width="85">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 待入职: 'primary', 已入职: 'success', 未到岗: 'danger', 已取消: 'info' }[row.docStatus]">{{ row.docStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.docStatus === '待入职'" link type="success" @click="onConfirm(row)">确认入职</el-button>
            <el-button v-if="row.docStatus === '待入职'" link type="danger" @click="onAbsent(row)">标记未到岗</el-button>
                      <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无入职单" /></template>
      </el-table>

    <DetailDrawer v-model="detailDrawer" :title="detailTitle" :groups="detailGroups">
      <ApprovalSteps biz-type="入职" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <ApprovalSteps biz-type="入职" :biz-id="detail?.id" :current-step="detail?.currentStep || 0" :doc-status="detail?.docStatus" />

      <ApprovalTimeline biz-type="入职" :biz-id="detail?.id" />
    </DetailDrawer>
    </ProTable>

    <FormDrawer v-model="dialog" title="新建入职单" :width="560" submit-text="创建" @submit="onCreate">
      <el-form :model="form" label-width="90px">
        <el-form-item label="姓名" required><el-input v-model="form.empName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="雇佣关系">
          <el-select v-model="form.hireRelation">
            <el-option v-for="h in ['全职','实习生','劳务外包','兼职']" :key="h" :label="h" :value="h" />
          </el-select>
        </el-form-item>
        <el-form-item label="部门" required>
          <el-cascader v-model="deptPath" :options="deptTree" :props="{ label: 'deptName', value: 'id' }" style="width:100%" />
        </el-form-item>
        <el-form-item label="职位" required><el-input v-model="form.positionName" /></el-form-item>
        <el-form-item label="职级"><el-input v-model="form.jobLevel" /></el-form-item>
        <el-form-item label="计划入职" required>
          <el-date-picker v-model="form.planDate" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="信息采集">
          <el-select v-model="form.collectStatus">
            <el-option v-for="s in ['未发送','已发送','已暂存','已提交']" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="材料状态">
          <el-select v-model="form.materialStatus">
            <el-option v-for="s in ['未提交','未交齐','已交齐']" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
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
import { getOnboardingPage, createOnboarding, confirmOnboarding, absentOnboarding } from '../../api/flow'
import { getDeptTree } from '../../api/org'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const detailDrawer = ref(false)
const detail = ref(null)
const detailTitle = computed(() => (detail.value?.empName || '') + ' 入职详情')
const detailGroups = computed(() => {
  const d = detail.value || {}
  return [
    { title: '入职信息', fields: [
      { label: '入职单号', value: d.onboardNo },
      { label: '姓名', value: d.empName },
      { label: '手机号', value: d.phone },
      { label: '雇佣关系', value: d.hireRelation },
      { label: '部门', value: d.deptName },
      { label: '职位', value: d.positionName },
      { label: '职级', value: d.jobLevel },
      { label: '职级差异', value: d.levelDiffFlag ? '存在' : '无' },
      { label: '计划入职', value: d.planDate },
      { label: '实际入职', value: d.actualDate },
      { label: '到岗结果', value: d.onboardResult, tag: true, tagType: 'primary' },
      { label: '单据状态', value: d.docStatus, tag: true, tagType: 'success' }
    ] },
    { title: '采集与材料', fields: [
      { label: '信息采集', value: d.collectStatus },
      { label: '材料状态', value: d.materialStatus }
    ] },
    { title: '招聘快照', fields: [
      { label: '招聘季度', value: d.recruitQuarter },
      { label: '招聘HR', value: d.recruitHr },
      { label: '招聘负责人', value: d.recruitOwner },
      { label: 'Offer发送人', value: d.offerSender },
      { label: '来源Offer', value: d.offerId }
    ] },
    { title: '备注', fields: [{ label: '备注', value: d.remark, full: true }] }
  ]
})

function openDetail(row) {
  detail.value = row
  detailDrawer.value = true
}
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ keyword: undefined, docStatus: undefined, planRange: null })
const fields = [
  { key: 'keyword', label: '姓名', type: 'input', placeholder: '姓名', width: '140px' },
  { key: 'docStatus', label: '单据状态', type: 'select', options: ['待入职', '已入职', '未到岗', '已取消'] },
  { key: 'planRange', label: '计划入职', type: 'daterange' }
]
const dialog = ref(false)
const form = ref({})
const deptTree = ref([])
const deptPath = ref(null)

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getOnboardingPage({
      docStatus: query.value.docStatus || undefined,
      keyword: query.value.keyword || undefined,
      pageNum: pageNum.value, pageSize: pageSize.value
    })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

async function openCreate() {
  if (!deptTree.value.length) deptTree.value = await getDeptTree()
  form.value = { collectStatus: '未发送', materialStatus: '未提交' }
  deptPath.value = null
  dialog.value = true
}

function findDept(nodes, id) {
  for (const n of nodes) {
    if (String(n.id) === String(id)) return n
    const r = findDept(n.children || [], id); if (r) return r
  }
  return null
}

async function onCreate() {
  const leaf = deptPath.value?.[deptPath.value.length - 1]
  form.value.deptId = leaf ? Number(leaf) : null
  form.value.deptName = leaf ? findDept(deptTree.value, leaf)?.deptName : null
  await createOnboarding(form.value)
  ElMessage.success('已创建')
  dialog.value = false
  load(1)
}

async function onConfirm(row) {
  await ElMessageBox.confirm(`确认 ${row.empName} 今日到岗入职？将自动创建员工档案、转正单与待签合同`, '确认入职', { type: 'warning' })
  await confirmOnboarding(row.id)
  ElMessage.success('已入职，员工档案已生成')
  load()
}

async function onAbsent(row) {
  const { value } = await ElMessageBox.prompt('爽约原因', '标记未到岗', { confirmButtonText: '确认', cancelButtonText: '取消' })
  await absentOnboarding(row.id, { reason: value || '' })
  ElMessage.success('已标记')
  load()
}

onMounted(load)
</script>
