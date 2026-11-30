<template>
  <div v-loading="loading">
    <template v-if="detail">
      <!-- 页头：返回列表 + 标题 + 在职状态 -->
      <div class="detail-head">
        <el-button link type="primary" :icon="Back" @click="$router.push('/hr/employee/list')">返回列表</el-button>
        <div class="head-main">
          <span class="p-title-icon">档</span>
          <h1 class="head-title">员工明细</h1>
          <el-tag :type="detail.info.empStatus === '在职' ? 'success' : 'info'">{{ detail.info.empStatus }}</el-tag>
        </div>
      </div>

      <!-- 概览卡 -->
      <div class="overview-card">
        <span class="ov-avatar">{{ detail.info.empName?.slice(0, 1) }}</span>
        <div class="ov-main">
          <div class="ov-name">{{ detail.info.empName }}<span class="ov-no">{{ detail.info.empNo }}</span></div>
          <div class="ov-meta">
            <span>{{ detail.info.deptName || '—' }}</span>
            <span class="sep">·</span><span>{{ detail.info.positionName || '—' }}</span>
            <span class="sep">·</span><span>入职 {{ detail.info.hireDate }}</span>
          </div>
        </div>
      </div>

      <!-- 页签区 -->
      <el-card shadow="never">
        <el-tabs v-model="tab">
          <!-- 基本信息 -->
          <el-tab-pane label="基本信息" name="base">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="姓名">{{ detail.info.empName }}</el-descriptions-item>
              <el-descriptions-item label="工号">{{ detail.info.empNo }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ detail.info.gender || '—' }}</el-descriptions-item>
              <el-descriptions-item label="出生日期">{{ detail.info.birthDate || '—' }}</el-descriptions-item>
              <el-descriptions-item label="手机号码">{{ detail.info.phone || '—' }}</el-descriptions-item>
              <el-descriptions-item label="电子邮箱">{{ detail.info.email || '—' }}</el-descriptions-item>
              <el-descriptions-item label="身份证号码">{{ detail.info.idCard || '—' }}</el-descriptions-item>
              <el-descriptions-item label="入职日期">{{ detail.info.hireDate }}</el-descriptions-item>
              <el-descriptions-item label="转正日期">{{ detail.info.regularDate || '—' }}</el-descriptions-item>
              <el-descriptions-item label="在职状态">
                <el-tag size="small" :type="detail.info.empStatus === '在职' ? 'success' : 'info'">{{ detail.info.empStatus }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="所属部门">{{ detail.info.deptName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="岗位">{{ detail.info.positionName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="直属上级">{{ detail.info.directLeaderName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="工作地点">{{ detail.info.workLocation || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <!-- 任职记录 -->
          <el-tab-pane :label="`任职记录（${detail.jobRecords.length}）`" name="job">
            <el-table :data="detail.jobRecords" border size="small">
              <el-table-column prop="deptName" label="部门" min-width="120" />
              <el-table-column prop="positionName" label="岗位" min-width="150" />
              <el-table-column prop="recordType" label="任职类型" width="100" />
              <el-table-column prop="startDate" label="生效日期" width="110" />
              <el-table-column label="结束日期" width="140">
                <template #default="{ row }">
                  <span v-if="row.isCurrent" class="current-tag">当前</span>
                  <span v-else>{{ row.endDate || '—' }}</span>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!detail.jobRecords.length" description="暂无任职记录" :image-size="60" />
          </el-tab-pane>

          <!-- 绩效 -->
          <el-tab-pane :label="`绩效（${detail.perfRecords.length}）`" name="perf">
            <el-table :data="detail.perfRecords" border size="small">
              <el-table-column prop="periodName" label="考核周期" width="130" />
              <el-table-column label="考核等级" width="90">
                <template #default="{ row }">
                  <el-tag size="small" :type="{ S: 'danger', A: 'warning', B: 'primary', C: 'info', D: 'info' }[row.grade] || 'info'">{{ row.grade }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="score" label="得分" width="90" align="right" />
              <el-table-column prop="evaluator" label="评定人" width="110" />
              <el-table-column prop="evalDate" label="评定日期" min-width="110" />
            </el-table>
            <el-empty v-if="!detail.perfRecords.length" description="暂无绩效记录" :image-size="60" />
          </el-tab-pane>

          <!-- 合同信息 -->
          <el-tab-pane :label="`合同信息（${detail.contracts.length}）`" name="contract">
            <el-table :data="detail.contracts" border size="small">
              <el-table-column prop="contractNo" label="合同编号" min-width="170" />
              <el-table-column prop="contractType" label="合同类型" width="110" />
              <el-table-column label="签订日期" width="110">
                <template #default="{ row }">{{ row.signDate || '—' }}</template>
              </el-table-column>
              <el-table-column prop="startDate" label="生效日期" width="110" />
              <el-table-column label="到期日期" width="110">
                <template #default="{ row }">{{ row.endDate || '无固定' }}</template>
              </el-table-column>
              <el-table-column label="合同状态" width="100">
                <template #default="{ row }">
                  <el-tag size="small" :type="{ 生效中: 'success', 待签订: 'warning', 待生效: 'primary', 已续签: 'primary', 已到期: 'info', 已解除: 'danger' }[row.status]">{{ row.status }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!detail.contracts.length" description="暂无合同记录" :image-size="60" />
          </el-tab-pane>

          <!-- 附件资料 -->
          <el-tab-pane :label="`附件资料（${attachments.length}）`" name="attach">
            <div style="margin-bottom:12px;display:flex;justify-content:space-between;align-items:center">
              <span style="color:var(--p-muted);font-size:12px">附件仅支持在线预览，不提供下载与外链</span>
              <el-upload :show-file-list="false" :auto-upload="false" @change="onUpload">
                <el-button type="primary" size="small">上传附件</el-button>
              </el-upload>
            </div>
            <el-table :data="attachments" border size="small">
              <el-table-column prop="fileName" label="附件名称" min-width="200" />
              <el-table-column prop="fileType" label="附件类型" width="100" />
              <el-table-column label="文件大小" width="100" align="right">
                <template #default="{ row }">{{ fmtSize(row.fileSize) }}</template>
              </el-table-column>
              <el-table-column prop="uploader" label="上传人" width="100" />
              <el-table-column label="上传日期" width="110">
                <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="140">
                <template #default="{ row }">
                  <el-button link type="primary" @click="onPreview(row)">预览</el-button>
                  <el-popconfirm title="确认删除该附件？" @confirm="onDelete(row)">
                    <template #reference><el-button link type="danger">删除</el-button></template>
                  </el-popconfirm>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!attachments.length" description="暂无附件" :image-size="60" />

            <!-- 附件预览区 -->
            <div v-if="preview" class="preview-area">
              <div class="preview-head">
                <span>正在预览：{{ preview.fileName }}</span>
                <el-button link type="primary" @click="preview = null">收起预览</el-button>
              </div>
              <div class="preview-body">
                <img v-if="isImage(preview.fileExt)" :src="previewUrl(preview.id)" style="max-width:100%;border-radius:8px" />
                <iframe v-else-if="preview.fileExt === 'pdf'" :src="previewUrl(preview.id)" style="width:100%;height:480px;border:0" />
                <template v-else>
                  <el-icon :size="40" color="#9aa3b2"><Document /></el-icon>
                  <p>{{ preview.fileName }}</p>
                  <p class="preview-hint">该类型暂不支持内嵌预览</p>
                </template>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Back, Document } from '@element-plus/icons-vue'
import { getEmployeeDetail } from '../../api/employee'
import { getAttachments, uploadAttachment, deleteAttachment, previewUrl } from '../../api/system'

const route = useRoute()
const loading = ref(true)
const detail = ref(null)
const tab = ref('base')
const preview = ref(null)
const attachments = ref([])

function fmtSize(size) {
  if (!size) return '—'
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB'
  return (size / 1024 / 1024).toFixed(1) + ' MB'
}

function isImage(ext) {
  return ['png', 'jpg', 'jpeg'].includes((ext || '').toLowerCase())
}
function fmtTime(t) {
  return t ? String(t).replace('T', ' ').slice(0, 10) : '—'
}

async function loadAttachments() {
  attachments.value = await getAttachments('员工档案', route.params.id)
}

async function onUpload(file) {
  await uploadAttachment('员工档案', route.params.id, '其他', file.raw)
  ElMessage.success('上传成功')
  loadAttachments()
}




function onPreview(row) {
  preview.value = row
}

async function onDelete(row) {
  await deleteAttachment(row.id)
  ElMessage.success('已删除')
  preview.value = null
  loadAttachments()
}


onMounted(async () => {
  try {
    detail.value = await getEmployeeDetail(route.params.id)
    await loadAttachments()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.detail-head { display: flex; align-items: center; gap: 16px; margin-bottom: 14px; }
.head-main { display: flex; align-items: center; gap: 10px; }
.head-title { margin: 0; font-size: 20px; }
.p-title-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 30px; height: 30px; border-radius: 8px; background: var(--p-primary); color: #fff; font-size: 14px;
}
.overview-card {
  display: flex; align-items: center; gap: 14px;
  padding: 16px 18px; margin-bottom: 14px;
  background: #fff; border: 1px solid var(--p-line); border-radius: var(--p-radius);
  box-shadow: var(--p-shadow);
}
.ov-avatar {
  width: 48px; height: 48px; border-radius: 50%; background: #dbeafe; color: #1e40af;
  display: inline-flex; align-items: center; justify-content: center; font-size: 20px; font-weight: 600; flex: none;
}
.ov-name { font-size: 17px; font-weight: 600; }
.ov-no { font-size: 12px; color: var(--p-subtle); margin-left: 8px; font-weight: 400; }
.ov-meta { margin-top: 4px; font-size: 13px; color: var(--p-muted); }
.ov-meta .sep { margin: 0 8px; color: var(--p-subtle); }
.current-tag {
  display: inline-flex; padding: 1px 8px; border-radius: 999px; font-size: 12px;
  background: var(--p-success-weak); color: var(--p-success); border: 1px solid #c8ead4;
}
.preview-area { margin-top: 14px; border: 1px solid var(--p-line); border-radius: 8px; overflow: hidden; }
.preview-head {
  display: flex; justify-content: space-between; align-items: center;
  padding: 10px 14px; background: #f8fafc; border-bottom: 1px solid var(--p-line);
  font-size: 13px; font-weight: 500;
}
.preview-body { padding: 32px; text-align: center; color: var(--p-muted); }
.preview-body p { margin: 8px 0 0; }
.preview-hint { font-size: 12px; color: var(--p-subtle); }
</style>
