<template>
  <el-container class="admin-layout">
    <el-aside :width="collapsed ? '64px' : '216px'" class="aside">
      <div class="logo" @click="$router.push('/')">
        <span class="logo-icon">人</span>
        <span v-show="!collapsed" class="logo-text">HRBP 人资管理</span>
      </div>
      <el-menu :default-active="$route.path" :collapse="collapsed" router unique-opened class="side-menu">
        <template v-for="menu in menuTree" :key="menu.id">
          <el-sub-menu v-if="menu.children?.length" :index="menu.path || String(menu.id)">
            <template #title>
              <el-icon><component :is="menu.icon || 'Folder'" /></el-icon>
              <span>{{ menu.menuName }}</span>
            </template>
            <el-menu-item v-for="child in menu.children" :key="child.id" :index="child.path">
              <span class="dot" />{{ child.menuName }}
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="menu.path">
            <el-icon><component :is="menu.icon || 'Document'" /></el-icon>
            <span>{{ menu.menuName }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header" height="52px">
        <el-icon class="collapse-btn" @click="collapsed = !collapsed">
          <Fold v-if="!collapsed" /><Expand v-else />
        </el-icon>
        <span class="crumb">{{ $route.meta.title || '工作台' }}</span>
        <div class="spacer" />
        <el-dropdown @command="onCommand">
          <span class="user">
            <span class="avatar">{{ avatarText }}</span>
            <span class="name">{{ auth.userInfo?.realName || auth.userInfo?.username }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()
const router = useRouter()
const collapsed = ref(false)

const menuTree = computed(() => {
  const map = new Map()
  const roots = []
  for (const m of auth.menus) map.set(String(m.id), { ...m, children: [] })
  for (const m of map.values()) {
    const pid = String(m.parentId ?? '0')
    if (pid !== '0' && map.has(pid)) map.get(pid).children.push(m)
    else roots.push(m)
  }
  return roots
})

const avatarText = computed(() => (auth.userInfo?.realName || auth.userInfo?.username || 'U').slice(0, 1))

function onCommand(cmd) {
  if (cmd === 'logout') {
    auth.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.admin-layout { height: 100vh; }
.aside {
  background: #fff;
  border-right: 1px solid var(--p-line);
  transition: width .2s;
  display: flex;
  flex-direction: column;
}
.logo {
  height: 52px; display: flex; align-items: center; gap: 10px; padding: 0 16px;
  border-bottom: 1px solid var(--p-line); cursor: pointer; flex: none;
}
.logo-icon {
  width: 28px; height: 28px; border-radius: 8px; background: var(--p-primary); color: #fff;
  display: inline-flex; align-items: center; justify-content: center; font-size: 14px; font-weight: 600; flex: none;
}
.logo-text { font-size: 15px; font-weight: 600; color: var(--p-text); white-space: nowrap; }
.side-menu { border-right: none; flex: 1; overflow-y: auto; }
.side-menu :deep(.el-menu-item), .side-menu :deep(.el-sub-menu__title) {
  height: 42px; line-height: 42px; font-size: 13px; color: var(--p-text);
}
.side-menu :deep(.el-sub-menu .el-menu-item) {
  height: 38px; line-height: 38px; min-width: 0; padding-left: 42px !important; color: var(--p-muted);
}
.side-menu :deep(.el-menu-item.is-active) {
  color: var(--p-primary); background: var(--p-primary-weak); font-weight: 600;
}
.side-menu :deep(.el-menu-item:hover), .side-menu :deep(.el-sub-menu__title:hover) { background: var(--p-primary-weak); }
.side-menu .dot {
  display: inline-block; width: 5px; height: 5px; border-radius: 50%;
  background: currentColor; opacity: .4; margin-right: 8px; vertical-align: middle;
}
.header {
  display: flex; align-items: center; gap: 12px;
  background: #fff; border-bottom: 1px solid var(--p-line);
  position: sticky; top: 0; z-index: 30;
}
.collapse-btn { cursor: pointer; font-size: 17px; color: var(--p-muted); }
.crumb { color: var(--p-muted); font-size: 13px; }
.spacer { flex: 1; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.avatar {
  width: 28px; height: 28px; border-radius: 50%; background: #dbeafe; color: #1e40af;
  display: inline-flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 600;
}
.user .name { font-size: 13px; color: var(--p-text); }
.main { background: var(--p-bg); padding: 20px 24px 60px; overflow-y: auto; }
@media (min-width: 1440px) {
  .main > * { max-width: 1440px; margin-left: auto; margin-right: auto; }
}
</style>
