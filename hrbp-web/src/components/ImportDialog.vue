<template>
  <el-dialog v-model="visible" :title="title" width="520px">
    <div class="tpl-hint">
      <span>模板列：{{ columns }}</span>
      <el-button link type="primary" @click="downloadTpl">下载模板</el-button>
    </div>
    <el-upload drag :show-file-list="false" :auto-upload="false" @change="onFile">
      <el-icon :size="40" color="#9aa3b2"><UploadFilled /></el-icon>
      <div class="upload-text">拖拽文件到此处，或 <em>点击选择</em>（支持 .xlsx / .csv）</div>
    </el-upload>
    <div v-if="file" class="file-line">
      <el-icon><Document /></el-icon> {{ file.name }}
      <el-button link type="danger" @click="file = null">移除</el-button>
    </div>
    <div v-if="report" class="report">
      <div class="report-sum">
        共 {{ report.total }} 条，成功 <b style="color:var(--p-success)">{{ report.success }}</b> 条，
        失败 <b :style="{ color: report.failCount ? '#f56c6c' : 'var(--p-muted)' }">{{ report.failCount }}</b> 条
      </div>
      <el-table v-if="report.failures?.length" :data="report.failures" border size="small" style="margin-top:10px">
        <el-table-column prop="rowNo" label="行号" width="70" />
        <el-table-column prop="reason" label="失败原因" min-width="300" />
      </el-table>
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button type="primary" :disabled="!file" :loading="loading" @click="onSubmit">开始导入</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { UploadFilled, Document } from '@element-plus/icons-vue'
import { importFile } from '../api/ie'

const props = defineProps({
  modelValue: Boolean,
  title: String,
  type: { type: String, required: true },
  columns: String,
  tplHeaders: Array
})
const emit = defineEmits(['update:modelValue', 'done'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v)
})
const file = ref(null)
const report = ref(null)
const loading = ref(false)

function onFile(f) {
  file.value = f.raw
  report.value = null
}

async function onSubmit() {
  loading.value = true
  try {
    report.value = await importFile(props.type, file.value)
    emit('done')
  } finally {
    loading.value = false
  }
}

function downloadTpl() {
  const content = '﻿' + props.tplHeaders.join(',') + '\n'
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'import-template.csv'
  a.click()
}
</script>

<style scoped>
.tpl-hint { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; font-size: 12px; color: var(--p-muted); }
.upload-text { font-size: 13px; color: var(--p-muted); margin-top: 8px; }
.file-line { display: flex; align-items: center; gap: 6px; margin-top: 10px; font-size: 13px; }
.report { margin-top: 12px; }
.report-sum { font-size: 13px; }
</style>
