<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">预测与任务</h1>
      <p class="page-head__desc">
        查看某学生<strong>已写入数据库</strong>的预测记录（体质、半年趋势等）。补全操作会为「缺体质预测」的近期体测逐条跑预测并落库，与健康工作台内按钮一致。
      </p>
    </header>

    <section class="card">
      <header class="card-header">
        <h2>选择学生</h2>
      </header>
      <div class="toolbar">
        <label class="field-label-inline">
          <span class="field-label-text">学号</span>
          <input v-model.trim="studentNoInput" type="text" class="inp inp--student-no" placeholder="如 202101001" />
        </label>
        <button type="button" class="btn btn-primary" :disabled="loading" @click="loadHistory">加载流水</button>
        <button type="button" class="btn btn-ghost" :disabled="backfilling || !canAct" @click="runBackfill">
          {{ backfilling ? '补全中…' : '补全缺失体质预测' }}
        </button>
        <RouterLink
          v-if="canAct && activeStudentNo"
          class="btn btn-ghost"
          :to="`/students/${pathSeg(activeStudentNo)}/workspace`"
        >
          打开健康工作台
        </RouterLink>
      </div>
      <p v-if="hint" :class="hintClass">{{ hint }}</p>
    </section>

    <section v-if="rows.length" class="card">
      <header class="card-header">
        <h2>预测流水（最近 {{ rows.length }} 条）</h2>
        <p class="section-sub">按生成时间从新到旧；「体质预测」对应首页柱状图数据来源之一。</p>
      </header>
      <div class="table-scroll">
        <table class="data-table compact">
          <thead>
            <tr>
              <th>生成时间</th>
              <th>类型</th>
              <th>体测日</th>
              <th>模型</th>
              <th>预测标签</th>
              <th class="num">指数</th>
              <th>状态</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in rows" :key="r.id">
              <td>{{ fmtTime(r.createdAt) }}</td>
              <td>{{ r.taskType }}</td>
              <td>{{ r.measureDate || '—' }}</td>
              <td class="mono">{{ r.modelName }}</td>
              <td>{{ r.predictedLabel || '—' }}</td>
              <td class="num">{{ fmtScore(r.predictedScore) }}</td>
              <td>{{ statusText(r.status) }}</td>
              <td class="err-cell">{{ r.errorMessage || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    <p v-else-if="canAct && !loading" class="muted tail-hint">
      该学生暂无预测记录。可在「健康工作台」执行「预测最新体测」或在本页使用「补全缺失体质预测」。
    </p>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  listPredictionHistory,
  backfillRecentPredictions,
  getStudentProfileByStudentNo,
} from '@/api/healthApi'

const route = useRoute()
const router = useRouter()

function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

const studentNoInput = ref('')
/** 最近一次成功解析到的内部主键 */
const resolvedStudentId = ref(null)
/** 用于工作台链接的学号（与后端返回一致） */
const activeStudentNo = ref('')

const rows = ref([])
const loading = ref(false)
const backfilling = ref(false)
const hint = ref('')

const numericStudentId = computed(() => {
  const id = resolvedStudentId.value
  return id != null && Number.isFinite(Number(id)) && Number(id) >= 1 ? Number(id) : null
})

const canAct = computed(() => numericStudentId.value != null)

const hintClass = computed(() => {
  if (!hint.value) return 'muted status-line'
  if (/失败|错误|无法/.test(hint.value)) return 'muted status-line status-line--warn'
  if (/已|成功|完成/.test(hint.value)) return 'muted status-line status-line--ok'
  return 'muted status-line status-line--info'
})

function fmtTime(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? String(iso) : d.toLocaleString('zh-CN', { hour12: false })
}

function fmtScore(v) {
  if (v == null || v === '') return '—'
  return typeof v === 'number' ? v.toFixed(4) : Number(v).toFixed(4)
}

function statusText(s) {
  if (s === 1) return '成功'
  if (s == null) return '—'
  return '失败'
}

function syncQueryToInput() {
  const q = route.query.studentNo
  if (q != null && q !== '') {
    studentNoInput.value = String(q)
  }
}

async function resolveStudentFromInput() {
  const no = studentNoInput.value.trim()
  if (!no) {
    resolvedStudentId.value = null
    activeStudentNo.value = ''
    return null
  }
  try {
    const res = await getStudentProfileByStudentNo(no)
    const d = res.data
    resolvedStudentId.value = d.studentId != null ? Number(d.studentId) : null
    activeStudentNo.value = d.studentNo || no
    return resolvedStudentId.value
  } catch {
    resolvedStudentId.value = null
    activeStudentNo.value = ''
    return null
  }
}

async function fetchRowsOnly() {
  const id = numericStudentId.value
  if (id == null) {
    rows.value = []
    return
  }
  loading.value = true
  rows.value = []
  try {
    const res = await listPredictionHistory(id, 80)
    rows.value = Array.isArray(res.data) ? res.data : []
    hint.value = `已加载 ${rows.value.length} 条记录。`
  } catch (e) {
    rows.value = []
    hint.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

watch(
  () => [route.name, route.query.studentNo],
  async () => {
    if (route.name !== 'prediction-tasks') return
    syncQueryToInput()
    await resolveStudentFromInput()
    const id = numericStudentId.value
    if (id == null) {
      rows.value = []
      hint.value = ''
      return
    }
    await fetchRowsOnly()
  },
  { immediate: true }
)

async function loadHistory() {
  hint.value = ''
  const no = studentNoInput.value.trim()
  if (!no) {
    hint.value = '请填写学号。'
    rows.value = []
    resolvedStudentId.value = null
    activeStudentNo.value = ''
    return
  }
  const prev = String(route.query.studentNo || '')
  if (prev !== no) {
    await router.replace({ path: '/predictions', query: { studentNo: no } })
    return
  }
  await resolveStudentFromInput()
  if (numericStudentId.value == null) {
    rows.value = []
    hint.value = '未找到该学号，请核对后重试。'
    return
  }
  await fetchRowsOnly()
}

async function runBackfill() {
  const id = numericStudentId.value
  if (id == null) return
  backfilling.value = true
  hint.value = ''
  try {
    const res = await backfillRecentPredictions(id, 12)
    const list = Array.isArray(res.data) ? res.data : []
    hint.value =
      list.length > 0
        ? `补全完成，新写入 ${list.length} 条体质预测。已刷新下方流水。`
        : '近期体测均已存在体质预测，无需补全。'
    await fetchRowsOnly()
  } catch (e) {
    hint.value = e.message || '补全失败'
  } finally {
    backfilling.value = false
  }
}
</script>

<style scoped>
.page-head__title {
  margin: 0;
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.page-head__desc {
  margin: 0.45rem 0 0;
  font-size: 0.875rem;
  color: var(--color-muted);
  max-width: 46rem;
  line-height: 1.55;
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem 0.75rem;
  align-items: flex-end;
}
.inp--student-no {
  min-width: 11rem;
  max-width: 100%;
}
.table-scroll {
  overflow-x: auto;
}
.compact {
  font-size: 0.8125rem;
}
.mono {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 0.75rem;
}
.err-cell {
  max-width: 14rem;
  word-break: break-word;
  color: #546e7a;
}
.tail-hint {
  margin: 0.75rem 0 0;
  font-size: 0.875rem;
}
</style>
