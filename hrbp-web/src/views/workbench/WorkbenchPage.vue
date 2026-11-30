<template>
  <div v-loading="loading" class="workbench">
    <!-- Hero（单行紧凑） -->
    <section class="hero">
      <div class="aurora a1" /><div class="aurora a2" />
      <div class="hero-left">
        <h1>{{ greeting }}，{{ auth.userInfo?.realName || '同事' }}</h1>
        <p>{{ todayText }} · 待办 {{ todoTotal }} · 预警 {{ data.alerts?.length || 0 }} · 7 天日程 {{ data.schedule?.length || 0 }}</p>
      </div>
      <div class="hero-actions">
        <el-select v-model="centerId" placeholder="组织范围（全部）" clearable style="width:160px" @change="load">
          <el-option v-for="c in centers" :key="c.id" :label="c.deptName" :value="Number(c.id)" />
        </el-select>
        <el-button @click="load">刷新</el-button>
        <el-button @click="onExport">导出</el-button>
      </div>
    </section>

    <!-- 数据概览（紧凑 6 卡） -->
    <div class="p-stats">
      <div class="p-stat"><div class="num">{{ ov.activeEmployees ?? '—' }}</div><div class="label">在编人数</div><div class="hint">在职员工</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-success)">{{ ov.vacancyTotal ?? '—' }}</div><div class="label">可用缺额</div><div class="hint">编制−在编−占用</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-primary)">{{ ov.recruitingDemands ?? '—' }}</div><div class="label">在招需求</div><div class="hint">招聘中</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-success)">{{ ov.monthHired ?? '—' }}</div><div class="label">本月入职</div><div class="hint">已确认</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-danger)">{{ ov.monthOffboard ?? '—' }}</div><div class="label">本月离职</div><div class="hint">已确认</div></div>
      <div class="p-stat"><div class="num">{{ monthReg }}</div><div class="label">本月转正</div><div class="hint">已生效</div></div>
    </div>

    <!-- 快捷入口（单行图标条） -->
    <div class="shortcut-strip">
      <div v-for="s in shortcuts" :key="s.label" class="shortcut-chip" @click="$router.push(s.path)">
        <span class="icon">{{ s.icon }}</span>{{ s.label }}
      </div>
    </div>

    <!-- 主区：三列等高，一屏看全 -->
    <div class="row-main">
      <!-- 待办 -->
      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">待办</h2></div>
          <span class="p-tag p-tag-primary">{{ data.todos?.length || 0 }} 模块</span>
        </div>
        <div class="todo-grid body-scroll">
          <div v-for="t in todoCards" :key="t.key" class="todo-card" @click="$router.push(t.path)">
            <span class="todo-icon" :style="{ background: t.color + '18', color: t.color }">{{ t.icon }}</span>
            <div class="todo-main">
              <div class="todo-num">{{ t.count }}</div>
              <div class="todo-name">{{ t.name }}</div>
            </div>
            <span class="todo-go">→</span>
          </div>
        </div>
      </div>

      <!-- 预警 -->
      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">预警</h2></div>
          <span class="p-tag p-tag-danger">{{ highCount }} 条高风险</span>
        </div>
        <div class="alert-list body-scroll">
          <div v-for="(a, i) in data.alerts" :key="i" class="alert-item" :class="{ 'is-high': a.level === '高' }" @click="$router.push(a.path)">
            <div class="alert-icon">{{ a.level === '高' ? '!' : '·' }}</div>
            <div class="alert-main">
              <div class="alert-title">{{ a.type }}</div>
              <div class="alert-sub">{{ a.content }}</div>
            </div>
            <span class="p-tag" :class="a.level === '高' ? 'p-tag-danger' : 'p-tag-warn'">{{ a.level }}</span>
          </div>
          <el-empty v-if="!data.alerts?.length" description="暂无预警" :image-size="50" />
        </div>
      </div>

      <!-- 数据洞察 -->
      <div class="p-card dash insight-card">
        <div class="p-card-head">
          <div><h2 class="p-card-title">数据洞察</h2></div>
        </div>
        <div class="insight-body body-scroll">
          <div class="insight-block">
            <div class="insight-title">编制利用率</div>
            <div ref="donutRef" class="donut" />
            <div class="insight-note">在编 {{ util.incumbent ?? '—' }} / 编制 {{ util.quota ?? '—' }} · 利用率 {{ util.rate ?? 0 }}%</div>
          </div>
          <div class="insight-block">
            <div class="insight-title">近 6 月入离职趋势</div>
            <div ref="trendRef" class="trend" />
          </div>
        </div>
      </div>

      <!-- 日程 -->
      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">未来七天日程</h2></div>
          <span class="p-tag p-tag-neutral">{{ data.schedule?.length || 0 }} 项</span>
        </div>
        <div class="schedule-list body-scroll">
          <div v-for="(s, i) in data.schedule" :key="i" class="schedule-item" @click="$router.push(s.path)">
            <div class="schedule-date"><b>{{ s.date.slice(5) }}</b>{{ dateLabel(s.date) }}</div>
            <div class="schedule-main">
              <div class="title">{{ s.title }}</div>
              <div class="sub">{{ s.sub }}</div>
            </div>
            <span class="p-tag" :class="schedTag(s.type)">{{ s.type }}</span>
          </div>
          <el-empty v-if="!data.schedule?.length" description="未来七天暂无日程" :image-size="50" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '../../api/request'
