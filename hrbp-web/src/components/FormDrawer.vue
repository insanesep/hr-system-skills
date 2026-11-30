<template>
  <el-drawer v-model="visible" :title="title" :size="width" :close-on-click-modal="false" class="form-drawer">
    <div class="drawer-body">
      <slot />
    </div>
    <template #footer>
      <slot name="footer">
        <el-button @click="onCancel">取消</el-button>
        <el-button type="primary" :loading="loading" :disabled="disabled" @click="$emit('submit')">{{ submitText }}</el-button>
      </slot>
    </template>
  </el-drawer>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  title: String,
  width: { type: [String, Number], default: 520 },
  submitText: { type: String, default: '确定' },
  loading: Boolean,
  disabled: Boolean
})
const emit = defineEmits(['update:modelValue', 'cancel', 'submit'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v)
})

function onCancel() {
  visible.value = false
  emit('cancel')
}
</script>

<style scoped>
.form-drawer :deep(.el-drawer__body) {
  padding: 0;
  display: flex;
  flex-direction: column;
}
.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}
.form-drawer :deep(.el-drawer__footer) {
  border-top: 1px solid var(--p-line);
  padding: 14px 24px;
  background: #fafbfd;
}
</style>
