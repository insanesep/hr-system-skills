<template>
  <div class="login-page">
    <!-- 左侧品牌视觉区 -->
    <div class="brand-side">
      <div class="brand-inner">
        <div class="logo-row">
          <span class="logo-badge">人</span>
          <span class="logo-name">HRBP 人资管理系统</span>
        </div>
        <h1 class="slogan">让组织与人<br />都被看见、被成就</h1>
        <p class="slogan-sub">覆盖「编制 → 招聘 → 入职 → 转正 → 异动 → 绩效 → 离职」<br />的员工全生命周期一体化管理平台</p>

        <div class="feature-list">
          <div class="feature" v-for="f in features" :key="f.text">
            <span class="dot" />{{ f.text }}
          </div>
        </div>

        <!-- 悬浮业务卡片装饰 -->
        <div class="float-cards">
          <div class="fcard fc-1">
            <div class="fc-num">842</div><div class="fc-label">在编人数</div>
          </div>
          <div class="fcard fc-2">
            <div class="fc-bar"><i style="width:72%" /></div>
            <div class="fc-label">招聘漏斗 · 转化率 72%</div>
          </div>
          <div class="fcard fc-3">
            <div class="fc-todo"><span class="fc-check">✓</span> 入职确认 · 已完成</div>
            <div class="fc-todo dim"><span class="fc-check pending">3</span> 转正待评估</div>
          </div>
        </div>
      </div>
      <div class="brand-foot">HRBP · 组织 / 人才 / 效能</div>
    </div>

    <!-- 右侧登录表单区 -->
    <div class="form-side">
      <div class="form-box">
        <h2>欢迎回来</h2>
        <p class="form-sub">登录你的工作台</p>
        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password :prefix-icon="Lock" />
          </el-form-item>
          <el-button type="primary" class="submit" :loading="loading" @click="submit">
            {{ loading ? '正在登录…' : '登 录' }}
          </el-button>
        </el-form>
        <div class="demo-hint">
          <span>演示账号：admin / admin123</span>
        </div>
      </div>
      <div class="form-foot">© 2026 HRBP 人资管理系统</div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../store/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const features = [
  { text: '组织五级树与职级矩阵，编制缺额实时可见' },
  { text: '招聘全流程：需求 → 面试 → Offer → 到岗核销' },
  { text: '入转调离单据链，回写档案与成长时间线' },
  { text: '绩效目标 / 评价 / 通晒闭环，考勤假勤联动' }
]

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await auth.login(form)
    ElMessage.success('登录成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(420px, 1fr);
}

/* ===== 左侧品牌区 ===== */
.brand-side {
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #1d3fbf 0%, #2563eb 55%, #4f83f1 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 48px 56px;
}
.brand-side::before {
  content: '';
  position: absolute; inset: 0;
  background:
    radial-gradient(circle at 82% 18%, rgba(255,255,255,.14) 0, transparent 260px),
    radial-gradient(circle at 12% 88%, rgba(255,255,255,.10) 0, transparent 300px);
  pointer-events: none;
}
.brand-inner { position: relative; max-width: 560px; }
.logo-row { display: flex; align-items: center; gap: 10px; margin-bottom: 40px; }
.logo-badge {
  width: 36px; height: 36px; border-radius: 10px;
  background: rgba(255,255,255,.18); border: 1px solid rgba(255,255,255,.35);
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 17px; font-weight: 600;
}
.logo-name { font-size: 17px; font-weight: 600; letter-spacing: .02em; }
.slogan { font-size: 36px; line-height: 1.35; font-weight: 700; margin: 0 0 14px; letter-spacing: .01em; }
.slogan-sub { font-size: 14px; line-height: 1.9; color: rgba(255,255,255,.82); margin: 0 0 34px; }
.feature-list { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 20px; margin-bottom: 44px; }
.feature { display: flex; align-items: flex-start; gap: 8px; font-size: 13px; color: rgba(255,255,255,.88); line-height: 1.6; }
.feature .dot { width: 6px; height: 6px; border-radius: 50%; background: #fff; opacity: .9; margin-top: 7px; flex: none; }

/* 悬浮业务卡片 */
.float-cards { position: relative; height: 150px; }
.fcard {
  position: absolute;
  background: rgba(255,255,255,.96);
  color: #1f2937;
  border-radius: 12px;
  padding: 14px 18px;
  box-shadow: 0 14px 34px rgba(12, 32, 90, .28);
  animation: floaty 5s ease-in-out infinite;
}
.fc-1 { left: 0; top: 8px; width: 130px; }
.fc-2 { left: 170px; top: 0; width: 190px; animation-delay: .8s; }
.fc-3 { left: 60px; top: 74px; width: 240px; animation-delay: 1.6s; }
@keyframes floaty {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}
.fc-num { font-size: 26px; font-weight: 700; color: #2563eb; }
.fc-label { font-size: 12px; color: #6b7280; margin-top: 2px; }
.fc-bar { height: 7px; border-radius: 999px; background: #eef2f7; overflow: hidden; margin-bottom: 6px; }
.fc-bar i { display: block; height: 100%; background: linear-gradient(90deg, #2563eb, #67c23a); }
.fc-todo { font-size: 12px; color: #15803d; font-weight: 600; display: flex; align-items: center; gap: 6px; }
.fc-todo.dim { color: #b45309; margin-top: 6px; }
.fc-check { width: 16px; height: 16px; border-radius: 50%; background: #eaf7ef; display: inline-flex; align-items: center; justify-content: center; font-size: 10px; }
.fc-check.pending { background: #fff7e6; }
.brand-foot { position: absolute; left: 56px; bottom: 28px; font-size: 12px; color: rgba(255,255,255,.55); letter-spacing: .12em; }

/* ===== 右侧表单区 ===== */
.form-side {
  background: #fff;
  display: flex; flex-direction: column; justify-content: center;
  padding: 48px;
  position: relative;
}
.form-box { width: 100%; max-width: 360px; margin: 0 auto; }
.form-box h2 { font-size: 26px; font-weight: 700; color: #1f2937; margin: 0 0 6px; }
.form-sub { font-size: 13px; color: #9aa3b2; margin: 0 0 28px; }
.submit { width: 100%; margin-top: 8px; height: 44px; font-size: 15px; border-radius: 10px; }
.form-box :deep(.el-input__wrapper) { border-radius: 10px; padding: 4px 12px; }
.demo-hint {
  margin-top: 20px; padding: 10px 14px;
  background: #f4f6fa; border-radius: 8px;
  font-size: 12px; color: #6b7280; text-align: center;
}
.form-foot { position: absolute; bottom: 24px; left: 0; right: 0; text-align: center; font-size: 12px; color: #c3c8d1; }

@media (max-width: 900px) {
  .login-page { grid-template-columns: 1fr; }
  .brand-side { display: none; }
}
</style>
