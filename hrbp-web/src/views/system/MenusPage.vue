<template>
  <div>
    <PageHead icon="权" title="菜单权限" sub="全量菜单与按钮权限码登记：菜单资源、路由、按钮码分别登记不互相冒充" />
    <ProTable title="菜单与权限码" :loading="loading" @refresh="load">
      <el-table :data="tree" border row-key="id" default-expand-all>
        <el-table-column prop="menuName" label="菜单名称" min-width="180" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="{ M: 'warning', C: 'primary', B: 'info' }[row.menuType]">{{ typeName(row.menuType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由" min-width="200" />
        <el-table-column prop="permCode" label="权限码" min-width="220">
          <template #default="{ row }">
            <code v-if="row.permCode" class="perm-code">{{ row.permCode }}</code>
            <span v-else style="color:#bbb">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="right" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </ProTable>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import PageHead from '../../components/PageHead.vue'
import ProTable from '../../components/ProTable.vue'
import { getMenuTree } from '../../api/system'

const tree = ref([])
const loading = ref(false)

function typeName(t) {
  return { M: '目录', C: '菜单', B: '按钮' }[t]
}

onMounted(async () => {
  loading.value = true
  try {
    const flat = await getMenuTree()
    const map = new Map(flat.map(m => [String(m.id), { ...m, id: String(m.id), children: [] }]))
    const roots = []
    for (const m of map.values()) {
      const pid = String(m.parentId ?? '0')
      if (pid !== '0' && map.has(pid)) map.get(pid).children.push(m)
      else roots.push(m)
    }
    tree.value = roots
  } finally {
    loading.value = false
  }
})

function load() {
  onMounted.call()
}
</script>

<style scoped>
.perm-code { font-size: 12px; color: var(--p-primary); background: var(--p-primary-weak); padding: 1px 6px; border-radius: 4px; }
</style>