import { getDeptTree } from '../../api/org'
import * as echarts from 'echarts'
import { useAuthStore } from '../../store/auth'

const auth = useAuthStore()
const loading = ref(true)
const data = ref({ todos: [], alerts: [], overview: {}, schedule: [] })
const ov = computed(() => data.value.overview || {})
const todoTotal = computed(() => (data.value.todos || []).reduce((s, t) => s + (t.count || 0), 0))
const highCount = computed(() => (data.value.alerts || []).filter(a => a.level === '高').length)
const monthReg = '—'
const centerId = ref(null)
const util = computed(() => data.value.estUtil || {})
const donutRef = ref()
const trendRef = ref()
let donutChart = null
let trendChart = null

function renderCharts() {
  if (donutRef.value) {
    if (!donutChart) donutChart = echarts.init(donutRef.value)
    const u = data.value.estUtil || {}
    donutChart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie', radius: ['62%', '85%'], center: ['50%', '50%'],
        label: { show: false },
        data: [
          { name: '在编', value: u.incumbent || 0, itemStyle: { color: '#2563eb' } },
          { name: '招聘占用', value: u.recruitHold || 0, itemStyle: { color: '#f59e0b' } },
          { name: '可用缺额', value: u.vacancy || 0, itemStyle: { color: '#e5e8ef' } }
        ]
      }]
    })
  }
  if (trendRef.value) {
    if (!trendChart) trendChart = echarts.init(trendRef.value)
    const t = data.value.trend || {}
    trendChart.setOption({
      grid: { left: 26, right: 8, top: 24, bottom: 20 },
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, itemWidth: 10, itemHeight: 2, textStyle: { fontSize: 11 } },
      xAxis: { type: 'category', data: t.months || [], axisLabel: { fontSize: 11 }, axisLine: { lineStyle: { color: '#e5e8ef' } } },
      yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f7' } }, axisLabel: { fontSize: 11 } },
      series: [
        { name: '入职', type: 'line', smooth: true, data: t.hired || [], itemStyle: { color: '#15803d' }, areaStyle: { color: 'rgba(21,128,61,.12)' } },
        { name: '离职', type: 'line', smooth: true, data: t.offboard || [], itemStyle: { color: '#b91c1c' }, areaStyle: { color: 'rgba(185,28,28,.10)' } }
      ]
    })
  }
}

