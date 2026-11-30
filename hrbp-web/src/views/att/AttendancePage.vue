<template>
  <el-card shadow="never">
    <PageHead icon="勤" title="考勤管理" sub="日考勤（打卡判定）→ 假勤审批回写 → 月度汇总确认锁定" :steps="[{ label: '日考勤', active: true },{ label: '假勤审批', active: true },{ label: '月度确认', active: true }]" steps-note="锁定后更正须 HRBP 审批，不参与薪酬核算" />
    <el-tabs v-model="tab">
      <!-- 日考勤 -->
      <el-tab-pane label="日考勤" name="daily">
        <QueryForm v-model="dailyQuery" :fields="dailyFields" @search="loadDaily(1)" @reset="loadDaily(1)">
          <template #actions>
            <el-button type="primary" @click="openPunch">补录打卡</el-button>
            <el-button @click="importDialog = true">导入打卡</el-button>
          </template>
        </QueryForm>
        <ProTable title="日考勤" :total="dailyTotal" v-model:page-num="dailyQuery.pageNum" v-model:page-size="pageSize10" :loading="loading" @refresh="loadDaily()" @page-change="loadDaily()" @size-change="loadDaily(1)">
        <el-table :data="dailyList" border>
          <el-table-column prop="empName" label="姓名" min-width="90" />
          <el-table-column prop="attDate" label="日期" width="110" />
          <el-table-column prop="shiftName" label="班次" width="90" />
          <el-table-column prop="checkIn" label="上班打卡" width="100" />
          <el-table-column prop="checkOut" label="下班打卡" width="100" />
          <el-table-column prop="dayStatus" label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="row.dayStatus === '正常' ? 'success' : (['迟到','早退','缺卡','旷工'].includes(row.dayStatus) ? 'danger' : 'warning')">{{ row.dayStatus }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="dataSource" label="来源" min-width="100" />
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDailyDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        </ProTable>
      </el-tab-pane>

      <!-- 月考勤 -->
      <el-tab-pane label="月考勤" name="monthly">
        <QueryForm v-model="monthQuery" :fields="monthFields" @search="loadMonth(1)" @reset="loadMonth(1)" />
        <ProTable title="月度汇总" :total="monthTotal" v-model:page-num="monthQuery.pageNum" v-model:page-size="pageSize10" :loading="loading" @refresh="loadMonth()" @page-change="loadMonth()" @size-change="loadMonth(1)">
        <el-table :data="monthList" border>
          <el-table-column prop="empName" label="姓名" min-width="90" />
          <el-table-column prop="month" label="月份" width="90" />
          <el-table-column prop="shouldDays" label="应出勤" width="80" align="right" />
          <el-table-column prop="actualDays" label="实际出勤" width="90" align="right" />
          <el-table-column prop="lateCount" label="迟到" width="70" align="right" />
          <el-table-column prop="missCount" label="缺卡" width="70" align="right" />
          <el-table-column prop="leaveHours" label="请假(h)" width="90" align="right" />
          <el-table-column prop="overtimeHours" label="加班(h)" width="90" align="right" />
          <el-table-column prop="status" label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="{ 待确认: 'warning', 已确认: 'primary', 已锁定: 'success' }[row.status]">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <el-button v-if="row.status === '待确认'" link type="primary" @click="onMonth(row, '已确认')">确认</el-button>
              <el-button v-if="row.status === '已确认'" link type="success" @click="onMonth(row, '已锁定')">锁定</el-button>
              <el-button link type="primary" @click="openMonthDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        </ProTable>
      </el-tab-pane>

      <!-- 假勤审批 -->
      <el-tab-pane label="假勤审批" name="leave">
        <QueryForm v-model="leaveQuery" :fields="leaveFields" @search="loadLeave(1)" @reset="loadLeave(1)">
          <template #actions>
            <el-button type="primary" @click="openLeave">新建申请</el-button>
          </template>
        </QueryForm>
        <ProTable title="假勤审批" :total="leaveTotal" v-model:page-num="leaveQuery.pageNum" v-model:page-size="pageSize10" :loading="loading" @refresh="loadLeave()" @page-change="loadLeave()" @size-change="loadLeave(1)">
        <el-table :data="leaveList" border>
          <el-table-column prop="leaveNo" label="单号" width="130" />
          <el-table-column prop="empName" label="姓名" width="80" />
          <el-table-column prop="leaveType" label="类型" width="80" />
          <el-table-column prop="subType" label="子类" width="110" />
          <el-table-column label="时段" min-width="220">
            <template #default="{ row }">{{ fmt(row.startTime) }} ~ {{ fmt(row.endTime) }}</template>
          </el-table-column>
          <el-table-column prop="hours" label="时长(h)" width="80" align="right" />
          <el-table-column prop="approveStatus" label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="{ 待审批: 'warning', 已通过: 'success', 已驳回: 'danger' }[row.approveStatus]">{{ row.approveStatus }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <el-button v-if="row.approveStatus === '待审批'" link type="success" @click="onApproveLeave(row, true)">通过</el-button>
              <el-button v-if="row.approveStatus === '待审批'" link type="danger" @click="onApproveLeave(row, false)">驳回</el-button>
              <el-button link type="primary" @click="openLeaveDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        </ProTable>
      </el-tab-pane>

      <!-- 异常处理 -->
      <el-tab-pane label="异常处理" name="exception">
        <QueryForm v-model="exQuery" :fields="exFields" @search="loadExceptions(1)" @reset="loadExceptions(1)" />
        <ProTable title="考勤异常" :total="exTotal" v-model:page-num="exQuery.pageNum" :page-size="10" :loading="loading" @refresh="loadExceptions()" @page-change="loadExceptions()" @size-change="loadExceptions(1)">
          <el-table :data="exList" border>
            <el-table-column prop="empName" label="姓名" min-width="90" />
            <el-table-column prop="attDate" label="日期" width="110" />
            <el-table-column prop="exceptionType" label="异常类型" width="100">
              <template #default="{ row }"><el-tag size="small" type="danger">{{ row.exceptionType }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="{ 待处理: 'warning', 已处理: 'success', 已忽略: 'info' }[row.status]">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleNote" label="处理备注" min-width="160" />
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === '待处理'" link type="success" @click="onHandle(row, '处理')">处理</el-button>
                <el-button v-if="row.status === '待处理'" link type="info" @click="onHandle(row, '忽略')">忽略</el-button>
              </template>
            </el-table-column>
          </el-table>
        </ProTable>
      </el-tab-pane>

      <!-- 考勤规则 -->
      <el-tab-pane label="考勤规则" name="rules">
        <el-tabs v-model="rulesTab" type="border-card">
          <el-tab-pane label="班次" name="shift">
            <div class="toolbar">
              <el-button type="primary" size="small" @click="openShift()">新增班次</el-button>
            </div>
            <el-table :data="shifts" border>
              <el-table-column prop="shiftName" label="班次名称" min-width="140" />
              <el-table-column prop="workStart" label="上班时间" width="110" />
              <el-table-column prop="workEnd" label="下班时间" width="110" />
              <el-table-column prop="checkTimes" label="打卡次数" width="90" align="right" />
              <el-table-column prop="flexibleMinutes" label="弹性(分钟)" width="100" align="right" />
              <el-table-column label="跨天" width="70">
                <template #default="{ row }">{{ row.crossDay ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openShift(row)">编辑</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane label="考勤组" name="group">
            <div class="toolbar">
              <el-button type="primary" size="small" @click="openGroup()">新增考勤组</el-button>
            </div>
            <el-table :data="groups" border>
              <el-table-column prop="groupName" label="考勤组" min-width="140" />
              <el-table-column prop="orgScope" label="组织范围" min-width="140" />
              <el-table-column label="班次" width="110">
                <template #default="{ row }">{{ shiftName(row.shiftId) }}</template>
              </el-table-column>
              <el-table-column prop="lateTolerance" label="迟到容差(分)" width="110" align="right" />
              <el-table-column prop="confirmDeadline" label="确认截止日" width="110" align="right" />
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openGroup(row)">编辑</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane label="节假日" name="holiday">
            <div class="toolbar">
              <el-button type="primary" size="small" @click="openHoliday()">新增节假日</el-button>
            </div>
            <el-table :data="holidays" border>
              <el-table-column prop="holidayDate" label="日期" width="120" />
              <el-table-column prop="holidayName" label="名称" min-width="140" />
              <el-table-column prop="holidayType" label="类型" width="110">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.holidayType === '节假日' ? 'success' : 'warning'">{{ row.holidayType }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-popconfirm title="确认删除？" @confirm="onDelHoliday(row)">
                    <template #reference><el-button link type="danger">删除</el-button></template>
                  </el-popconfirm>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </el-tab-pane>
    </el-tabs>

    <DetailDrawer v-model="dailyDrawer" title="日考勤详情" :groups="dailyGroups" />

    <ImportDialog v-model="importDialog" title="导入打卡记录" type="punch"
                    columns="工号,姓名,日期,上班打卡,下班打卡"
                    :tpl-headers="['工号','姓名','日期','上班打卡','下班打卡']"
                    @done="loadDaily(1)" />

    <FormDrawer v-model="shiftDialog" :title="shiftForm.id ? '编辑班次' : '新增班次'" :width="440" submit-text="保存" @submit="onSaveShift">
      <el-form :model="shiftForm" label-width="90px">
        <el-form-item label="班次名称" required><el-input v-model="shiftForm.shiftName" /></el-form-item>
        <el-form-item label="上班时间" required><el-time-picker v-model="shiftForm.workStart" value-format="HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="下班时间" required><el-time-picker v-model="shiftForm.workEnd" value-format="HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="打卡次数"><el-input-number v-model="shiftForm.checkTimes" :min="1" :max="4" /></el-form-item>
        <el-form-item label="弹性分钟"><el-input-number v-model="shiftForm.flexibleMinutes" :min="0" :max="120" /></el-form-item>
        <el-form-item label="跨天"><el-switch v-model="shiftForm.crossDay" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
    </FormDrawer>

    <FormDrawer v-model="groupDialog" :title="groupForm.id ? '编辑考勤组' : '新增考勤组'" :width="440" submit-text="保存" @submit="onSaveGroup">
      <el-form :model="groupForm" label-width="100px">
        <el-form-item label="考勤组名称" required><el-input v-model="groupForm.groupName" /></el-form-item>
        <el-form-item label="组织范围"><el-input v-model="groupForm.orgScope" /></el-form-item>
        <el-form-item label="班次" required>
          <el-select v-model="groupForm.shiftId">
            <el-option v-for="s in shifts" :key="s.id" :label="s.shiftName" :value="Number(s.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="迟到容差(分)"><el-input-number v-model="groupForm.lateTolerance" :min="0" :max="60" /></el-form-item>
        <el-form-item label="确认截止日"><el-input-number v-model="groupForm.confirmDeadline" :min="1" :max="28" /></el-form-item>
      </el-form>
    </FormDrawer>

    <FormDrawer v-model="holidayDialog" title="新增节假日" :width="440" submit-text="保存" @submit="onSaveHoliday">
      <el-form :model="holidayForm" label-width="90px">
        <el-form-item label="日期" required><el-date-picker v-model="holidayForm.holidayDate" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="名称" required><el-input v-model="holidayForm.holidayName" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="holidayForm.holidayType">
            <el-radio value="节假日">节假日</el-radio><el-radio value="调休工作日">调休工作日</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </FormDrawer>
    <DetailDrawer v-model="monthDrawer" title="月度汇总详情" :groups="monthGroups" />
    <DetailDrawer v-model="leaveDrawer" title="假勤申请详情" :groups="leaveGroups" />

    <!-- 补录打卡 -->
    <FormDrawer v-model="punchDialog" title="补录打卡" :width="480" submit-text="保存" @submit="onPunch">
      <el-form label-width="90px">
        <el-form-item label="员工" required>
          <el-select v-model="punchForm.empId" filterable style="width:100%" @change="e => punchForm.empName = employees.find(x => Number(x.id) === e)?.empName">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo}）`" :value="Number(e.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" required>
          <el-date-picker v-model="punchForm.attDate" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="上班打卡"><el-time-picker v-model="punchForm.checkIn" value-format="HH:mm" style="width:100%" /></el-form-item>
        <el-form-item label="下班打卡"><el-time-picker v-model="punchForm.checkOut" value-format="HH:mm" style="width:100%" /></el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 新建假勤 -->
    <FormDrawer v-model="leaveDialog" title="新建假勤申请" :width="520" submit-text="提交" @submit="onCreateLeave">
      <el-form :model="leaveForm" label-width="90px">
        <el-form-item label="员工" required>
          <el-select v-model="leaveForm.empId" filterable style="width:100%" @change="e => leaveForm.empName = employees.find(x => Number(x.id) === e)?.empName">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo}）`" :value="Number(e.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="leaveForm.leaveType">
            <el-option v-for="t in ['请假','加班','出差','补卡']" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="子类">
          <el-select v-model="leaveForm.subType">
            <el-option v-for="t in ['事假','病假','年假','调休','工作日加班','周末加班','出差','补卡']" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="时段" required>
          <el-date-picker v-model="leaveRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="时长(h)"><el-input-number v-model="leaveForm.hours" :min="0.5" :max="240" :step="0.5" /></el-form-item>
        <el-form-item label="事由"><el-input v-model="leaveForm.reason" type="textarea" :rows="2" /></el-form-item>
      </el-form>
    </FormDrawer>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAttRecordPage, punch, getLeavePage, createLeave, approveLeave, getMonthPage, changeMonthStatus } from '../../api/att'
import { getShifts, saveShift, getAttGroups, saveAttGroup, getHolidays, saveHoliday, deleteHoliday, getExceptions, handleException } from '../../api/ie'
import { getAllEmployees } from '../../api/employee'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import ProTable from '../../components/ProTable.vue'
import ImportDialog from '../../components/ImportDialog.vue'
import DetailDrawer from '../../components/DetailDrawer.vue'

const tab = ref('daily')
const rulesTab = ref('shift')
const importDialog = ref(false)
const shifts = ref([])
const groups = ref([])
const holidays = ref([])
const exList = ref([])
const exTotal = ref(0)
const exQuery = ref({ status: undefined, keyword: undefined, pageNum: 1 })
const exFields = [
  { key: 'keyword', label: '姓名', type: 'input', width: '130px' },
  { key: 'status', label: '状态', type: 'select', options: ['待处理', '已处理', '已忽略'], width: '120px' }
]
const shiftDialog = ref(false)
const shiftForm = ref({})
const groupDialog = ref(false)
const groupForm = ref({})
const holidayDialog = ref(false)
const holidayForm = ref({})

async function loadExceptions(reset) {
  if (reset) exQuery.value.pageNum = 1
  const d = await getExceptions({ status: exQuery.value.status || undefined, keyword: exQuery.value.keyword || undefined, pageNum: exQuery.value.pageNum, pageSize: 10 })
  exList.value = d.list; exTotal.value = d.total
}
async function onHandle(row, action) {
  const { value } = await ElMessageBox.prompt(action === '处理' ? '处理备注' : '忽略原因', action, { confirmButtonText: '确认', cancelButtonText: '取消' })
  await handleException(row.id, action, value || '')
  ElMessage.success('已' + action)
  loadExceptions()
}
async function loadRules() {
  shifts.value = await getShifts()
  groups.value = await getAttGroups()
  holidays.value = await getHolidays()
}
function shiftName(id) {
  const s = shifts.value.find(x => Number(x.id) === Number(id))
  return s ? s.shiftName : '—'
}
function openShift(row) {
  shiftForm.value = row ? { ...row, id: Number(row.id) } : { checkTimes: 2, flexibleMinutes: 0, crossDay: 0 }
  shiftDialog.value = true
}
async function onSaveShift() {
  await saveShift(shiftForm.value)
  ElMessage.success('已保存')
  shiftDialog.value = false
  loadRules()
}
function openGroup(row) {
  groupForm.value = row ? { ...row, id: Number(row.id) } : { lateTolerance: 10, confirmDeadline: 5, shiftId: shifts.value[0]?.id && Number(shifts.value[0].id) }
  groupDialog.value = true
}
async function onSaveGroup() {
  await saveAttGroup(groupForm.value)
  ElMessage.success('已保存')
  groupDialog.value = false
  loadRules()
}
function openHoliday() {
  holidayForm.value = { holidayType: '节假日' }
  holidayDialog.value = true
}
async function onSaveHoliday() {
  await saveHoliday(holidayForm.value)
  ElMessage.success('已保存')
  holidayDialog.value = false
  loadRules()
}
async function onDelHoliday(row) {
  await deleteHoliday(row.id)
  ElMessage.success('已删除')
  loadRules()
}
const dailyDrawer = ref(false)
const monthDrawer = ref(false)
const leaveDrawer = ref(false)
const detailRow = ref(null)

const dailyGroups = computed(() => {
  const d = detailRow.value || {}
  return [{ title: '日考勤', fields: [
    { label: '姓名', value: d.empName },
    { label: '日期', value: d.attDate },
    { label: '班次', value: d.shiftName },
    { label: '上班打卡', value: d.checkIn },
    { label: '下班打卡', value: d.checkOut },
    { label: '日状态', value: d.dayStatus, tag: true, tagType: 'primary' },
    { label: '异常类型', value: d.exceptionType },
    { label: '数据来源', value: d.dataSource }
  ] }]
})
const monthGroups = computed(() => {
  const d = detailRow.value || {}
  return [{ title: '月度汇总', fields: [
    { label: '姓名', value: d.empName },
    { label: '月份', value: d.month },
    { label: '应出勤', value: d.shouldDays },
    { label: '实际出勤', value: d.actualDays },
    { label: '迟到次数', value: d.lateCount },
    { label: '早退次数', value: d.earlyCount },
    { label: '缺卡次数', value: d.missCount },
    { label: '旷工次数', value: d.absentCount },
    { label: '请假时长(h)', value: d.leaveHours },
    { label: '加班时长(h)', value: d.overtimeHours },
    { label: '出差天数', value: d.travelDays },
    { label: '状态', value: d.status, tag: true, tagType: 'success' }
  ] }]
})
const leaveGroups = computed(() => {
  const d = detailRow.value || {}
  return [{ title: '假勤申请', fields: [
    { label: '单号', value: d.leaveNo },
    { label: '姓名', value: d.empName },
    { label: '类型', value: d.leaveType, tag: true, tagType: 'primary' },
    { label: '子类', value: d.subType },
    { label: '开始时间', value: fmt(d.startTime) },
    { label: '结束时间', value: fmt(d.endTime) },
    { label: '时长(h)', value: d.hours },
    { label: '审批状态', value: d.approveStatus, tag: true, tagType: 'warning' },
    { label: '事由', value: d.reason, full: true }
  ] }]
})

function openDailyDetail(row) { detailRow.value = row; dailyDrawer.value = true }
function openMonthDetail(row) { detailRow.value = row; monthDrawer.value = true }
function openLeaveDetail(row) { detailRow.value = row; leaveDrawer.value = true }
const pageSize10 = ref(10)
const loading = ref(false)
const employees = ref([])

const dailyList = ref([]); const dailyTotal = ref(0)
const dailyQuery = ref({ attDate: undefined, dayStatus: undefined, pageNum: 1 })
const dailyFields = [
  { key: 'attDate', label: '日期', type: 'date' },
  { key: 'dayStatus', label: '状态', type: 'select', options: ['正常','迟到','早退','缺卡','旷工','请假','加班','出差'], width: '120px' }
]
const monthList = ref([]); const monthTotal = ref(0)
const monthQuery = ref({ month: undefined, status: undefined, pageNum: 1 })
const monthFields = [
  { key: 'month', label: '月份', type: 'month' },
  { key: 'status', label: '状态', type: 'select', options: ['待确认','已确认','已锁定'], width: '120px' }
]
const leaveList = ref([]); const leaveTotal = ref(0)
const leaveQuery = ref({ approveStatus: '待审批', pageNum: 1 })
const leaveFields = [
  { key: 'approveStatus', label: '审批状态', type: 'select', options: ['待审批','已通过','已驳回'], width: '130px' }
]

function fmt(t) { return t ? t.replace('T', ' ').slice(0, 16) : '' }

async function loadDaily(reset) {
  if (reset) dailyQuery.value.pageNum = 1
  loading.value = true
  try {
    const d = await getAttRecordPage({ attDate: dailyQuery.value.attDate || undefined, dayStatus: dailyQuery.value.dayStatus || undefined, pageNum: dailyQuery.value.pageNum, pageSize: 10 })
    dailyList.value = d.list; dailyTotal.value = d.total
  } finally { loading.value = false }
}
async function loadMonth(reset) {
  if (reset) monthQuery.value.pageNum = 1
  const d = await getMonthPage({ month: monthQuery.value.month || undefined, status: monthQuery.value.status || undefined, pageNum: monthQuery.value.pageNum, pageSize: 10 })
  monthList.value = d.list; monthTotal.value = d.total
}
async function loadLeave(reset) {
  if (reset) leaveQuery.value.pageNum = 1
  const d = await getLeavePage({ approveStatus: leaveQuery.value.approveStatus || undefined, pageNum: leaveQuery.value.pageNum, pageSize: 10 })
  leaveList.value = d.list; leaveTotal.value = d.total
}

async function onMonth(row, status) {
  await changeMonthStatus(row.id, status)
  ElMessage.success('已' + status)
  loadMonth()
}

// 补录
const punchDialog = ref(false)
const punchForm = ref({})
function openPunch() {
  punchForm.value = { attDate: new Date().toISOString().slice(0, 10) }
  punchDialog.value = true
}
async function onPunch() {
  const r = await punch(punchForm.value)
  ElMessage.success(`已补录，状态判定：${r.dayStatus}`)
  punchDialog.value = false
  loadDaily(1)
}

// 假勤
const leaveDialog = ref(false)
const leaveForm = ref({})
const leaveRange = ref(null)
function openLeave() {
  leaveForm.value = { leaveType: '请假', subType: '事假', hours: 8 }
  leaveRange.value = null
  leaveDialog.value = true
}
async function onCreateLeave() {
  leaveForm.value.startTime = leaveRange.value?.[0]
  leaveForm.value.endTime = leaveRange.value?.[1]
  await createLeave(leaveForm.value)
  ElMessage.success('已提交，待审批')
  leaveDialog.value = false
  loadLeave(1)
}
async function onApproveLeave(row, pass) {
  await approveLeave(row.id, pass)
  ElMessage.success(pass ? '已通过，已回写日考勤与月度汇总' : '已驳回')
  loadLeave(); loadDaily(1); loadMonth()
}

onMounted(async () => {
  loadDaily(); loadMonth(); loadLeave(); loadExceptions(); loadRules()
  employees.value = await getAllEmployees()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; flex-wrap: wrap; }
</style>
