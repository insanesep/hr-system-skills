<template>
  <div>
    <PageHead icon="档" title="员工资料" sub="查询员工人事档案，查看明细与附件" />

    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button @click="onExport">导出</el-button>
      </template>
    </QueryForm>

    <ProTable title="员工列表" :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border>
        <el-table-column prop="empNo" label="工号" width="90" />
        <el-table-column label="姓名" min-width="110">
          <template #default="{ row }">
            <div class="name-cell">
              <span class="avatar">{{ row.empName?.slice(0, 1) }}</span>
              <span>{{ row.empName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="gender" label="性别" width="60" />
        <el-table-column prop="deptName" label="所属部门" min-width="130" show-overflow-tooltip />
        <el-table-column prop="positionName" label="岗位" min-width="160" show-overflow-tooltip />
        <el-table-column prop="empStatus" label="在职状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.empStatus === '在职' ? 'success' : 'info'">{{ row.empStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="hireDate" label="入职日期" width="110" />
        <el-table-column prop="phone" label="手机号码" width="130" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">查看明细</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无员工数据" /></template>
      </el-table>
    </ProTable>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import ProTable from '../../components/ProTable.vue'
import { getEmployeePage } from '../../api/employee'
import { getDeptTree } from '../../api/org'

const router = useRouter()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = ref(restoreQuery())
const fields = ref([
  { key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 工号', width: '170px' },
  { key: 'deptPath', label: '所属部门', type: 'cascader', options: [], props: { label: 'deptName', value: 'id', checkStrictly: true } },
  { key: 'empStatus', label: '在职状态', type: 'select', options: ['在职', '离职'], width: '120px' },
  { key: 'hireRange', label: '入职日期', type: 'daterange' }
])

const STORE_KEY = 'employee_list_query'

function restoreQuery() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(STORE_KEY) || 'null')
    if (saved) return { pageNum: 1, pageSize: 10, ...saved }
  } catch { /* ignore */ }
  return { keyword: undefined, deptPath: null, empStatus: undefined, hireRange: null, pageNum: 1, pageSize: 10 }
}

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
    sessionStorage.setItem(STORE_KEY, JSON.stringify(query.value))
  } finally {
    loading.value = false
  }
}

function onExport() {
  window.open('/api/ie/export/employees', '_blank')
}

function goDetail(row) {
  sessionStorage.setItem(STORE_KEY, JSON.stringify(query.value))
  router.push(`/hr/employee/detail/${row.id}`)
}

onMounted(async () => {
  load()
  fields.value[1].options = await getDeptTree()
})
</script>

<style scoped>
.name-cell { display: flex; align-items: center; gap: 8px; font-weight: 500; }
.avatar {
  width: 24px; height: 24px; border-radius: 50%; background: #dbeafe; color: #1e40af;
  display: inline-flex; align-items: center; justify-content: center; font-size: 12px; flex: none;
}
</style>