const centers = ref([])

function onExport() {
  const qs = centerId.value ? '?centerId=' + centerId.value : ''
  window.open('/api/workbench/export' + qs, '_blank')
}

const shortcuts = [
  { icon: '招', label: '招聘过程', path: '/hr/recruit/workbench' },
  { icon: '需', label: '招聘需求', path: '/hr/recruit/demand/list' },
  { icon: '入', label: '入职台账', path: '/hr/onboarding/list' },
  { icon: '转', label: '转正台账', path: '/hr/regularization/list' },
  { icon: '离', label: '离职台账', path: '/hr/offboarding/list' },
  { icon: '动', label: '调岗晋升', path: '/hr/movement/list' },
  { icon: '绩', label: '绩效通晒', path: '/hr/performance/calibration' },
  { icon: '编', label: '编制台账', path: '/hr/establishment/list' },
  { icon: '岗', label: '岗位管理', path: '/hr/position/list' },
  { icon: '合', label: '合同管理', path: '/hr/contract/list' },
  { icon: '勤', label: '考勤管理', path: '/hr/attendance/list' },
  { icon: '档', label: '员工资料', path: '/hr/employee/list' }
]

const greeting = computed(() => {
  const h = new Date().getHours()
  return h < 11 ? '早上好' : h < 14 ? '中午好' : h < 18 ? '下午好' : '晚上好'
})
const todayText = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })

function dateLabel(dateStr) {
  const today = new Date().toISOString().slice(0, 10)
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10)
  if (dateStr === today) return '今天'
  if (dateStr === tomorrow) return '明天'
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][new Date(dateStr).getDay()]
}

function schedTag(type) {
  return { 面试: 'p-tag-primary', 入职: 'p-tag-success', 离职: 'p-tag-warn', 转正: 'p-tag-primary', 异动: 'p-tag-neutral', 合同: 'p-tag-warn', 考勤: 'p-tag-neutral' }[type] || 'p-tag-neutral'
}

const TODO_META = {
  '招聘需求审批': { icon: '需', color: '#2563eb', name: '需求审批' },
  '入职待确认': { icon: '入', color: '#15803d', name: '入职确认' },
  '转正待评估': { icon: '转', color: '#7c3aed', name: '转正评估' },
  '异动待审批': { icon: '动', color: '#0891b2', name: '异动审批' },
  '离职待审批': { icon: '离', color: '#b91c1c', name: '离职审批' },
  '合同待签订': { icon: '合', color: '#b45309', name: '合同签订' },
  '编制待审批': { icon: '编', color: '#2563eb', name: '编制审批' },
  '假勤待审批': { icon: '勤', color: '#b45309', name: '假勤审批' }
}
const todoCards = computed(() => (data.value.todos || []).map((t, i) => {
  const meta = TODO_META[t.label] || { icon: t.label.slice(0, 1), color: '#6b7280', name: t.label }
  return { key: i, icon: meta.icon, color: meta.color, name: meta.name, count: t.count, path: t.path }
}))

async function load() {
  loading.value = true
  try {
    const q = centerId.value ? '?centerId=' + centerId.value : ''
    data.value = await request.get('/workbench' + q)
    renderCharts()
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  load()
  const tree = await getDeptTree()
  centers.value = tree.length ? (tree[0].children || []) : []
})
</script>

<style scoped>
.workbench { height: calc(100vh - 112px); display: flex; flex-direction: column; }

