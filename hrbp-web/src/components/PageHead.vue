<template>
  <div class="page-head-wrap">
    <div class="p-page-head">
      <div class="head-left">
        <span class="p-title-icon">{{ icon }}</span>
        <div>
          <h1 class="head-title">{{ title }}</h1>
          <p class="p-page-sub">{{ sub }}</p>
        </div>
      </div>
      <div class="head-actions">
        <slot name="actions" />
      </div>
    </div>
    <!-- 业务流程链：标明本页在全链路中的位置，可点击串联 -->
    <div v-if="steps?.length" class="flow-steps">
      <template v-for="(s, i) in steps" :key="s.label">
        <div class="step" :class="{ 'is-active': s.active, 'is-link': s.path && !s.active }"
             @click="s.path && !s.active && $router.push(s.path)">
          <span class="idx">{{ i + 1 }}</span>
          <span class="lbl">{{ s.label }}</span>
        </div>
        <span v-if="i < steps.length - 1" class="sep">→</span>
      </template>
      <span v-if="stepsNote" class="note">{{ stepsNote }}</span>
    </div>
  </div>
</template>

<script setup>
defineProps({
  icon: { type: String, default: '页' },
  title: String,
  sub: String,
  steps: Array,
  stepsNote: String
})
</script>

<style scoped>
.page-head-wrap { margin-bottom: 14px; }
.head-left { display: flex; align-items: flex-start; gap: 10px; }
.head-title { margin: 0; font-size: 20px; line-height: 1.5; }
.head-actions { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.flow-steps {
  display: flex; align-items: center; gap: 6px; flex-wrap: wrap;
  margin-top: 12px; padding: 10px 14px;
  background: #fff; border: 1px solid var(--p-line); border-radius: 8px;
  box-shadow: var(--p-shadow);
}
.step {
  display: flex; align-items: center; gap: 6px;
  padding: 3px 10px; border-radius: 6px;
  font-size: 12px; color: var(--p-muted); background: #f6f8fb;
  border: 1px solid transparent;
}
.step .idx {
  width: 16px; height: 16px; border-radius: 50%;
  background: #e5e8ef; color: var(--p-muted);
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 10px; font-weight: 600;
}
.step.is-active {
  background: var(--p-primary-weak); color: #1e40af; font-weight: 600;
  border-color: var(--p-primary-line);
}
.step.is-active .idx { background: var(--p-primary); color: #fff; }
.step.is-link { cursor: pointer; }
.step.is-link:hover { border-color: var(--p-primary-line); color: var(--p-primary); background: var(--p-primary-weak); }
.sep { color: var(--p-subtle); font-size: 11px; }
.note { margin-left: auto; font-size: 12px; color: var(--p-subtle); }
</style>
