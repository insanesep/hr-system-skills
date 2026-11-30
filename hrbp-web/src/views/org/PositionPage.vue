<template>
  <div>
    <PageHead icon="岗" title="岗位管理" sub="职级矩阵（M/P/S/O × 五职级类别）与标准职位，编制/招聘/绩效/盘点统一引用" />
    
    <el-card shadow="never">
      <el-tabs v-model="tab">
        <!-- 职级体系 -->
        <el-tab-pane label="职级体系" name="level">
          <el-table :data="matrixRows" border>
            <el-table-column prop="category" label="职级类别" width="140" />
            <el-table-column v-for="seq in ['M', 'P', 'S', 'O']" :key="seq" :label="seqName(seq)">
              <template #default="{ row }">
                <el-tag v-for="lv in row[seq]" :key="lv.id" size="small" style="margin:2px"
                        :type="lv.isManagement ? 'warning' : 'primary'" effect="plain">
                  {{ lv.levelCode }}
                </el-tag>
                <span v-if="!row[seq]?.length" style="color:#ccc">—</span>
              </template>
            </el-table-column>
          </el-table>

          <el-divider content-position="left">岗位序列</el-divider>
          <div style="margin-bottom:12px">
            <el-button type="primary" size="small" @click="openFamilyDialog()">新增序列</el-button>
          </div>
          <el-table :data="families" border>
            <el-table-column prop="familyCode" label="序列编码" width="120" />
            <el-table-column prop="familyName" label="序列名称" width="160" />
            <el-table-column prop="levelRange" label="适用职级段" width="140" />
            <el-table-column prop="buildStatus" label="建设状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="{ 已启用: 'success', 建设中: 'warning', 未建设: 'info', 停用: 'danger' }[row.buildStatus]">
                  {{ row.buildStatus }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button link type="primary" @click="openFamilyDialog(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 岗位映射 -->
        <el-tab-pane label="岗位映射" name="mapping">
          <div class="p-stats" style="grid-template-columns:repeat(auto-fit,minmax(120px,1fr))">
            <div class="p-stat" v-for="c in mappingCards" :key="c.label">
              <div class="num" :style="{ color: c.color }">{{ c.value }}</div>
              <div class="label">{{ c.label }}</div>
            </div>
          </div>
          <QueryForm v-model="mappingQuery" :fields="mappingFields" @search="loadMapping(1)" @reset="loadMapping(1)">
            <template #actions>
              <el-button type="primary" @click="onRefresh">刷新映射</el-button>
            </template>
          </QueryForm>
          <ProTable title="岗位映射台账" :total="mappingTotal" v-model:page-num="mappingQuery.pageNum" :page-size="10" :loading="mappingLoading" @refresh="loadMapping()" @page-change="loadMapping()" @size-change="loadMapping(1)">
            <el-table :data="mappingList" border>
              <el-table-column prop="empNo" label="工号" width="90" />
              <el-table-column prop="empName" label="姓名" width="90" />
              <el-table-column prop="currentPosition" label="当前职位" min-width="160" />
              <el-table-column prop="jobLevel" label="职级" width="70" />
              <el-table-column prop="stdPositionName" label="标准职位" min-width="160">
                <template #default="{ row }">{{ row.stdPositionName || '—' }}</template>
              </el-table-column>
              <el-table-column prop="matchResult" label="匹配结果" width="110">
                <template #default="{ row }">
                  <el-tag size="small" :type="matchType(row.matchResult)">{{ row.matchResult }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="switchStatus" label="切换状态" width="100">
                <template #default="{ row }">
                  <el-tag size="small" :type="{ 待处理: 'warning', 待切换: 'warning', 已切换: 'success', 无需切换: 'info', 已忽略: 'info' }[row.switchStatus]">{{ row.switchStatus }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="140" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="['待处理','待切换'].includes(row.switchStatus) && row.stdPositionId" link type="success" @click="onSwitch(row)">切换</el-button>
                  <el-button v-if="['待处理','待切换'].includes(row.switchStatus)" link type="info" @click="onIgnore(row)">忽略</el-button>
                </template>
              </el-table-column>
            </el-table>
          </ProTable>
        </el-tab-pane>

        <!-- 标准职位 -->
        <el-tab-pane label="标准职位" name="position">
          <div class="toolbar">
            <el-input v-model="query.keyword" placeholder="职位名称 / 编码" clearable style="width:200px" @change="loadPositions" />
            <el-select v-model="query.familyId" placeholder="岗位序列" clearable style="width:160px" @change="loadPositions">
              <el-option v-for="f in families" :key="f.id" :label="f.familyName" :value="Number(f.id)" />
            </el-select>
            <el-select v-model="query.status" placeholder="状态" clearable style="width:120px" @change="loadPositions">
              <el-option label="待启用" value="待启用" /><el-option label="已启用" value="已启用" /><el-option label="已停用" value="已停用" />
            </el-select>
            <el-button type="primary" @click="openPosDialog()">新建职位</el-button>
          </div>
          <el-table :data="positions" border>
            <el-table-column prop="positionCode" label="职位编码" width="110" />
            <el-table-column prop="positionName" label="职位名称" min-width="180" />
            <el-table-column prop="positionType" label="类型" width="80" />
            <el-table-column label="适用职级" width="120">
              <template #default="{ row }">{{ row.levelMin }} ~ {{ row.levelMax }}</template>
            </el-table-column>
            <el-table-column prop="defaultLevel" label="默认职级" width="90" />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="{ 已启用: 'success', 待启用: 'info', 已停用: 'danger' }[row.status]">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="version" label="版本" width="70" />
            <el-table-column label="操作" width="170">
              <template #default="{ row }">
                <el-button link type="primary" @click="openPosDialog(row)">编辑</el-button>
                <el-button v-if="row.status !== '已启用'" link type="success" @click="onStatus(row, '已启用')">启用</el-button>
                <el-button v-if="row.status === '已启用'" link type="danger" @click="onStatus(row, '已停用')">停用</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <FormDrawer v-model="familyDialog" :title="familyForm.id ? '编辑序列' : '新增序列'" :width="480" submit-text="保存" @submit="onSaveFamily">
      <el-form :model="familyForm" label-width="90px">
        <el-form-item label="序列编码"><el-input v-model="familyForm.familyCode" /></el-form-item>
        <el-form-item label="序列名称"><el-input v-model="familyForm.familyName" /></el-form-item>
        <el-form-item label="职级段"><el-input v-model="familyForm.levelRange" placeholder="如 P3-P8" /></el-form-item>
        <el-form-item label="建设状态">
          <el-select v-model="familyForm.buildStatus">
            <el-option v-for="s in ['未建设','建设中','已启用','停用']" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="familyForm.remark" /></el-form-item>
      </el-form>
    </FormDrawer>

    <FormDrawer v-model="posDialog" :title="posForm.id ? '编辑职位' : '新建职位'" :width="560" submit-text="保存" @submit="onSavePosition">
      <el-form :model="posForm" label-width="100px">
        <el-form-item label="职位编码"><el-input v-model="posForm.positionCode" placeholder="序列编码-四位序号，如 BE-0003" :disabled="!!posForm.id" /></el-form-item>
        <el-form-item label="职位名称"><el-input v-model="posForm.positionName" /></el-form-item>
        <el-form-item label="岗位序列">
          <el-select v-model="posForm.familyId">
            <el-option v-for="f in families" :key="f.id" :label="f.familyName" :value="Number(f.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="职位类型">
          <el-radio-group v-model="posForm.positionType">
            <el-radio value="专业">专业</el-radio><el-radio value="管理">管理</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="适用职级">
          <el-select v-model="posForm.levelMin" placeholder="下限" style="width:110px">
            <el-option v-for="c in levelCodes" :key="c" :label="c" :value="c" />
          </el-select>
          <span style="margin:0 8px">~</span>
          <el-select v-model="posForm.levelMax" placeholder="上限" style="width:110px">
            <el-option v-for="c in levelCodes" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="默认职级">
          <el-select v-model="posForm.defaultLevel" style="width:110px">
            <el-option v-for="c in levelCodes" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
      </el-form>
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import PageHead from '../../components/PageHead.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import { ElMessage } from 'element-plus'
import { getLevelMatrix, getFamilies, saveFamily, getPositions, createPosition, updatePosition, changePositionStatus } from '../../api/org'

const tab = ref('level')
const mappingQuery = ref({ matchResult: undefined, switchStatus: undefined, keyword: undefined, pageNum: 1 })
const mappingFields = [
  { key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 职位', width: '150px' },
  { key: 'matchResult', label: '匹配结果', type: 'select', options: ['一致', '命名不一致', '职级错配', '层级未建设', '序列未建设', '无法匹配'], width: '150px' },
  { key: 'switchStatus', label: '切换状态', type: 'select', options: ['待处理', '待切换', '已切换', '无需切换', '已忽略'], width: '130px' }
]
const mappingList = ref([])
const mappingTotal = ref(0)
const mappingLoading = ref(false)
const mappingStats = ref({})
const mappingCards = computed(() => [
  { label: '一致', value: mappingStats.value['一致'] ?? '—', color: '#15803d' },
  { label: '命名不一致', value: mappingStats.value['命名不一致'] ?? '—', color: '#b45309' },
  { label: '职级错配', value: mappingStats.value['职级错配'] ?? '—', color: '#b91c1c' },
  { label: '无法匹配', value: mappingStats.value['无法匹配'] ?? '—', color: '#6b7280' },
  { label: '待切换', value: mappingStats.value['待切换'] ?? '—', color: '#2563eb' },
  { label: '已切换', value: mappingStats.value['已切换'] ?? '—', color: '#15803d' }
])

function matchType(r) {
  return { 一致: 'success', 命名不一致: 'warning', 职级错配: 'danger', 层级未建设: 'info', 序列未建设: 'info', 无法匹配: 'info' }[r] || 'info'
}

async function loadMapping(reset) {
  if (reset) mappingQuery.value.pageNum = 1
  mappingLoading.value = true
  try {
    const d = await getMappingPage({ matchResult: mappingQuery.value.matchResult || undefined, switchStatus: mappingQuery.value.switchStatus || undefined, keyword: mappingQuery.value.keyword || undefined, pageNum: mappingQuery.value.pageNum, pageSize: 10 })
    mappingList.value = d.list; mappingTotal.value = d.total
    mappingStats.value = await getMappingStats()
  } finally { mappingLoading.value = false }
}

async function onRefresh() {
  const r = await refreshMapping()
  ElMessage.success('映射已刷新：新建 ' + r.created + '，更新 ' + r.updated)
  loadMapping(1)
}

async function onSwitch(row) {
  await ElMessageBox.confirm('将员工职位切换为标准职位「' + row.stdPositionName + '」？仅更正职位名称，不改变组织/职级/编制', '切换确认', { type: 'warning' })
  await switchMapping(row.id)
  ElMessage.success('已切换并写入成长记录')
  loadMapping()
}

async function onIgnore(row) {
  await ignoreMapping(row.id)
  ElMessage.success('已忽略')
  loadMapping()
}
const matrix = ref({})
const families = ref([])
const positions = ref([])
const query = ref({ keyword: '', familyId: null, status: '' })
const familyDialog = ref(false)
const posDialog = ref(false)
const familyForm = ref({})
const posForm = ref({})

const CATEGORIES = ['战略决策层', '总监级', '经理级', '主管级', '员工级']
const matrixRows = computed(() => CATEGORIES.map(cat => {
  const row = { category: cat }
  for (const seq of ['M', 'P', 'S', 'O']) {
    row[seq] = (matrix.value[seq] || []).filter(l => l.levelCategory === cat)
  }
  return row
}))

const levelCodes = computed(() => Object.values(matrix.value).flat().map(l => l.levelCode))

function seqName(s) {
  return { M: 'M 管理序列', P: 'P 专业序列', S: 'S 销售序列', O: 'O 运营序列' }[s]
}

async function loadAll() {
  matrix.value = await getLevelMatrix()
  families.value = await getFamilies()
  await loadPositions()
}

async function loadPositions() {
  positions.value = await getPositions({ ...query.value, familyId: query.value.familyId || undefined, status: query.value.status || undefined })
}

function openFamilyDialog(row) {
  familyForm.value = row ? { ...row, id: Number(row.id) } : { familyCode: '', familyName: '', levelRange: '', buildStatus: '未建设', remark: '' }
  familyDialog.value = true
}

async function onSaveFamily() {
  await saveFamily(familyForm.value)
  ElMessage.success('保存成功')
  familyDialog.value = false
  families.value = await getFamilies()
}

function openPosDialog(row) {
  posForm.value = row ? { ...row, id: Number(row.id), familyId: Number(row.familyId) } : { positionCode: '', positionName: '', familyId: null, positionType: '专业', levelMin: null, levelMax: null, defaultLevel: null }
  posDialog.value = true
}

async function onSavePosition() {
  if (posForm.value.id) await updatePosition(posForm.value)
  else await createPosition(posForm.value)
  ElMessage.success('保存成功')
  posDialog.value = false
  await loadPositions()
}

async function onStatus(row, status) {
  await changePositionStatus(row.id, status)
  ElMessage.success('已' + status.replace('已', ''))
  await loadPositions()
}

onMounted(() => { loadAll(); loadMapping() })
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; }
</style>
