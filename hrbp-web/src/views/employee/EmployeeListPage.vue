<template>
  <div>
    <PageHead icon="档" title="员工资料" sub="员工主数据唯一真源：身份/组织/职位/职级/在职状态，各业务单据只存快照":steps="[{ label: '员工档案', active: true },{ label: '成长时间线', path: '/hr/growth/list' },{ label: '人才信息', path: '/hr/talent/list' }]" steps-note="只读档案，数据由业务流程自动写入" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)" />

    <ProTable title="员工列表" :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">

      <el-table :data="list" border v-loading="loading" @row-click="openDetail" style="cursor:pointer">
        <el-table-column prop="empNo" label="工号" width="90" />
        <el-table-column prop="empName" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="60" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="positionName" label="职位" min-width="170" />
        <el-table-column prop="jobLevel" label="职级" width="70" />
        <el-table-column prop="workLocation" label="工作地点" width="90" />
        <el-table-column prop="hireDate" label="入职日期" width="110" />
        <el-table-column prop="regularDate" label="转正日期" width="110">
          <template #default="{ row }">{{ row.regularDate || '—' }}</template>
        </el-table-column>
        <el-table-column prop="empStatus" label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.empStatus === '在职' ? 'success' : 'info'">{{ row.empStatus }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </ProTable>

    <el-drawer v-model="drawer" :title="detail?.info ? `${detail.info.empName}（${detail.info.empNo}）` : ''" size="640px">
      <template v-if="detail">
        <el-tabs>
          <el-tab-pane label="基本信息">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="工号">{{ detail.info.empNo }}</el-descriptions-item>
              <el-descriptions-item label="姓名">{{ detail.info.empName }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ detail.info.gender }}</el-descriptions-item>
              <el-descriptions-item label="出生日期">{{ detail.info.birthDate || '—' }}</el-descriptions-item>
              <el-descriptions-item label="手机号">{{ detail.info.phone || '—' }}</el-descriptions-item>
              <el-descriptions-item label="邮箱">{{ detail.info.email || '—' }}</el-descriptions-item>
              <el-descriptions-item label="身份证号">{{ detail.info.idCard || '—' }}</el-descriptions-item>
              <el-descriptions-item label="工作地点">{{ detail.info.workLocation || '—' }}</el-descriptions-item>
              <el-descriptions-item label="入职日期">{{ detail.info.hireDate }}</el-descriptions-item>
              <el-descriptions-item label="转正日期">{{ detail.info.regularDate || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>
          <el-tab-pane :label="`任职记录（${detail.jobRecords.length}）`">
            <el-table :data="detail.jobRecords" border size="small">
              <el-table-column prop="deptName" label="部门" width="120" />
              <el-table-column prop="positionName" label="职位" width="160" />
              <el-table-column prop="recordType" label="类型" width="80" />
              <el-table-column prop="startDate" label="生效日期" width="100" />
              <el-table-column label="结束日期" width="100">
                <template #default="{ row }">{{ row.isCurrent ? '至今' : (row.endDate || '—') }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`绩效（${detail.perfRecords.length}）`">
            <el-table :data="detail.perfRecords" border size="small">
              <el-table-column prop="periodName" label="考核周期" width="130" />
              <el-table-column prop="grade" label="等级" width="70" />
              <el-table-column prop="score" label="得分" width="80" />
              <el-table-column prop="evaluator" label="评定人" width="100" />
              <el-table-column prop="evalDate" label="评定日期" />
            </el-table>
            <el-empty v-if="!detail.perfRecords.length" description="暂无绩效记录" :image-size="60" />
          </el-tab-pane>
          <el-tab-pane :label="`合同信息（${detail.contracts.length}）`">
            <el-table :data="detail.contracts" border size="small">
              <el-table-column prop="contractNo" label="合同编号" width="160" />
              <el-table-column prop="contractType" label="类型" width="110" />
              <el-table-column prop="startDate" label="生效日期" width="100" />
              <el-table-column label="到期日期" width="100">
                <template #default="{ row }">{{ row.endDate || '无固定' }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="90" />
            </el-table>
            <el-empty v-if="!detail.contracts.length" description="暂无合同记录" :image-size="60" />
          </el-tab-pane>
          <el-tab-pane :label="`附件资料（${detail.attachments.length}）`">
            <el-table :data="detail.attachments" border size="small">
              <el-table-column prop="fileName" label="附件名称" />
              <el-table-column prop="fileType" label="类型" width="80" />
              <el-table-column prop="uploader" label="上传人" width="90" />
              <el-table-column prop="uploadDate" label="上传日期" width="100" />
            </el-table>
            <el-empty v-if="!detail.attachments.length" description="暂无附件" :image-size="60" />
          </el-tab-pane>
        </el-tabs>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import ProTable from '../../components/ProTable.vue'
import { getEmployeePage, getEmployeeDetail } from '../../api/employee'
import { getDeptTree } from '../../api/org'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const deptTree = ref([])
const query = ref({ keyword: undefined, deptPath: null, empStatus: undefined, hireRange: null, pageNum: 1, pageSize: 10 })
const fields = ref([
  { key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 工号 / 手机号' },
  { key: 'deptPath', label: '所属部门', type: 'cascader', options: [], props: { label: 'deptName', value: 'id', checkStrictly: true } },
  { key: 'empStatus', label: '在职状态', type: 'select', options: ['在职', '离职'], width: '120px' },
  { key: 'hireRange', label: '入职日期', type: 'daterange' }
])
const drawer = ref(false)
const detail = ref(null)

async function load(reset) {
  if (reset) query.value.pageNum = 1
  loading.value = true
  try {
    const params = {
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize,
      deptId: query.value.deptPath ? Number(query.value.deptPath[query.value.deptPath.length - 1]) : undefined,
      empStatus: query.value.empStatus || undefined,
      keyword: query.value.keyword || undefined,
      hireDateStart: query.value.hireRange?.[0],
      hireDateEnd: query.value.hireRange?.[1]
    }
    const data = await getEmployeePage(params)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detail.value = await getEmployeeDetail(row.id)
  drawer.value = true
}

onMounted(async () => {
  load()
  deptTree.value = await getDeptTree()
  fields.value[1].options = deptTree.value
})</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; flex-wrap: wrap; }
</style>
