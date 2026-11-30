<template>
  <div>
    <PageHead icon="合" title="合同管理" sub="合同状态只向前推进：签订 → 生效 → 续签/到期/解除，同一员工同时至多一份生效中":steps="[{ label: '入职生成待签订', path: '/hr/onboarding/list' },{ label: '签订/续签/解除', active: true }]" steps-note="到期未续签自动转已到期，不自动续签" />
    
    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button @click="onExport">导出</el-button>
      </template>
    </QueryForm>

    <ProTable title="合同台账" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="contractNo" label="合同编号" min-width="170" />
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === '待签订'" link type="primary" @click="onSign(row)">签订</el-button>
            <el-button v-if="row.status === '生效中'" link type="success" @click="openRenew(row)">续签</el-button>
            <el-button v-if="row.status === '生效中'" link type="danger" @click="onRelease(row)">解除</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无合同数据" /></template>
      </el-table>
    </ProTable>

    <DetailDrawer v-model="detailDrawer" :title="detail?.contractNo + ' 合同详情'" :groups="detailGroups" />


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
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import ProTable from '../../components/ProTable.vue'
import DetailDrawer from '../../components/DetailDrawer.vue'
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
const detailDrawer = ref(false)
const detail = ref(null)
const detailGroups = computed(() => {
  const d = detail.value || {}
  return [{
    title: '合同信息',
    fields: [
      { label: '合同编号', value: d.contractNo },
      { label: '姓名', value: d.empName },
      { label: '合同类型', value: d.contractType },
      { label: '状态', value: d.status, tag: true, tagType: 'success' },
      { label: '签订日期', value: d.signDate },
      { label: '生效日期', value: d.startDate },
      { label: '到期日期', value: d.endDate || '无固定' },
      { label: '来源类型', value: d.sourceType },
      { label: '合同负责人', value: d.owner },
      { label: '电子签编号', value: d.esignNo },
      { label: '原合同编号', value: d.originNo },
      { label: '解除日期', value: d.releaseDate },
      { label: '解除原因', value: d.releaseReason, full: true }
    ]
  }]
})

function openDetail(row) {
  detail.value = row
  detailDrawer.value = true
}

function onExport() {
  window.open('/api/ie/export/contracts', '_blank')
}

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
