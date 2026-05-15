<template>
  <div class="portrait">
    <div class="portrait__identity">
      <div class="avatar" aria-hidden="true">{{ initials }}</div>
      <div class="info">
        <div class="name">{{ profile.name || '—' }}</div>
        <div class="meta">
          <span>学号 {{ profile.studentNo ?? '—' }}</span>
          <span>学院 {{ profile.college ?? '—' }}</span>
          <span>班号 {{ profile.classNo ?? '—' }}</span>
          <span v-if="profile.classLabel">班级 {{ profile.classLabel }}</span>
          <span>{{ genderText }}</span>
        </div>
      </div>
    </div>
    <ul class="metric-grid" aria-label="体测关键指标">
      <li class="metric-card">
        <span class="label">BMI</span>
        <strong>{{ fmt(profile.bmi) }}</strong>
      </li>
      <li class="metric-card">
        <span class="label">肺活量</span>
        <strong>{{ profile.vitalCapacity ?? '—' }} <small>ml</small></strong>
      </li>
      <li class="metric-card">
        <span class="label">1000 米</span>
        <strong>{{ profile.run1000m ?? '—' }}</strong>
      </li>
      <li class="metric-card">
        <span class="label">柔韧 / 力量</span>
        <strong>{{ fmt(profile.flex) }}</strong>
      </li>
      <li class="metric-card">
        <span class="label">速度灵巧</span>
        <strong>{{ profile.speed ?? '—' }}</strong>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  profile: {
    type: Object,
    default: () => ({}),
  },
})

const initials = computed(() => {
  const n = props.profile.name || '?'
  return n.slice(0, 1)
})

const genderText = computed(() => {
  const g = props.profile.gender
  if (g === 1) return '男'
  if (g === 2) return '女'
  return '—'
})

function fmt(v) {
  if (v == null || v === '') return '—'
  return typeof v === 'number' ? v.toFixed(1) : v
}
</script>

<style scoped>
.portrait {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
@media (min-width: 720px) {
  .portrait {
    flex-direction: row;
    align-items: flex-start;
    justify-content: space-between;
  }
}
.portrait__identity {
  display: flex;
  align-items: flex-start;
  gap: 0.85rem;
}
.avatar {
  width: 58px;
  height: 58px;
  border-radius: 14px;
  background: linear-gradient(145deg, #1a5f7a, #57c5b6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.35rem;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(26, 95, 122, 0.3);
}
.info .name {
  font-size: 1.2rem;
  font-weight: 700;
  color: #1a5f7a;
  letter-spacing: -0.02em;
}
.meta {
  font-size: 0.84rem;
  color: #607d8b;
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem 1rem;
  margin-top: 0.25rem;
}
.metric-grid {
  list-style: none;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(7.5rem, 1fr));
  gap: 0.55rem;
  padding: 0;
  margin: 0;
  flex: 1;
  min-width: min(100%, 18rem);
}
.metric-card {
  background: #fafdfd;
  border: 1px solid #d5e8e4;
  border-radius: 10px;
  padding: 0.5rem 0.6rem;
  text-align: center;
}
.metric-card .label {
  display: block;
  font-size: 0.7rem;
  font-weight: 600;
  color: #78909c;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  margin-bottom: 0.2rem;
}
.metric-card strong {
  font-size: 0.95rem;
  color: #1c2b33;
  font-weight: 700;
}
.metric-card small {
  font-size: 0.68rem;
  font-weight: 500;
  color: #78909c;
}
</style>
