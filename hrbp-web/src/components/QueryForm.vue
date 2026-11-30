<template>
  <div class="query-form">
    <el-form :model="model" inline @submit.prevent>
      <el-form-item v-for="f in fields" :key="f.key" :label="f.label">
        <el-input v-if="f.type === 'input'" v-model="model[f.key]" :placeholder="f.placeholder || '请输入'"
                  clearable :style="{ width: f.width || '180px' }" @keyup.enter="onSearch" @clear="onSearch" />
        <el-select v-else-if="f.type === 'select'" v-model="model[f.key]" :placeholder="f.placeholder || '请选择'"
                   clearable :style="{ width: f.width || '150px' }" @change="onSearch">
          <el-option v-for="o in f.options" :key="o.value ?? o" :label="o.label ?? o" :value="o.value ?? o" />
        </el-select>
        <el-date-picker v-else-if="f.type === 'date'" v-model="model[f.key]" type="date" value-format="YYYY-MM-DD"
                        :placeholder="f.placeholder || '选择日期'" :style="{ width: f.width || '150px' }" @change="onSearch" />
        <el-date-picker v-else-if="f.type === 'daterange'" v-model="model[f.key]" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="开始日期" end-placeholder="结束日期" :style="{ width: f.width || '240px' }" @change="onSearch" />
        <el-date-picker v-else-if="f.type === 'month'" v-model="model[f.key]" type="month" value-format="YYYY-MM"
                        :placeholder="f.placeholder || '选择月份'" :style="{ width: f.width || '140px' }" @change="onSearch" />
        <el-date-picker v-else-if="f.type === 'month'" v-model="model[f.key]" type="month" value-format="YYYY-MM"
                        :placeholder="f.placeholder || '选择月份'" :style="{ width: f.width || '140px' }" @change="onSearch" />
        <el-cascader v-else-if="f.type === 'cascader'" v-model="model[f.key]" :options="f.options"
                     :props="f.props || { checkStrictly: true }" :placeholder="f.placeholder || '请选择'" clearable
                     :style="{ width: f.width || '200px' }" @change="onSearch" />
        <el-select v-else-if="f.type === 'employee'" v-model="model[f.key]" :placeholder="f.placeholder || '选择员工'"
                   clearable filterable :style="{ width: f.width || '180px' }" @change="onSearch">
          <el-option v-for="e in employees" :key="e.id" :label="`${e.empName}（${e.empNo}）`" :value="Number(e.id)" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
        <el-button :icon="RefreshLeft" @click="onReset">重置</el-button>
      </el-form-item>
      <el-form-item v-if="$slots.actions" class="actions-item">
        <slot name="actions" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, watch, onMounted, ref } from 'vue'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { getAllEmployees } from '../api/employee'

const props = defineProps({
  fields: { type: Array, required: true },
  modelValue: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['update:modelValue', 'search', 'reset'])

const model = reactive({ ...props.modelValue })
const employees = ref([])

watch(model, v => emit('update:modelValue', { ...v }), { deep: true })

function onSearch() { emit('search', { ...model }) }
function onReset() {
  const cleared = {}
  Object.keys(model).forEach(k => {
    model[k] = Array.isArray(model[k]) ? null : undefined
    cleared[k] = model[k]
  })
  emit('update:modelValue', cleared)
  emit('reset')
  emit('search', { ...cleared })
}

onMounted(async () => {
  if (props.fields.some(f => f.type === 'employee')) {
    employees.value = await getAllEmployees()
  }
})
</script>

<style scoped>
.query-form {
  background: #fff;
  border: 1px solid var(--p-line);
  border-radius: var(--p-radius);
  box-shadow: var(--p-shadow);
  padding: 14px 14px 0;
  margin-bottom: 14px;
}
.query-form :deep(.el-form-item) { margin-bottom: 14px; margin-right: 14px; }
.query-form :deep(.el-form-item__label) { color: var(--p-muted); font-size: 13px; }
.actions-item { margin-left: auto; }
</style>
