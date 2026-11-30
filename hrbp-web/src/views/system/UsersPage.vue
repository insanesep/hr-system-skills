<template>
  <div>
    <PageHead icon="用" title="用户管理" sub="系统登录账号与角色分配，密码默认 admin123" />

    <QueryForm v-model="query" :fields="fields" @search="load(1)" @reset="load(1)">
      <template #actions>
        <el-button type="primary" @click="openCreate">新增用户</el-button>
      </template>
    </QueryForm>

    <ProTable title="用户列表" :total="total" v-model:page-num="pageNum" v-model:page-size="pageSize" :loading="loading" @refresh="load()" @page-change="load()" @size-change="load(1)">
      <el-table :data="list" border>
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column label="关联员工" width="110">
          <template #default="{ row }">{{ empName(row.empId) }}</template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="150" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="角色" min-width="140">
          <template #default="{ row }">
            <el-tag v-for="r in roleNames(row.id)" :key="r" size="small" effect="plain" style="margin-right:4px">{{ r }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="openAssign(row)">分配角色</el-button>
            <el-button v-if="row.username !== 'admin'" link :type="row.status === 1 ? 'danger' : 'success'" @click="onToggle(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无用户" /></template>
      </el-table>
    </ProTable>

    <FormDrawer v-model="dialog" :title="form.id ? '编辑用户' : '新增用户'" :width="520" submit-text="保存" @submit="onSave">
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户名" required><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="姓名" required><el-input v-model="form.realName" /></el-form-item>
        <el-form-item v-if="!form.id" label="密码"><el-input v-model="form.password" placeholder="默认 admin123" show-password /></el-form-item>
        <el-form-item label="关联员工">
          <el-select v-model="form.empId" filterable clearable style="width:100%">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo}）`" :value="Number(e.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
    </FormDrawer>

    <FormDrawer v-model="assignDialog" :title="`分配角色 · ${assignUser?.realName}`" :width="440" submit-text="保存" @submit="onAssign">
      <el-checkbox-group v-model="assignRoleIds">
        <el-checkbox v-for="r in roles" :key="r.id" :value="Number(r.id)" style="display:block;margin-bottom:8px">
          {{ r.roleName }}（{{ r.roleCode }}）
        </el-checkbox>
      </el-checkbox-group>
    </FormDrawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHead from '../../components/PageHead.vue'
import QueryForm from '../../components/QueryForm.vue'
import ProTable from '../../components/ProTable.vue'
import FormDrawer from '../../components/FormDrawer.vue'
import { getUsers, saveUser, toggleUserStatus, getUserRoles, assignUserRoles, getRoles } from '../../api/system'
import { getAllEmployees } from '../../api/employee'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const query = ref({ keyword: undefined })
const fields = [{ key: 'keyword', label: '关键字', type: 'input', placeholder: '用户名 / 姓名' }]
const dialog = ref(false)
const form = ref({})
const assignDialog = ref(false)
const assignUser = ref(null)
const assignRoleIds = ref([])
const roles = ref([])
const employees = ref([])
const userRolesMap = ref({})

function empName(empId) {
  const e = employees.value.find(x => Number(x.id) === Number(empId))
  return e ? e.empName : '—'
}
function roleNames(userId) {
  const ids = userRolesMap.value[userId] || []
  return ids.map(id => roles.value.find(r => Number(r.id) === id)?.roleName).filter(Boolean)
}

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const d = await getUsers({ keyword: query.value.keyword || undefined, pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = d.list
    total.value = d.total
    userRolesMap.value = {}
    for (const u of d.list) {
      userRolesMap.value[u.id] = await getUserRoles(u.id).then(ids => ids.map(Number))
    }
  } finally { loading.value = false }
}

function openCreate() {
  form.value = { username: '', realName: '', password: '', empId: null, email: '', phone: '' }
  dialog.value = true
}
function openEdit(row) {
  form.value = { ...row, id: Number(row.id) }
  dialog.value = true
}
async function onSave() {
  await saveUser(form.value)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}
async function onToggle(row) {
  await toggleUserStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('已' + (row.status === 1 ? '停用' : '启用'))
  load()
}
async function openAssign(row) {
  assignUser.value = row
  assignRoleIds.value = await getUserRoles(row.id).then(ids => ids.map(Number))
  assignDialog.value = true
}
async function onAssign() {
  await assignUserRoles(assignUser.value.id, assignRoleIds.value)
  ElMessage.success('角色已分配')
  assignDialog.value = false
  load()
}

onMounted(async () => {
  load()
  roles.value = await getRoles()
  employees.value = await getAllEmployees()
})
</script>
