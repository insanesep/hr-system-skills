<template>
  <div>
    <PageHead icon="聘" title="招聘过程管理" sub="职位 → 应聘者 → 投递 → 面试 → Offer 的过程闭环，接受 Offer 自动生成入职单":steps="[{ label: '需求', path: '/hr/recruit/demand/list' },{ label: '职位/面试/Offer', active: true },{ label: '入职', path: '/hr/onboarding/list' }]" steps-note="Offer 年包 = (月固定+月绩效)×12 + 月固定×奖金月数 + 签字费" />
    
    <!-- 工作台统计 -->
    <div class="p-stats">
      <div class="p-stat" v-for="c in statCards" :key="c.label">
        <div class="num" :style="{ color: c.color }">{{ c.value }}</div>
        <div class="label">{{ c.label }}</div>
      </div>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="tab">
        <!-- ========== 职位 ========== -->
        <el-tab-pane label="职位" name="job">
          <QueryForm v-model="jobQuery" :fields="jobFields" @search="loadJobs" @reset="loadJobs">
            <template #actions>
              <el-button type="primary" @click="openJobCreate">发布职位</el-button>
            </template>
          </QueryForm>
          <el-table :data="jobs" border>
            <el-table-column prop="jobNo" label="职位编号" width="100" />
            <el-table-column prop="positionName" label="职位名称" min-width="160" />
            <el-table-column prop="jobLevel" label="职级" width="70" />
            <el-table-column prop="headcount" label="在招" width="70" align="right" />
            <el-table-column prop="hired" label="已入职" width="80" align="right" />
            <el-table-column prop="jobStatus" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="{ 在招: 'success', 暂停: 'warning', 已关闭: 'info' }[row.jobStatus]">{{ row.jobStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button v-if="row.jobStatus === '在招'" link type="warning" @click="onJobStatus(row, '暂停')">暂停</el-button>
                <el-button v-if="row.jobStatus === '暂停'" link type="success" @click="onJobStatus(row, '在招')">恢复</el-button>
                <el-button v-if="row.jobStatus !== '已关闭'" link type="danger" @click="onJobStatus(row, '已关闭')">关闭</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ========== 应聘者 ========== -->
        <el-tab-pane label="应聘者" name="candidate">
          <QueryForm v-model="candQuery" :fields="candFields" @search="loadCandidates(1)" @reset="loadCandidates(1)">
            <template #actions>
              <el-button type="primary" @click="openCandCreate">新增应聘者</el-button>
            </template>
          </QueryForm>
          <ProTable title="应聘者" :total="candTotal" v-model:page-num="candPage" v-model:page-size="pageSize10" @refresh="loadCandidates()" @page-change="loadCandidates()" @size-change="loadCandidates(1)">
          <el-table :data="candidates" border>
            <el-table-column prop="name" label="姓名" width="90" />
            <el-table-column prop="gender" label="性别" width="60" />
            <el-table-column prop="phone" label="手机号" width="125" />
            <el-table-column prop="currentCompany" label="当前公司" min-width="130" />
            <el-table-column prop="currentPosition" label="当前职位" width="120" />
            <el-table-column prop="yearsExp" label="年限" width="60" align="right" />
            <el-table-column prop="education" label="学历" width="70" />
            <el-table-column prop="sourceChannel" label="渠道" width="100" />
            <el-table-column label="锁定" width="130">
              <template #default="{ row }">
                <el-tag v-if="row.lockBy" size="small" type="warning">{{ row.lockBy }}</el-tag>
                <span v-else style="color:#bbb">—</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button v-if="!row.lockBy" link type="primary" @click="onLock(row, true)">锁定</el-button>
                <el-button v-else link type="danger" @click="onLock(row, false)">释放</el-button>
                <el-button link type="primary" @click="openCandDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
          </ProTable>
        </el-tab-pane>

        <!-- ========== 台账（投递） ========== -->
        <el-tab-pane label="投递台账" name="application">
          <QueryForm v-model="appQuery" :fields="appFields" @search="loadApplications(1)" @reset="loadApplications(1)">
            <template #actions>
              <el-button type="primary" @click="openApplyCreate">新建投递</el-button>
            </template>
          </QueryForm>
          <ProTable title="投递台账" :total="appTotal" v-model:page-num="appQuery.pageNum" v-model:page-size="pageSize10" @refresh="loadApplications()" @page-change="loadApplications()" @size-change="loadApplications(1)">
          <el-table :data="applications" border>
            <el-table-column prop="candidateName" label="候选人" width="90" />
            <el-table-column prop="positionName" label="职位" min-width="140" />
            <el-table-column prop="applyStatus" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="applyType(row.applyStatus)">{{ row.applyStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="firstResult" label="一面" width="70" />
            <el-table-column prop="secondResult" label="二面" width="70" />
            <el-table-column prop="finalResult" label="终面" width="70" />
            <el-table-column prop="entrySource" label="来源" width="100" />
            <el-table-column label="操作" width="240">
              <template #default="{ row }">
                <el-button v-if="row.applyStatus === '待筛选'" link type="primary" @click="onApplyStatus(row, '已筛选')">筛选通过</el-button>
                <el-button v-if="['已筛选','初试','复试','终试'].includes(row.applyStatus)" link type="primary" @click="openInterview(row)">安排面试</el-button>
                <el-button v-if="row.applyStatus === '终试' && row.finalResult === '通过'" link type="success" @click="openOffer(row)">发起Offer</el-button>
                <el-button v-if="!['已淘汰','已放弃','已入职'].includes(row.applyStatus)" link type="danger" @click="onQuit(row)">放弃</el-button>
                <el-button link type="primary" @click="openAppDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>          </ProTable>
        </el-tab-pane>

        <!-- ========== 面试 ========== -->
        <el-tab-pane label="面试" name="interview">
          <el-table :data="interviews" border>
            <el-table-column label="候选人" width="90">
              <template #default="{ row }">{{ appName(row.applicationId) }}</template>
            </el-table-column>
            <el-table-column prop="round" label="轮次" width="70" />
            <el-table-column prop="interviewTime" label="面试时间" width="160" />
            <el-table-column prop="location" label="地点" width="120" />
            <el-table-column prop="interviewer" label="面试官" width="90" />
            <el-table-column prop="inviteStatus" label="邀约" width="80" />
            <el-table-column prop="interviewStatus" label="状态" width="85">
              <template #default="{ row }">
                <el-tag size="small" :type="row.interviewStatus === '已完成' ? 'success' : 'primary'">{{ row.interviewStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="conclusion" label="结论" width="70">
              <template #default="{ row }">
                <el-tag v-if="row.conclusion" size="small" :type="{ 通过: 'success', 淘汰: 'danger', 待定: 'warning' }[row.conclusion]">{{ row.conclusion }}</el-tag>
                <span v-else>—</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button v-if="row.interviewStatus === '待面试'" link type="primary" @click="openConclusion(row)">评价</el-button>
                <el-button link type="primary" @click="openIvDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ========== Offer ========== -->
        <el-tab-pane label="Offer" name="offer">
          <ProTable title="Offer" :total="offerTotal" v-model:page-num="offerPage" v-model:page-size="pageSize10" @refresh="loadOffers()" @page-change="loadOffers()" @size-change="loadOffers()">
          <el-table :data="offers" border>
            <el-table-column prop="offerNo" label="Offer编号" width="130" />
            <el-table-column prop="candidateName" label="候选人" width="90" />
            <el-table-column prop="positionName" label="职位" min-width="140" />
            <el-table-column prop="jobLevel" label="职级" width="70" />
            <el-table-column label="年度总包" width="110" align="right">
              <template #default="{ row }">{{ (row.annualPackage / 10000).toFixed(1) }} 万</template>
            </el-table-column>
            <el-table-column prop="validUntil" label="有效期至" width="105" />
            <el-table-column prop="offerStatus" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="offerType(row.offerStatus)">{{ row.offerStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200">
              <template #default="{ row }">
                <el-button v-if="row.offerStatus === '待审批'" link type="success" @click="onOffer(row, 'approve')">审批通过</el-button>
                <el-button v-if="row.offerStatus === '待发送'" link type="primary" @click="onOffer(row, 'send')">发送</el-button>
                <el-button v-if="row.offerStatus === '已发送'" link type="success" @click="onOffer(row, 'accept')">接受</el-button>
                <el-button v-if="row.offerStatus === '已发送'" link type="danger" @click="onOffer(row, 'reject')">拒绝</el-button>
                <el-button v-if="['待审批','待发送'].includes(row.offerStatus)" link type="info" @click="onOffer(row, 'close')">关闭</el-button>
                <el-button link type="primary" @click="openOfferDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>          </ProTable>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <DetailDrawer v-model="candDrawer" title="应聘者详情" :groups="candGroups" />
    <DetailDrawer v-model="appDrawer" title="投递详情" :groups="appGroups" />
    <DetailDrawer v-model="ivDrawer" title="面试详情" :groups="ivGroups" />
    <DetailDrawer v-model="offerDrawer" title="Offer 详情" :groups="offerGroups" />

    <!-- 发布职位 -->
    <FormDrawer v-model="jobDialog" title="发布职位" :width="520" submit-text="发布" @submit="onCreateJob">
      <el-form :model="jobForm" label-width="90px">
        <el-form-item label="所属需求" required>
          <el-select v-model="jobForm.demandId" style="width:100%" @change="onDemandPick">
            <el-option v-for="d in recruitingDemands" :key="d.id" :label="`${d.demandNo} ${d.positionName}`" :value="Number(d.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="职位名称" required><el-input v-model="jobForm.positionName" /></el-form-item>
        <el-form-item label="职级"><el-input v-model="jobForm.jobLevel" /></el-form-item>
        <el-form-item label="在招人数" required><el-input-number v-model="jobForm.headcount" :min="1" /></el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 新增应聘者 -->
    <FormDrawer v-model="candDialog" title="新增应聘者" :width="560" submit-text="保存" @submit="onSaveCandidate">
      <el-form :model="candForm" label-width="90px">
        <el-form-item label="姓名" required><el-input v-model="candForm.name" /></el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="candForm.gender"><el-radio value="男">男</el-radio><el-radio value="女">女</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="手机号" required><el-input v-model="candForm.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="candForm.email" /></el-form-item>
        <el-form-item label="当前公司"><el-input v-model="candForm.currentCompany" /></el-form-item>
        <el-form-item label="当前职位"><el-input v-model="candForm.currentPosition" /></el-form-item>
        <el-form-item label="工作年限"><el-input-number v-model="candForm.yearsExp" :min="0" :max="40" /></el-form-item>
        <el-form-item label="学历">
          <el-select v-model="candForm.education">
            <el-option v-for="e in ['大专','本科','硕士','博士']" :key="e" :label="e" :value="e" />
          </el-select>
        </el-form-item>
        <el-form-item label="当前年包">
          <el-input-number v-model="candForm.currentPackage" :min="0" :step="10000" style="width:100%" />
        </el-form-item>
        <el-form-item label="期望年包">
          <el-input-number v-model="candForm.expectPackage" :min="0" :step="10000" style="width:100%" />
        </el-form-item>
        <el-form-item label="来源渠道">
          <el-select v-model="candForm.sourceChannel">
            <el-option v-for="ch in ['BOSS直聘','猎聘','内推','官网','猎头']" :key="ch" :label="ch" :value="ch" />
          </el-select>
        </el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 新建投递 -->
    <FormDrawer v-model="applyDialog" title="新建投递" :width="480" submit-text="投递" @submit="onCreateApply">
      <el-form label-width="90px">
        <el-form-item label="职位" required>
          <el-select v-model="applyForm.jobId" style="width:100%">
            <el-option v-for="j in jobs.filter(x => x.jobStatus === '在招')" :key="j.id" :label="`${j.jobNo} ${j.positionName}`" :value="Number(j.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="应聘者" required>
          <el-select v-model="applyForm.candidateId" style="width:100%" filterable>
            <el-option v-for="c in candidates" :key="c.id" :label="`${c.name}（${c.phone}）`" :value="Number(c.id)" />
          </el-select>
        </el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 安排面试 -->
    <FormDrawer v-model="interviewDialog" title="安排面试" :width="480" submit-text="安排" @submit="onCreateInterview">
      <el-form :model="interviewForm" label-width="90px">
        <el-form-item label="轮次" required>
          <el-select v-model="interviewForm.round">
            <el-option v-for="r in ['初试','复试','终试']" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间" required>
          <el-date-picker v-model="interviewForm.interviewTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="地点"><el-input v-model="interviewForm.location" /></el-form-item>
        <el-form-item label="面试官" required><el-input v-model="interviewForm.interviewer" /></el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 面试评价 -->
    <FormDrawer v-model="conclusionDialog" title="面试评价" :width="480" submit-text="提交" @submit="onConclusion">
      <el-form label-width="90px">
        <el-form-item label="结论" required>
          <el-radio-group v-model="conclusionForm.conclusion">
            <el-radio value="通过">通过</el-radio><el-radio value="淘汰">淘汰</el-radio><el-radio value="待定">待定</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="conclusionForm.comment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
    </FormDrawer>

    <!-- 发起 Offer -->
    <FormDrawer v-model="offerDialog" title="发起 Offer" :width="560" submit-text="发起" @submit="onCreateOffer">
      <el-form :model="offerForm" label-width="110px">
        <el-form-item label="月度固定"><el-input-number v-model="offerForm.monthlyBase" :min="0" :step="1000" /></el-form-item>
        <el-form-item label="月度绩效基数"><el-input-number v-model="offerForm.monthlyPerf" :min="0" :step="500" /></el-form-item>
        <el-form-item label="奖金月数"><el-input-number v-model="offerForm.annualBonusMonths" :min="0" :max="12" :step="0.5" /></el-form-item>
        <el-form-item label="签字费"><el-input-number v-model="offerForm.signBonus" :min="0" :step="1000" /></el-form-item>
        <el-form-item label="年度总包">
          <b style="color:#f56c6c">{{ computedPackage.toLocaleString() }} 元</b>
        </el-form-item>
        <el-form-item label="拟入职日期">
          <el-date-picker v-model="offerForm.onboardDate" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
      </el-form>
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getProcessStats, getJobs, createJob, changeJobStatus, getCandidates, saveCandidate, lockCandidate,
         getApplications, createApplication, changeApplyStatus, getInterviews, createInterview, submitConclusion,
         getOffers, createOffer, offerAction, getDemandPage } from '../../api/recruit'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import ProTable from '../../components/ProTable.vue'
import DetailDrawer from '../../components/DetailDrawer.vue'

const tab = ref('job')
const candDrawer = ref(false)
const appDrawer = ref(false)
const ivDrawer = ref(false)
const offerDrawer = ref(false)
const detailRow = ref(null)

const candGroups = computed(() => {
  const d = detailRow.value || {}
  return [
    { title: '基本信息', fields: [
      { label: '姓名', value: d.name },
      { label: '性别', value: d.gender },
      { label: '手机号', value: d.phone },
      { label: '邮箱', value: d.email },
      { label: '学历', value: d.education },
      { label: '工作年限', value: d.yearsExp },
      { label: '期望城市', value: d.expectCity },
      { label: '来源渠道', value: d.sourceChannel }
    ] },
    { title: '当前任职', fields: [
      { label: '当前公司', value: d.currentCompany },
      { label: '当前职位', value: d.currentPosition }
    ] },
    { title: '薪资（敏感）', fields: [
      { label: '当前年包', value: d.currentPackage },
      { label: '期望年包', value: d.expectPackage }
    ] },
    { title: '状态', fields: [
      { label: '锁定人', value: d.lockBy },
      { label: '锁定到期', value: d.lockExpire ? String(d.lockExpire).replace('T', ' ') : null },
      { label: '人才库', value: d.talentPool ? '在库' : '不在库' },
      { label: '关注', value: d.focusFlag ? '已关注' : '未关注' }
    ] }
  ]
})
const appGroups = computed(() => {
  const d = detailRow.value || {}
  return [{ title: '投递信息', fields: [
    { label: '候选人', value: d.candidateName },
    { label: '手机号', value: d.phone },
    { label: '职位', value: d.positionName },
    { label: '投递状态', value: d.applyStatus, tag: true, tagType: 'primary' },
    { label: '录入来源', value: d.entrySource },
    { label: '一面结果', value: d.firstResult },
    { label: '二面结果', value: d.secondResult },
    { label: '终面结果', value: d.finalResult },
    { label: '待入职日期', value: d.onboardDate },
    { label: '是否已入职', value: d.isHired ? '是' : '否' },
    { label: '实际入职职级', value: d.actualLevel },
    { label: '放弃原因', value: d.quitReason, full: true }
  ] }]
})
const ivGroups = computed(() => {
  const d = detailRow.value || {}
  return [{ title: '面试场次', fields: [
    { label: '候选人', value: appName(d.applicationId) },
    { label: '轮次', value: d.round, tag: true, tagType: 'primary' },
    { label: '时间', value: d.interviewTime },
    { label: '地点', value: d.location },
    { label: '面试官', value: d.interviewer },
    { label: '邀约状态', value: d.inviteStatus },
    { label: '场次状态', value: d.interviewStatus },
    { label: '结论', value: d.conclusion, tag: true, tagType: 'success' },
    { label: '评价', value: d.comment, full: true }
  ] }]
})
const offerGroups = computed(() => {
  const d = detailRow.value || {}
  return [
    { title: 'Offer 信息', fields: [
      { label: 'Offer编号', value: d.offerNo },
      { label: '候选人', value: d.candidateName },
      { label: '职位', value: d.positionName },
      { label: '职级', value: d.jobLevel },
      { label: '状态', value: d.offerStatus, tag: true, tagType: 'primary' },
      { label: '有效期至', value: d.validUntil },
      { label: '拟入职日期', value: d.onboardDate }
    ] },
    { title: '薪资结构', fields: [
      { label: '月度固定', value: d.monthlyBase },
      { label: '月度绩效基数', value: d.monthlyPerf },
      { label: '奖金月数', value: d.annualBonusMonths },
      { label: '签字费', value: d.signBonus },
      { label: '年度总包', value: d.annualPackage, full: true }
    ] },
    { title: '预警标记', fields: [
      { label: '涨幅', value: d.riseRate },
      { label: '薪标上限', value: d.salaryCap },
      { label: '超薪标', value: d.overCapFlag ? '是（仅提示不阻断）' : '否' },
      { label: '超涨幅', value: d.overRiseFlag ? '是（仅提示不阻断）' : '否' }
    ] }
  ]
})

function openCandDetail(row) { detailRow.value = row; candDrawer.value = true }
function openAppDetail(row) { detailRow.value = row; appDrawer.value = true }
function openIvDetail(row) { detailRow.value = row; ivDrawer.value = true }
function openOfferDetail(row) { detailRow.value = row; offerDrawer.value = true }
const pageSize10 = ref(10)
const stats = ref({})
const statCards = computed(() => [
  { label: '在招职位', value: stats.value.openJobs ?? '—', color: '#409eff' },
  { label: '应聘者', value: stats.value.candidates ?? '—', color: '#1d2540' },
  { label: '待筛选', value: stats.value.pendingScreen ?? '—', color: '#e6a23c' },
  { label: '面试中', value: stats.value.interviewing ?? '—', color: '#409eff' },
  { label: 'Offer中', value: stats.value.offered ?? '—', color: '#e6a23c' },
  { label: '待入职', value: stats.value.pendingOnboard ?? '—', color: '#67c23a' }
])

// 职位
const jobs = ref([])
const jobQuery = ref({ jobStatus: undefined })
const jobFields = ref([{ key: 'jobStatus', label: '状态', type: 'select', options: ['在招','暂停','已关闭'], width: '120px' }])
const jobDialog = ref(false)
const jobForm = ref({})
const recruitingDemands = ref([])

async function loadJobs() {
  jobs.value = await getJobs({ jobStatus: jobQuery.value.jobStatus || undefined })
}
async function openJobCreate() {
  const d = await getDemandPage({ demandStatus: '招聘中', pageSize: 100 })
  recruitingDemands.value = d.list
  jobForm.value = { headcount: 1 }
  jobDialog.value = true
}
function onDemandPick(id) {
  const d = recruitingDemands.value.find(x => Number(x.id) === id)
  if (d) { jobForm.value.positionName = d.positionName; jobForm.value.jobLevel = d.jobLevel }
}
async function onCreateJob() {
  await createJob(jobForm.value)
  ElMessage.success('已发布')
  jobDialog.value = false
  loadJobs(); loadStats()
}
async function onJobStatus(row, status) {
  await changeJobStatus(row.id, status)
  ElMessage.success('已' + status)
  loadJobs(); loadStats()
}

// 应聘者
const candidates = ref([])
const candTotal = ref(0)
const candPage = ref(1)
const candQuery = ref({ keyword: undefined })
const candFields = [{ key: 'keyword', label: '关键字', type: 'input', placeholder: '姓名 / 手机号 / 公司' }]
const candDialog = ref(false)
const candForm = ref({})

async function loadCandidates(reset) {
  if (reset) candPage.value = 1
  const d = await getCandidates({ keyword: candQuery.value.keyword || undefined, pageNum: candPage.value, pageSize: 10 })
  candidates.value = d.list
  candTotal.value = d.total
}
function openCandCreate() {
  candForm.value = { gender: '男', yearsExp: 3, education: '本科', sourceChannel: 'BOSS直聘' }
  candDialog.value = true
}
async function onSaveCandidate() {
  await saveCandidate(candForm.value)
  ElMessage.success('已保存')
  candDialog.value = false
  loadCandidates()
}
async function onLock(row, lock) {
  await lockCandidate(row.id, lock)
  ElMessage.success(lock ? '已锁定 7 天' : '已释放')
  loadCandidates()
}

// 投递
const applications = ref([])
const appTotal = ref(0)
const appQuery = ref({ jobId: undefined, applyStatus: undefined, pageNum: 1 })
const appFields = ref([
  { key: 'jobId', label: '职位', type: 'select', options: [], width: '200px' },
  { key: 'applyStatus', label: '投递状态', type: 'select', options: ['待筛选','已筛选','初试','复试','终试','Offer','待入职','已入职','已淘汰','已放弃'], width: '130px' }
])
const applyDialog = ref(false)
const applyForm = ref({})

async function loadApplications(reset) {
  if (reset) appQuery.value.pageNum = 1
  const d = await getApplications({ jobId: appQuery.value.jobId || undefined, applyStatus: appQuery.value.applyStatus || undefined, pageNum: appQuery.value.pageNum, pageSize: 10 })
  applications.value = d.list
  appTotal.value = d.total
}
function applyType(s) {
  if (s === '已淘汰' || s === '已放弃') return 'danger'
  if (s === '已入职') return 'success'
  if (s === '待入职' || s === 'Offer') return 'warning'
  return 'primary'
}
function openApplyCreate() {
  applyForm.value = {}
  applyDialog.value = true
}
async function onCreateApply() {
  await createApplication(applyForm.value)
  ElMessage.success('已投递')
  applyDialog.value = false
  loadApplications(); loadStats()
}
async function onApplyStatus(row, status) {
  await changeApplyStatus(row.id, { status })
  ElMessage.success('已更新')
  loadApplications(); loadStats()
}
async function onQuit(row) {
  const { value } = await ElMessageBox.prompt('放弃原因', '放弃投递', { confirmButtonText: '确认', cancelButtonText: '取消' })
  await changeApplyStatus(row.id, { status: '已放弃', quitReason: value || '' })
  ElMessage.success('已放弃')
  loadApplications()
}

// 面试
const interviews = ref([])
const interviewDialog = ref(false)
const interviewForm = ref({})
const conclusionDialog = ref(false)
const conclusionForm = ref({})
const currentInterview = ref(null)

async function loadInterviews() {
  interviews.value = await getInterviews()
}
function appName(appId) {
  const a = applications.value.find(x => Number(x.id) === Number(appId))
  return a ? a.candidateName : `#${appId}`
}
function openInterview(row) {
  interviewForm.value = { applicationId: Number(row.id), round: nextRound(row.applyStatus), location: '', interviewer: '' }
  interviewDialog.value = true
}
function nextRound(status) {
  return { 已筛选: '初试', 初试: '复试', 复试: '终试', 终试: '终试' }[status] || '初试'
}
async function onCreateInterview() {
  await createInterview(interviewForm.value)
  ElMessage.success('已安排')
  interviewDialog.value = false
  loadInterviews(); loadApplications()
}
function openConclusion(row) {
  currentInterview.value = row
  conclusionForm.value = { conclusion: '通过', comment: '' }
  conclusionDialog.value = true
}
async function onConclusion() {
  await submitConclusion(currentInterview.value.id, conclusionForm.value)
  ElMessage.success('已提交评价')
  conclusionDialog.value = false
  loadInterviews(); loadApplications(); loadStats()
}

// Offer
const offers = ref([])
const offerTotal = ref(0)
const offerPage = ref(1)
const offerDialog = ref(false)
const offerForm = ref({})
const currentApp = ref(null)

async function loadOffers() {
  const d = await getOffers({ pageNum: offerPage.value, pageSize: 10 })
  offers.value = d.list
  offerTotal.value = d.total
}
function offerType(s) {
  return { 待审批: 'warning', 待发送: 'primary', 已发送: 'primary', 已接受: 'success', 已拒绝: 'danger', 已入职: 'success', 已关闭: 'info', 已失效: 'info' }[s] || 'info'
}
const computedPackage = computed(() => {
  const f = offerForm.value
  return ((f.monthlyBase || 0) + (f.monthlyPerf || 0)) * 12 + (f.monthlyBase || 0) * (f.annualBonusMonths || 0) + (f.signBonus || 0)
})
function openOffer(row) {
  currentApp.value = row
  offerForm.value = { applicationId: Number(row.id), candidateName: row.candidateName, positionName: row.positionName, monthlyBase: 20000, monthlyPerf: 3000, annualBonusMonths: 3, signBonus: 0 }
  offerDialog.value = true
}
async function onCreateOffer() {
  await createOffer(offerForm.value)
  ElMessage.success('Offer 已发起，待审批')
  offerDialog.value = false
  loadOffers(); loadApplications(); loadStats()
}
async function onOffer(row, action) {
  await offerAction(row.id, action)
  ElMessage.success('操作成功')
  loadOffers(); loadApplications(); loadStats()
}

async function loadStats() {
  stats.value = await getProcessStats()
}

onMounted(async () => {
  loadStats(); await loadJobs(); loadCandidates(); loadApplications(); loadInterviews(); loadOffers()
  appFields.value[0].options = jobs.value.map(j => ({ label: `${j.jobNo} ${j.positionName}`, value: Number(j.id) }))
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 12px; flex-wrap: wrap; }
.stat-card .label { font-size: 12px; color: #999; }
.stat-card .value { font-size: 24px; font-weight: 600; margin-top: 6px; }
</style>