/* Hero 单行紧凑 */
.hero {
  position: relative; overflow: hidden;
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  padding: 12px 20px; margin-bottom: 12px; flex: none;
  border-radius: var(--p-radius);
  background: linear-gradient(120deg, #0b1e52 0%, #12308a 55%, #2563eb 100%);
  box-shadow: 0 8px 24px rgba(11, 30, 82, .28);
  color: #fff;
}
.hero .aurora { position: absolute; border-radius: 50%; filter: blur(60px); opacity: .5; pointer-events: none; }
.hero .a1 { width: 280px; height: 280px; background: #3b82f6; top: -140px; right: 12%; }
.hero .a2 { width: 200px; height: 200px; background: #22d3ee; bottom: -140px; left: 32%; opacity: .3; }
.hero-left { display: flex; align-items: baseline; gap: 14px; position: relative; z-index: 1; }
.hero h1 { margin: 0; font-size: 18px; text-shadow: 0 2px 12px rgba(4, 12, 44, .4); }
.hero p { margin: 0; color: rgba(255, 255, 255, .75); font-size: 12px; }
.hero-actions { position: relative; z-index: 1; }
.hero-actions { display: flex; gap: 8px; align-items: center; }

/* 数据卡紧凑 */
.p-stats { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 10px; margin-bottom: 12px; flex: none; }
.p-stat {
  background: #fff; border: 1px solid var(--p-line); border-radius: var(--p-radius);
  padding: 8px 12px; box-shadow: var(--p-shadow);
}
.p-stat .num { font-size: 20px; font-weight: 600; line-height: 1.25; font-variant-numeric: tabular-nums; }
.p-stat .label { color: var(--p-muted); font-size: 12px; }
.p-stat .hint { color: var(--p-subtle); font-size: 11px; }

/* 快捷入口单行条 */
.shortcut-strip { display: flex; gap: 8px; margin-bottom: 12px; flex: none; overflow-x: auto; padding-bottom: 2px; }
.shortcut-chip {
  display: flex; align-items: center; gap: 6px; padding: 6px 12px; flex: none;
  border: 1px solid var(--p-line); border-radius: 999px; background: #fff;
  cursor: pointer; font-size: 12px; color: var(--p-text); transition: all .15s;
}
.shortcut-chip:hover { border-color: var(--p-primary-line); background: var(--p-primary-weak); color: var(--p-primary); }
.shortcut-chip .icon { width: 20px; height: 20px; border-radius: 6px; background: var(--p-primary-weak); color: var(--p-primary); display: inline-flex; align-items: center; justify-content: center; font-size: 10px; flex: none; }

/* 主区：三列等高撑满剩余视口 */
.row-main { display: grid; grid-template-columns: 1.1fr 1fr 1fr 0.9fr; gap: 12px; flex: 1; min-height: 0; }
.p-card {
  background: #fff; border: 1px solid var(--p-line); border-radius: var(--p-radius);
  box-shadow: var(--p-shadow); padding: 12px 14px;
}
.p-card.dash { display: flex; flex-direction: column; min-height: 0; overflow: hidden; }
.p-card-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; flex: none; }
.p-card-title { margin: 0; font-size: 14px; font-weight: 600; }
.body-scroll { flex: 1; min-height: 0; overflow-y: auto; }

.p-tag { display: inline-flex; align-items: center; padding: 1px 8px; border-radius: 999px; font-size: 12px; line-height: 20px; white-space: nowrap; }
.p-tag-primary { background: var(--p-primary-weak); color: #1e40af; border: 1px solid var(--p-primary-line); }
.p-tag-success { background: var(--p-success-weak); color: var(--p-success); border: 1px solid #c8ead4; }
.p-tag-warn { background: var(--p-warn-weak); color: var(--p-warn); border: 1px solid #f2ddb4; }
.p-tag-neutral { background: #f3f4f6; color: var(--p-muted); border: 1px solid var(--p-line); }
.p-tag-danger { background: var(--p-danger-weak); color: var(--p-danger); border: 1px solid #f5c6c6; }

/* 待办卡 */
.todo-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; align-content: start; }
.todo-card {
  display: flex; align-items: center; gap: 8px;
  border: 1px solid var(--p-line); border-radius: 9px; background: #fff; padding: 10px;
  cursor: pointer; transition: all .15s;
}
.todo-card:hover { border-color: var(--p-primary-line); background: #fafcff; }
.todo-icon { width: 30px; height: 30px; border-radius: 8px; display: inline-flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; flex: none; }
.todo-main { flex: 1; min-width: 0; }
.todo-num { font-size: 18px; font-weight: 700; line-height: 1.2; font-variant-numeric: tabular-nums; }
.todo-name { font-size: 12px; color: var(--p-muted); }
.todo-go { font-size: 12px; color: var(--p-subtle); opacity: 0; transition: opacity .15s; }
.todo-card:hover .todo-go { opacity: 1; color: var(--p-primary); }

/* 预警 */
.alert-list { display: flex; flex-direction: column; gap: 7px; }
.alert-item { display: flex; align-items: flex-start; gap: 8px; padding: 8px 10px; border: 1px solid var(--p-line); border-radius: 8px; background: #fff; cursor: pointer; }
.alert-item:hover { border-color: var(--p-primary-line); }
.alert-icon { width: 22px; height: 22px; border-radius: 6px; display: flex; align-items: center; justify-content: center; background: var(--p-warn-weak); color: var(--p-warn); font-size: 11px; flex: none; }
.alert-item.is-high .alert-icon { background: var(--p-danger-weak); color: var(--p-danger); }
.alert-main { flex: 1; min-width: 0; }
.alert-title { font-size: 13px; font-weight: 500; }
.alert-sub { font-size: 12px; color: var(--p-muted); margin-top: 1px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* 日程 */
.schedule-list { display: flex; flex-direction: column; }
.schedule-item { display: flex; gap: 8px; padding: 8px 0; border-bottom: 1px dashed var(--p-line); cursor: pointer; }
.schedule-item:last-child { border-bottom: 0; }
.schedule-date { width: 50px; flex: none; color: var(--p-muted); font-size: 11px; line-height: 1.4; }
.schedule-date b { display: block; color: var(--p-text); font-size: 13px; }
.schedule-main { flex: 1; min-width: 0; }
.schedule-main .title { font-size: 13px; font-weight: 500; }
.schedule-main .sub { font-size: 12px; color: var(--p-muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* 洞察列 */
.insight-card { background: linear-gradient(160deg, #101c3d 0%, #16295f 100%) !important; border: 1px solid rgba(96, 165, 250, .25) !important; color: #dbe7ff; }
.insight-card .p-card-title { color: #fff; }
.insight-body { display: flex; flex-direction: column; gap: 14px; }
.insight-block { background: rgba(255, 255, 255, .05); border: 1px solid rgba(255, 255, 255, .08); border-radius: 10px; padding: 12px; }
.insight-title { font-size: 12px; color: rgba(219, 231, 255, .75); margin-bottom: 8px; }
.donut { height: 130px; }
.trend { height: 150px; }
.insight-note { font-size: 12px; color: rgba(219, 231, 255, .8); text-align: center; margin-top: 2px; }

/* 洞察列 */
.insight-card { background: linear-gradient(160deg, #101c3d 0%, #16295f 100%) !important; border: 1px solid rgba(96, 165, 250, .25) !important; color: #dbe7ff; }
.insight-card .p-card-title { color: #fff; }
.insight-body { display: flex; flex-direction: column; gap: 14px; }
.insight-block { background: rgba(255, 255, 255, .05); border: 1px solid rgba(255, 255, 255, .08); border-radius: 10px; padding: 12px; }
.insight-title { font-size: 12px; color: rgba(219, 231, 255, .75); margin-bottom: 8px; }
.donut { height: 130px; }
.trend { height: 150px; }
.insight-note { font-size: 12px; color: rgba(219, 231, 255, .8); text-align: center; margin-top: 2px; }

@media (max-width: 1200px) {
  .row-main { grid-template-columns: 1fr 1fr; }
  .row-main .dash:last-child { grid-column: 1 / -1; }
  .p-stats { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
</style>
