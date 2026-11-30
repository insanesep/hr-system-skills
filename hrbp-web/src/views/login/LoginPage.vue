<template>
  <div class="login-page">
    <!-- 全屏背景层 -->
    <div class="bg-layer">
      <div class="aurora a1" />
      <div class="aurora a2" />
      <div class="aurora a3" />
      <div class="grid-overlay" />
    </div>

    <!-- 顶部品牌条 -->
    <header class="top-brand">
      <span class="logo-badge">人</span>
      <span class="logo-name">HRBP 人资管理系统</span>
    </header>

    <!-- 主体：左标语 + 右玻璃登录卡 -->
    <main class="main">
      <section class="hero">
        <h1 class="slogan">让组织与人<br />都被看见、被成就</h1>
        <p class="slogan-sub">员工全生命周期一体化管理平台<br />编制 · 招聘 · 入转调离 · 合同 · 考勤 · 绩效 · 人才盘点</p>
        <div class="chips">
          <span class="chip" v-for="c in chips" :key="c">{{ c }}</span>
        </div>
      </section>

      <section class="glass-card">
        <h2>欢迎回来</h2>
        <p class="card-sub">登录你的工作台</p>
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
        <div class="demo-hint">演示账号：admin / admin123</div>
      </section>
    </main>

    <footer class="foot">© 2026 HRBP · 组织 / 人才 / 效能</footer>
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

const chips = ['组织五级树', '职级矩阵', '编制缺额', '招聘漏斗', '成长时间线', '绩效通晒', '九宫格盘点']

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
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: #0b1e52;
}

/* ===== 全屏背景 ===== */
.bg-layer { position: absolute; inset: 0; z-index: 0; }
.bg-layer::before {
  content: '';
  position: absolute; inset: 0;
  background: linear-gradient(160deg, #081741 0%, #12308a 45%, #2563eb 100%);
}
.aurora {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: .55;
  animation: drift 14s ease-in-out infinite alternate;
}
.a1 { width: 560px; height: 560px; background: #3b82f6; top: -180px; right: -120px; }
.a2 { width: 460px; height: 460px; background: #60a5fa; bottom: -200px; left: -120px; animation-delay: 3s; }
.a3 { width: 380px; height: 380px; background: #22d3ee; top: 38%; left: 42%; opacity: .28; animation-delay: 6s; }
@keyframes drift {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(40px, -30px) scale(1.08); }
}
.grid-overlay {
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(255,255,255,.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255,255,255,.045) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: radial-gradient(ellipse at 30% 40%, #000 0%, transparent 75%);
}

/* ===== 顶部品牌条 ===== */
.top-brand {
  position: relative; z-index: 2;
  display: flex; align-items: center; gap: 10px;
  padding: 26px 44px;
  color: #fff;
}
.logo-badge {
  width: 34px; height: 34px; border-radius: 10px;
  background: rgba(255,255,255,.16); border: 1px solid rgba(255,255,255,.35);
  backdrop-filter: blur(6px);
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 16px; font-weight: 600;
}
.logo-name { font-size: 16px; font-weight: 600; letter-spacing: .03em; }

/* ===== 主体布局 ===== */
.main {
  position: relative; z-index: 2;
  flex: 1;
  display: flex; align-items: center; justify-content: space-between;
  gap: 40px;
  padding: 0 8vw;
}
.hero { color: #fff; max-width: 620px; }
.slogan {
  font-size: clamp(34px, 4.2vw, 52px);
  line-height: 1.28;
  font-weight: 800;
  letter-spacing: .02em;
  margin: 0 0 22px;
  text-shadow: 0 4px 24px rgba(4, 12, 44, .35);
}
.slogan-sub {
  font-size: 15px; line-height: 2; color: rgba(255,255,255,.78); margin: 0 0 30px;
}
.chips { display: flex; flex-wrap: wrap; gap: 10px; }
.chip {
  padding: 6px 14px; border-radius: 999px;
  background: rgba(255,255,255,.12); border: 1px solid rgba(255,255,255,.22);
  backdrop-filter: blur(6px);
  font-size: 12.5px; color: rgba(255,255,255,.9);
}

/* ===== 玻璃登录卡 ===== */
.glass-card {
  width: 400px; flex: none;
  padding: 38px 36px 28px;
  border-radius: 18px;
  background: rgba(255,255,255,.92);
  backdrop-filter: blur(18px);
  box-shadow: 0 28px 70px rgba(4, 12, 44, .45), 0 0 0 1px rgba(255,255,255,.5) inset;
}
.glass-card h2 { font-size: 24px; font-weight: 700; color: #1f2937; margin: 0 0 4px; }
.card-sub { font-size: 13px; color: #9aa3b2; margin: 0 0 26px; }
.submit { width: 100%; margin-top: 8px; height: 44px; font-size: 15px; border-radius: 10px; }
.glass-card :deep(.el-input__wrapper) { border-radius: 10px; padding: 4px 12px; }
.demo-hint {
  margin-top: 18px; padding: 9px 14px;
  background: #f4f6fa; border-radius: 8px;
  font-size: 12px; color: #6b7280; text-align: center;
}

.foot {
  position: relative; z-index: 2;
  text-align: center; padding: 20px;
  font-size: 12px; color: rgba(255,255,255,.5); letter-spacing: .1em;
}

@media (max-width: 960px) {
  .main { justify-content: center; padding: 0 24px; }
  .hero { display: none; }
  .glass-card { width: 100%; max-width: 400px; }
}
</style>
