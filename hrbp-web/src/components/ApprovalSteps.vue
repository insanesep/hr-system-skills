<template>
  <div class="approval-steps">
    <h4 class="title">审批流程</h4>
    <div class="steps">
      <template v-for="(s, i) in steps" :key="s.stepNo">
        <div class="step" :class="stateClass(s.state)">
          <span class="idx">{{ s.stepNo }}</span>
          <span class="name">{{ s.stepName }}</span>
          <span class="state">{{ s.state }}</span>
        </div>
        <span v-if="i < steps.length - 1" class="arrow">→</span>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { getApprovalSteps } from '../api/flow'

const props = defineProps({
  bizType: { type: String, required: true },
  bizId: [String, Number],
  currentStep: { type: Number, default: 0 },
  docStatus: String
})

const steps = ref([])

function stateClass(state) {
  return { 已通过: 'is-done', 审批中: 'is-current', 已驳回: 'is-reject', 待审批: 'is-pending' }[state] || 'is-pending'
}

async function load() {
  if (!props.bizId) { steps.value = []; return }
  steps.value = await getApprovalSteps({ bizType: props.bizType, bizId: props.bizId, currentStep: props.currentStep, docStatus: props.docStatus || '' })
}

watch(() => [props.bizId, props.currentStep, props.docStatus], load)
onMounted(load)
</script>

<style scoped>
.title { margin: 0 0 10px; font-size: 14px; font-weight: 600; }
.steps { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.step {
  display: flex; align-items: center; gap: 6px;
  padding: 6px 12px; border-radius: 8px; font-size: 12px;
  background: #f6f8fb; color: var(--p-muted); border: 1px solid var(--p-line);
}
.step .idx { width: 18px; height: 18px; border-radius: 50%; display: inline-flex; align-items: center; justify-content: center; font-size: 10px; font-weight: 600; background: #e5e8ef; color: var(--p-muted); }
.step .state { font-size: 11px; }
.step.is-done { background: var(--p-success-weak); color: var(--p-success); border-color: #c8ead4; }
.step.is-done .idx { background: var(--p-success); color: #fff; }
.step.is-current { background: var(--p-primary-weak); color: #1e40af; border-color: var(--p-primary-line); font-weight: 600; }
.step.is-current .idx { background: var(--p-primary); color: #fff; }
.step.is-reject { background: var(--p-danger-weak); color: var(--p-danger); border-color: #f5c6c6; }
.step.is-reject .idx { background: var(--p-danger); color: #fff; }
.arrow { color: var(--p-subtle); font-size: 11px; }
</style>
