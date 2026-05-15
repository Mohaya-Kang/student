<template>
  <div class="layout-inner">
    <header class="page-head">
      <nav class="breadcrumb">
        <template v-if="isStaff">
          <RouterLink to="/students">学生列表</RouterLink>
          <span aria-hidden="true"> / </span>
          <RouterLink to="/data">体测数据</RouterLink>
          <span aria-hidden="true"> / </span>
        </template>
        <template v-else>
          <RouterLink :to="`/students/${pathSeg(studentNoRaw)}/workspace`">健康工作台</RouterLink>
          <span aria-hidden="true"> / </span>
        </template>
        <span>体测记录</span>
      </nav>
      <h1 class="page-head__title">体测记录 · 学号 {{ studentNoDisplay }}</h1>
      <p class="page-head__desc">按体测业务日期倒序；与画像、雷达、预测使用的「最近一条」一致为列表首条。</p>
      <div class="page-head__actions">
        <RouterLink class="btn btn-primary" :to="`/students/${pathSeg(studentNoRaw)}/workspace`">
          进入健康工作台
        </RouterLink>
      </div>
    </header>

    <p v-if="hint" :class="hintLineClass">{{ hint }}</p>
    <div v-if="loading" class="muted">加载中…</div>
    <ul v-else class="timeline">
      <li v-for="r in records" :key="r.id" class="timeline__item card">
        <div class="timeline__date">
          <strong>{{ r.measureDate }}</strong>
          <span v-if="r.sourceBatch" class="muted small">批次 {{ r.sourceBatch }}</span>
        </div>
        <dl class="grid-dl">
          <div><dt>BMI</dt><dd>{{ fmt(r.bmi) }}</dd></div>
          <div><dt>身高 / 体重</dt><dd>{{ fmt(r.heightCm) }} cm / {{ fmt(r.weightKg) }} kg</dd></div>
          <div><dt>肺活量</dt><dd>{{ r.vitalCapacityMl ?? '—' }} ml</dd></div>
          <div><dt>1000 米</dt><dd>{{ r.run1000mRaw || (r.run1000mSeconds != null ? r.run1000mSeconds + ' s' : '—') }}</dd></div>
          <div><dt>柔韧力量分</dt><dd>{{ fmt(r.flexStrengthScore) }}</dd></div>
          <div><dt>速度灵巧</dt><dd>{{ r.speedAgilityScore ?? '—' }}</dd></div>
        </dl>
      </li>
    </ul>
    <p v-if="!loading && !records.length" class="muted empty">该学生尚无体测记录。</p>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getStudentHealthRecordsByStudentNo } from '@/api/healthApi'

const route = useRoute()

function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

const studentNoRaw = computed(() => {
  const p = route.params.studentNo
  return p != null && p !== '' ? String(p) : ''
})

const studentNoDisplay = computed(() => studentNoRaw.value || '—')

const isStaff = computed(() => {
  const r = localStorage.getItem('user_role')
  return r === 'ADMIN' || r === 'COUNSELOR'
})

const records = ref([])
const loading = ref(false)
const hint = ref('')

const hintLineClass = computed(() => {
  if (!hint.value) return 'muted status-line'
  if (/失败|错误/.test(hint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--info'
})

function fmt(v) {
  if (v == null || v === '') return '—'
  return typeof v === 'number' ? (Number.isInteger(v) ? String(v) : v.toFixed(2)) : v
}

async function load() {
  const no = studentNoRaw.value.trim()
  if (!no) {
    hint.value = '无效的学号'
    records.value = []
    return
  }
  loading.value = true
  hint.value = ''
  try {
    const res = await getStudentHealthRecordsByStudentNo(no)
    records.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    records.value = []
    hint.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

watch(studentNoRaw, load, { immediate: true })
</script>

<style scoped>
.page-head {
  margin-bottom: 0.25rem;
}
.page-head__actions {
  margin-top: 0.75rem;
  margin-bottom: 1.25rem;
}
.breadcrumb {
  font-size: 0.8125rem;
  color: var(--color-muted);
  margin-bottom: 0.35rem;
}
.breadcrumb a {
  color: var(--color-primary-dark);
  font-weight: 600;
  text-decoration: none;
}
.breadcrumb a:hover {
  text-decoration: underline;
}
.page-head__title {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.page-head__desc {
  margin: 0.4rem 0 0;
  font-size: 0.875rem;
  color: var(--color-muted);
  max-width: 44rem;
}
.timeline {
  list-style: none;
  padding: 0;
  margin: 0.5rem 0 0;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}
.timeline__item {
  margin-bottom: 0;
}
.timeline__date {
  display: flex;
  align-items: baseline;
  gap: 0.75rem;
  margin-bottom: 0.65rem;
  padding-bottom: 0.5rem;
  border-bottom: 1px solid var(--color-border);
}
.small {
  font-size: 0.75rem;
}
.grid-dl {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(11rem, 1fr));
  gap: 0.5rem 1rem;
  margin: 0;
}
.grid-dl dt {
  font-size: 0.72rem;
  color: var(--color-muted);
  font-weight: 600;
  margin: 0 0 0.15rem;
}
.grid-dl dd {
  margin: 0;
  font-size: 0.875rem;
  color: var(--color-text);
}
.empty {
  margin-top: 1rem;
}
</style>
