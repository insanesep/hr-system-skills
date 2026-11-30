<template>
  <div v-loading="loading" class="workbench">
    <!-- Hero -->
    <section class="hero">
      <div>
        <h1>{{ greeting }}，{{ auth.userInfo?.realName || '同事' }}</h1>
        <p>{{ todayText }} · 待办 {{ todoTotal }} 项 · 预警 {{ data.alerts?.length || 0 }} 条 · 未来 7 天日程 {{ data.schedule?.length || 0 }} 项</p>
      </div>
      <div class="hero-actions">
        <el-select v-model="centerId" placeholder="组织范围（全部）" clearable style="width:170px" @change="load">
          <el-option v-for="c in centers" :key="c.id" :label="c.deptName" :value="Number(c.id)" />
        </el-select>
        <el-button @click="load">刷新</el-button>
        <el-button @click="onExport">导出</el-button>
      </div>
    </section>

    <!-- 数据概览 -->
    <div class="p-stats">
      <div class="p-stat"><div class="num">{{ ov.activeEmployees ?? '—' }}</div><div class="label">在编人数</div><div class="hint">在职员工总数</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-success)">{{ ov.vacancyTotal ?? '—' }}</div><div class="label">可用缺额</div><div class="hint">编制 − 在编 − 占用</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-primary)">{{ ov.recruitingDemands ?? '—' }}</div><div class="label">在招需求</div><div class="hint">招聘中需求</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-success)">{{ ov.monthHired ?? '—' }}</div><div class="label">本月入职</div><div class="hint">已确认入职</div></div>
      <div class="p-stat"><div class="num" style="color:var(--p-danger)">{{ ov.monthOffboard ?? '—' }}</div><div class="label">本月离职</div><div class="hint">已确认离职</div></div>
      <div class="p-stat"><div class="num">{{ monthReg }}</div><div class="label">本月转正</div><div class="hint">已生效</div></div>
    </div>

    <!-- 主区：待办（2fr）+ 预警（1fr）等高 -->
    <div class="row-main">
      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">待办</h2><p class="p-card-sub">按来源模块汇总当前可处理记录，点击进入对应台账</p></div>
          <span class="p-tag p-tag-primary">{{ data.todos?.length || 0 }} 个模块</span>
        </div>
        <div class="todo-grid">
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

      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">预警</h2><p class="p-card-sub">按严重程度排序，点击进入来源模块处理</p></div>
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
          <el-empty v-if="!data.alerts?.length" description="暂无预警" :image-size="60" />
        </div>
      </div>
    </div>

    <!-- 次区：日程（2fr）+ 快捷入口（1fr）等高 -->
    <div class="row-main">
      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">未来七天日程</h2><p class="p-card-sub">面试、入职、离职、转正、异动与合同节点</p></div>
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
          <el-empty v-if="!data.schedule?.length" description="未来七天暂无日程" :image-size="60" />
        </div>
      </div>

      <div class="p-card dash">
        <div class="p-card-head">
          <div><h2 class="p-card-title">快捷入口</h2><p class="p-card-sub">常用功能直达</p></div>
        </div>
        <div class="shortcut-grid body-scroll">
          <div v-for="s in shortcuts" :key="s.label" class="shortcut" @click="$router.push(s.path)">
            <span class="icon">{{ s.icon }}</span>{{ s.label }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '../../api/request'
import { getDeptTree } from '../../api/org'
import { useAuthStore } from '../../store/auth'

const auth = useAuthStore()
const loading = ref(true)
const data = ref({ todos: [], alerts: [], overview: {}, schedule: [] })
const ov = computed(() => data.value.overview || {})
const todoTotal = computed(() => (data.value.todos || []).reduce((s, t) => s + (t.count || 0), 0))
const highCount = computed(() => (data.value.alerts || []).filter(a => a.level === '高').length)
const monthReg = '—'
const centerId = ref(null)
const centers = ref([])

function onExport() {
  const q = centerId.value ? '?centerId=' + centerId.value : ''
  window.open('/api/workbench/export' + q, '_blank')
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
.hero {
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  padding: 16px 20px; margin-bottom: 14px;
  border: 1px solid var(--p-line); border-radius: var(--p-radius);
  background: linear-gradient(120deg, #fff, #f4f8ff); box-shadow: var(--p-shadow);
}
.hero h1 { margin: 0; font-size: 20px; }
.hero p { margin: 4px 0 0; color: var(--p-muted); font-size: 13px; }
.hero-actions { display: flex; gap: 8px; align-items: center; }

/* 等高行：两列，卡片同高、内容内部滚动 */
.row-main {
  display: grid; grid-template-columns: minmax(0, 1.8fr) minmax(0, 1fr);
  gap: 14px; margin-bottom: 14px;
}
.p-card {
  background: #fff; border: 1px solid var(--p-line); border-radius: var(--p-radius);
  box-shadow: var(--p-shadow); padding: 14px 16px;
}
.p-card.dash { display: flex; flex-direction: column; height: 320px; }
.p-card-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 12px; flex: none; }
.p-card-title { margin: 0; font-size: 15px; font-weight: 600; }
.p-card-sub { margin: 3px 0 0; color: var(--p-muted); font-size: 12px; }
.body-scroll { flex: 1; min-height: 0; overflow-y: auto; }

.p-tag { display: inline-flex; align-items: center; padding: 1px 8px; border-radius: 999px; font-size: 12px; line-height: 20px; white-space: nowrap; }
.p-tag-primary { background: var(--p-primary-weak); color: #1e40af; border: 1px solid var(--p-primary-line); }
.p-tag-success { background: var(--p-success-weak); color: var(--p-success); border: 1px solid #c8ead4; }
.p-tag-warn { background: var(--p-warn-weak); color: var(--p-warn); border: 1px solid #f2ddb4; }
.p-tag-neutral { background: #f3f4f6; color: var(--p-muted); border: 1px solid var(--p-line); }
.p-tag-danger { background: var(--p-danger-weak); color: var(--p-danger); border: 1px solid #f5c6c6; }

/* 待办卡 */
.todo-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; align-content: start; flex: 1; overflow-y: auto; }
.todo-card {
  display: flex; align-items: center; gap: 10px;
  border: 1px solid var(--p-line); border-radius: 10px; background: #fff; padding: 12px;
  cursor: pointer; transition: all .15s; height: 62px;
}
.todo-card:hover { border-color: var(--p-primary-line); background: #fafcff; box-shadow: 0 4px 14px rgba(37, 99, 235, .08); }
.todo-icon { width: 32px; height: 32px; border-radius: 8px; display: inline-flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; flex: none; }
.todo-main { flex: 1; min-width: 0; }
.todo-num { font-size: 20px; font-weight: 700; line-height: 1.2; font-variant-numeric: tabular-nums; }
.todo-name { font-size: 12px; color: var(--p-muted); }
.todo-go { font-size: 13px; color: var(--p-subtle); opacity: 0; transition: opacity .15s; }
.todo-card:hover .todo-go { opacity: 1; color: var(--p-primary); }

/* 预警 */
.alert-list { display: flex; flex-direction: column; gap: 8px; }
.alert-item { display: flex; align-items: flex-start; gap: 10px; padding: 9px 10px; border: 1px solid var(--p-line); border-radius: 8px; background: #fff; cursor: pointer; }
.alert-item:hover { border-color: var(--p-primary-line); }
.alert-icon { width: 24px; height: 24px; border-radius: 7px; display: flex; align-items: center; justify-content: center; background: var(--p-warn-weak); color: var(--p-warn); font-size: 12px; flex: none; }
.alert-item.is-high .alert-icon { background: var(--p-danger-weak); color: var(--p-danger); }
.alert-main { flex: 1; min-width: 0; }
.alert-title { font-size: 13px; font-weight: 500; }
.alert-sub { font-size: 12px; color: var(--p-muted); margin-top: 1px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* 日程 */
.schedule-list { display: flex; flex-direction: column; }
.schedule-item { display: flex; gap: 10px; padding: 8px 0; border-bottom: 1px dashed var(--p-line); cursor: pointer; }
.schedule-item:last-child { border-bottom: 0; }
.schedule-date { width: 54px; flex: none; color: var(--p-muted); font-size: 12px; line-height: 1.4; }
.schedule-date b { display: block; color: var(--p-text); font-size: 13px; }
.schedule-main { flex: 1; min-width: 0; }
.schedule-main .title { font-size: 13px; font-weight: 500; }
.schedule-main .sub { font-size: 12px; color: var(--p-muted); }

/* 快捷入口 */
.shortcut-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; align-content: start; }
.shortcut { display: flex; align-items: center; gap: 8px; padding: 10px; border: 1px solid var(--p-line); border-radius: 8px; background: #fff; cursor: pointer; font-size: 13px; }
.shortcut:hover { border-color: var(--p-primary-line); background: var(--p-primary-weak); }
.shortcut .icon { width: 26px; height: 26px; border-radius: 7px; background: var(--p-primary-weak); color: var(--p-primary); display: flex; align-items: center; justify-content: center; font-size: 12px; flex: none; }

@media (max-width: 1100px) {
  .row-main { grid-template-columns: 1fr; }
  .p-card.dash { height: auto; max-height: 340px; }
  .todo-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
