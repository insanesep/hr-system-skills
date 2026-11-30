<template>
  <div>
    <PageHead icon="角" title="角色管理" sub="角色与菜单授权：控制左侧菜单可见性与按钮权限" />

    <ProTable title="角色列表" :loading="loading" @refresh="load">
      <el-table :data="list" border>
        <el-table-column prop="roleCode" label="角色编码" width="140" />
        <el-table-column prop="roleName" label="角色名称" width="140" />
        <el-table-column prop="remark" label="说明" min-width="200" />
        <el-table-column label="已授权菜单" width="110" align="right">
          <template #default="{ row }">{{ menuCountMap[row.id] ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="openGrant(row)">授权</el-button>
          </template>
        </el-table-column>
      </el-table>
    </ProTable>

    <FormDrawer v-model="dialog" :title="form.id ? '编辑角色' : '新增角色'" :width="440" submit-text="保存" @submit="onSave">
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色编码" required><el-input v-model="form.roleCode" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="角色名称" required><el-input v-model="form.roleName" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
    </FormDrawer>

    <FormDrawer v-model="grantDialog" :title="`菜单授权 · ${grantRole?.roleName}`" :width="480" submit-text="保存授权" @submit="onGrant">
      <el-tree ref="menuTreeRef" :data="menuTree" show-checkbox node-key="id"
               :props="{ label: 'menuName' }" default-expand-all />
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHead from '../../components/PageHead.vue'
import ProTable from '../../components/ProTable.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import { getRoles, saveRole, getRoleMenus, grantRoleMenus, getMenuTree } from '../../api/system'

const list = ref([])
const loading = ref(false)
const menuCountMap = ref({})
const dialog = ref(false)
const form = ref({})
const grantDialog = ref(false)
const grantRole = ref(null)
const menuTree = ref([])
const menuTreeRef = ref()

async function load() {
  loading.value = true
  try {
    list.value = await getRoles()
    menuCountMap.value = {}
    for (const r of list.value) {
      menuCountMap.value[r.id] = (await getRoleMenus(r.id)).length
    }
  } finally { loading.value = false }
}

function openEdit(row) {
  form.value = row ? { ...row, id: Number(row.id) } : { roleCode: '', roleName: '', remark: '' }
  dialog.value = true
}
async function onSave() {
  await saveRole(form.value)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}

async function openGrant(row) {
  grantRole.value = row
  grantDialog.value = true
  const checked = (await getRoleMenus(row.id)).map(String)
  // 等 tree 渲染后回显勾选
  setTimeout(() => menuTreeRef.value?.setCheckedKeys(checked), 50)
}

async function onGrant() {
  const ids = [
    ...menuTreeRef.value.getCheckedKeys(),
    ...menuTreeRef.value.getHalfCheckedKeys()
  ].map(Number)
  await grantRoleMenus(grantRole.value.id, ids)
  ElMessage.success('授权已保存')
  grantDialog.value = false
  load()
}

onMounted(async () => {
  load()
  const flat = await getMenuTree()
  // 组装树
  const map = new Map(flat.map(m => [String(m.id), { ...m, children: [] }]))
  const roots = []
  for (const m of map.values()) {
    const pid = String(m.parentId ?? '0')
    if (pid !== '0' && map.has(pid)) map.get(pid).children.push(m)
    else roots.push(m)
  }
  menuTree.value = roots
})
</script>
