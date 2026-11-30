<template>
  <div>
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)" />

    <el-card shadow="never">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="contractNo" label="合同编号" width="170" />
        <el-table-column prop="empName" label="姓名" width="90" />
        <el-table-column prop="contractType" label="类型" width="110" />
        <el-table-column prop="signDate" label="签订日期" width="100">
          <template #default="{ row }">{{ row.signDate || '—' }}</template>
        </el-table-column>
        <el-table-column prop="startDate" label="生效日期" width="100" />
        <el-table-column label="到期日期" width="140">
          <template #default="{ row }">
            <span v-if="!row.endDate">无固定</span>
            <span v-else :style="{ color: daysLeft(row) <= 30 ? '#f56c6c' : 'inherit' }">
              {{ row.endDate }}<template v-if="daysLeft(row) <= 30 && row.status === '生效中'">（剩 {{ daysLeft(row) }} 天）</template>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="{ 待签订: 'warning', 待生效: 'primary', 生效中: 'success', 已续签: 'primary', 已到期: 'info', 已解除: 'danger' }[row.status]">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === '待签订'" link type="primary" @click="onSign(row)">签订</el-button>
            <el-button v-if="row.status === '生效中'" link type="success" @click="openRenew(row)">续签</el-button>
            <el-button v-if="row.status === '生效中'" link type="danger" @click="onRelease(row)">解除</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无合同数据" /></template>
      </el-table>
      <el-pagination style="margin-top:12px;justify-content:flex-end" layout="total, sizes, prev, pager, next"
                     :total="total" v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :page-sizes="[10, 20, 50]" @current-change="load()" @size-change="load(1)" />
    </el-card>

    <el-dialog v-model="dialog" title="合同续签" width="400px">
      <p style="margin-bottom:12px">{{ current?.contractNo }}</p>
      <el-date-picker v-model="newEndDate" type="date" value-format="YYYY-MM-DD" placeholder="新合同到期日" style="width:100%" />
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="onRenew">续签</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import QueryForm from '../../components/QueryForm.vue'
import { getContractPage, signContract, renewContract, releaseContract } from '../../api/flow'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ status: undefined, keyword: undefined })
const fields = [
  { key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 合同编号' },
  { key: 'status', label: '合同状态', type: 'select', options: ['待签订', '待生效', '生效中', '已续签', '已到期', '已解除'] }
]
const dialog = ref(false)
const current = ref(null)
const newEndDate = ref('')

function daysLeft(row) {
  if (!row.endDate) return 9999
  return Math.ceil((new Date(row.endDate) - Date.now()) / 86400000)
}

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getContractPage({
      status: query.value.status || undefined,
      keyword: query.value.keyword || undefined,
      pageNum: pageNum.value, pageSize: pageSize.value
    })
    list.value = d.list; total.value = d.total
  } finally { loading.value = false }
}

async function onSign(row) {
  await signContract(row.id)
  ElMessage.success('已签订')
  load()
}

function openRenew(row) {
  current.value = row
  newEndDate.value = ''
  dialog.value = true
}

async function onRenew() {
  if (!newEndDate.value) return ElMessage.warning('请选择新到期日')
  await renewContract(current.value.id, newEndDate.value)
  ElMessage.success('已续签')
  dialog.value = false
  load()
}

async function onRelease(row) {
  const { value } = await ElMessageBox.prompt('解除原因', '解除合同', { confirmButtonText: '解除', cancelButtonText: '取消' })
  await releaseContract(row.id, value || '')
  ElMessage.success('已解除')
  load()
}

onMounted(load)
</script>
