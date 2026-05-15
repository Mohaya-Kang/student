<template>
  <div class="layout-inner reports-layout">
    <header class="reports-head">
      <h1 class="reports-head__title">统计报表</h1>
      <p class="reports-head__lead">按日期、学院、班号筛选汇总，支持导出明细 CSV。</p>
    </header>

    <section class="card reports-filter-card">
      <header class="reports-filter-card__header">
        <h2 class="reports-filter-card__title">筛选</h2>
        <p class="reports-filter-card__hint">
          日期留空表示不限；学院支持关键字；班号为整数。
        </p>
      </header>

      <div class="reports-filter-toolbar">
        <div class="reports-field-grid">
          <label class="reports-field">
            <span class="reports-field__label">起始日</span>
            <input
              v-model="dateFrom"
              type="date"
              class="inp inp--date"
              title="选择年-月-日"
            />
          </label>
          <label class="reports-field">
            <span class="reports-field__label">结束日</span>
            <input
              v-model="dateTo"
              type="date"
              class="inp inp--date"
              title="选择年-月-日"
            />
          </label>
          <label class="reports-field reports-field--grow">
            <span class="reports-field__label">学院关键字</span>
            <input
              v-model="filterCollege"
              type="text"
              class="inp inp--text-wide"
              placeholder="如：计算机"
              maxlength="64"
              autocomplete="off"
            />
          </label>
          <label class="reports-field">
            <span class="reports-field__label">班号</span>
            <input
              v-model="filterClassNo"
              type="text"
              class="inp inp--class-no"
              placeholder="精确整数"
              inputmode="numeric"
              autocomplete="off"
            />
          </label>
        </div>

        <div class="reports-actions">
          <button
            type="button"
            class="btn btn-primary reports-btn"
            :disabled="loading"
            @click="applyFilter"
          >
            应用筛选
          </button>
          <button
            type="button"
            class="btn btn-ghost reports-btn"
            :disabled="loading"
            @click="clearFilter"
          >
            清除筛选
          </button>
          <button
            type="button"
            class="btn btn-ghost reports-btn reports-btn--export"
            :disabled="exporting"
            @click="exportCsv"
          >
            {{ exporting ? '导出中…' : '导出明细 CSV' }}
          </button>
        </div>

        <div class="reports-presets" role="group" aria-label="快捷日期">
          <span class="reports-presets__label">快捷</span>
          <button type="button" class="reports-chip" @click="presetRecent(90)">近 90 天</button>
          <button type="button" class="reports-chip" @click="presetRecent(365)">近一年</button>
          <button type="button" class="reports-chip" @click="presetExampleFall">2024 秋</button>
        </div>
      </div>

      <p v-if="exportHint" :class="exportHintClass">{{ exportHint }}</p>
    </section>

    <p v-if="hint" :class="hintClass">{{ hint }}</p>

    <div v-if="loading" class="reports-loading muted">加载中…</div>
    <template v-else-if="overview">
      <section class="reports-kpi-row">
        <div class="reports-kpi">
          <span class="reports-kpi__label">{{ kpiStudentLabel }}</span>
          <strong class="reports-kpi__value">{{ overview.totalActiveStudents }}</strong>
        </div>
        <div class="reports-kpi">
          <span class="reports-kpi__label">{{ kpiRecordLabel }}</span>
          <strong class="reports-kpi__value">{{ overview.totalHealthRecords }}</strong>
        </div>
      </section>

      <p v-if="activeFilterSummary" class="reports-active-filter muted">{{ activeFilterSummary }}</p>

      <section class="card reports-table-section">
        <header class="reports-table-section__head">
          <h2 class="reports-table-section__title">按班号</h2>
        </header>
        <div class="reports-table-wrap">
          <table class="data-table reports-table">
            <thead>
              <tr>
                <th class="num">班号</th>
                <th class="num">学生数</th>
                <th class="num">体测条数</th>
                <th>最近体测日</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in overview.byClass" :key="'c-' + idx">
                <td class="num">{{ r.classNo ?? '—' }}</td>
                <td class="num">{{ r.studentCount }}</td>
                <td class="num">{{ r.healthRecordCount }}</td>
                <td>{{ fmtDate(r.lastMeasureDate) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="!overview.byClass?.length" class="muted reports-empty">暂无按班聚合数据。</p>
      </section>

      <section class="card reports-table-section">
        <header class="reports-table-section__head">
          <h2 class="reports-table-section__title">按学院</h2>
        </header>
        <div class="reports-table-wrap">
          <table class="data-table reports-table">
            <thead>
              <tr>
                <th>学院</th>
                <th class="num">学生数</th>
                <th class="num">体测条数</th>
                <th>最近体测日</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in overview.byCollege" :key="'g-' + idx">
                <td><strong>{{ r.college }}</strong></td>
                <td class="num">{{ r.studentCount }}</td>
                <td class="num">{{ r.healthRecordCount }}</td>
                <td>{{ fmtDate(r.lastMeasureDate) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="!overview.byCollege?.length" class="muted reports-empty">暂无学院字段数据。</p>
      </section>

      <div class="reports-tail">
        <RouterLink to="/students" class="btn btn-ghost reports-tail__link">学生与班级</RouterLink>
        <RouterLink to="/data" class="btn btn-ghost reports-tail__link">体测数据</RouterLink>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getReportOverview, buildReportExportDetailCsvUrl } from '@/api/healthApi'

const overview = ref(null)
const loading = ref(true)
const hint = ref('')
const dateFrom = ref('')
const dateTo = ref('')
const filterCollege = ref('')
const filterClassNo = ref('')
const exporting = ref(false)
const exportHint = ref('')

const hintClass = computed(() => {
  if (!hint.value) return 'muted status-line'
  if (/失败|错误/.test(hint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--info'
})

const exportHintClass = computed(() => {
  if (!exportHint.value) return 'muted status-line'
  if (/失败|错误|403|401/.test(exportHint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--ok'
})

const kpiStudentLabel = computed(() => {
  const o = overview.value
  if (!o) return ''
  if (o.dateFilterActive) return '本期参测人数'
  if (o.orgFilterActive) return '在册人数（筛选）'
  return '在册人数'
})

const kpiRecordLabel = computed(() => {
  const o = overview.value
  if (!o) return ''
  if (o.dateFilterActive) return '本期体测条数'
  if (o.orgFilterActive) return '体测条数（全期）'
  return '体测条数（全期）'
})

const activeFilterSummary = computed(() => {
  const o = overview.value
  if (!o) return ''
  const parts = []
  if (o.dateFilterActive) {
    parts.push(`日期 ${o.rangeFrom || '—'}～${o.rangeTo || '—'}`)
  }
  if (o.orgFilterActive) {
    const bits = []
    if (o.filterCollege) bits.push(`学院「${o.filterCollege}」`)
    if (o.filterClassNo != null) bits.push(`班号 ${o.filterClassNo}`)
    if (bits.length) parts.push(bits.join(' '))
  }
  return parts.length ? `当前：${parts.join(' · ')}` : ''
})

function fmtDate(d) {
  if (d == null || d === '') return '—'
  return String(d)
}

function queryParams() {
  const p = {}
  if (dateFrom.value) p.from = dateFrom.value
  if (dateTo.value) p.to = dateTo.value
  const col = String(filterCollege.value || '').trim()
  if (col) p.college = col
  const cn = String(filterClassNo.value || '').trim()
  if (cn && /^\d+$/.test(cn)) p.classNo = parseInt(cn, 10)
  return p
}

function exportQueryClassNo() {
  const cn = String(filterClassNo.value || '').trim()
  if (!cn) return null
  if (!/^\d+$/.test(cn)) return null
  return parseInt(cn, 10)
}

async function loadOverview() {
  loading.value = true
  hint.value = ''
  try {
    const res = await getReportOverview(queryParams())
    overview.value = res.data || null
  } catch (e) {
    overview.value = null
    hint.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  const cn = String(filterClassNo.value || '').trim()
  if (cn && !/^\d+$/.test(cn)) {
    hint.value = '班号须为非负整数，请修正或留空。'
    return
  }
  loadOverview()
}

function clearFilter() {
  dateFrom.value = ''
  dateTo.value = ''
  filterCollege.value = ''
  filterClassNo.value = ''
  loadOverview()
}

function presetRecent(days) {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - days)
  dateTo.value = end.toISOString().slice(0, 10)
  dateFrom.value = start.toISOString().slice(0, 10)
}

function presetExampleFall() {
  dateFrom.value = '2024-09-01'
  dateTo.value = '2024-12-31'
}

async function exportCsv() {
  const cn = String(filterClassNo.value || '').trim()
  if (cn && !/^\d+$/.test(cn)) {
    exportHint.value = '班号须为非负整数，请修正或留空后再导出。'
    return
  }
  exportHint.value = ''
  exporting.value = true
  try {
    const col = String(filterCollege.value || '').trim() || null
    const url = buildReportExportDetailCsvUrl(
      dateFrom.value || null,
      dateTo.value || null,
      col,
      exportQueryClassNo()
    )
    const token = localStorage.getItem('access_token')
    const res = await fetch(url, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    })
    if (!res.ok) {
      let msg = res.statusText || '导出失败'
      try {
        const j = await res.json()
        if (j?.message) msg = j.message
      } catch {
        /* ignore */
      }
      throw new Error(msg)
    }
    const blob = await res.blob()
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = '体测明细.csv'
    a.click()
    URL.revokeObjectURL(a.href)
    exportHint.value = '已开始下载 CSV。'
  } catch (e) {
    exportHint.value = e.message || '导出失败'
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  loadOverview()
})
</script>

<style scoped>
/* 页面整体：更舒展的留白（在 layout-inner 基础上加大纵向节奏） */
.reports-layout {
  padding-top: 1.75rem;
  padding-bottom: 3rem;
  max-width: 1200px;
}

.reports-head {
  margin-bottom: 2.25rem;
}
.reports-head__title {
  margin: 0;
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--color-primary-dark);
}
.reports-head__lead {
  margin: 0.65rem 0 0;
  font-size: 0.9375rem;
  color: var(--color-muted);
  line-height: 1.6;
  max-width: 36rem;
}

/* 筛选卡片：B 端面板感 */
.reports-filter-card {
  margin-bottom: 2rem;
  padding: 1.75rem 1.75rem 1.5rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  background: linear-gradient(180deg, #ffffff 0%, #fafdfd 100%);
}
.reports-filter-card__header {
  margin-bottom: 1.5rem;
  padding-bottom: 1.25rem;
  border-bottom: 1px solid rgba(213, 232, 228, 0.85);
}
.reports-filter-card__title {
  margin: 0;
  font-size: 1.0625rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.reports-filter-card__hint {
  margin: 0.5rem 0 0;
  font-size: 0.8125rem;
  color: var(--color-muted);
  line-height: 1.5;
}

/* 筛选区：尽量单行（宽屏一条工具栏，窄屏自动换行） */
.reports-filter-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 0.75rem;
  row-gap: 0.65rem;
}

.reports-field-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 0.65rem;
  min-width: 0;
  flex: 1 1 auto;
}

.reports-field {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 0.35rem;
  margin: 0;
  min-width: 0;
  flex: 0 0 auto;
}
.reports-field--grow {
  flex: 1 1 10rem;
  min-width: 8rem;
}
.reports-field__label {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--color-text-secondary);
  white-space: nowrap;
  flex-shrink: 0;
}

/*
 * 覆盖全局 .inp { width: 4.5rem }（特异性：input.inp.inp--* 高于单类 .inp）
 */
input.inp.inp--date {
  width: 100%;
  min-width: 0;
  max-width: 100%;
  min-height: 2.35rem;
  padding: 0.35rem 0.5rem;
  font-size: 0.875rem;
  font-variant-numeric: tabular-nums;
}

@media (min-width: 561px) {
  input.inp.inp--date {
    min-width: 9.25rem;
    max-width: 11rem;
  }
}

input.inp.inp--text-wide {
  width: 100%;
  min-width: 0;
  min-height: 2.35rem;
  padding: 0.35rem 0.55rem;
  font-size: 0.875rem;
}

input.inp.inp--class-no {
  width: 100%;
  max-width: 6.5rem;
  min-height: 2.35rem;
  padding: 0.35rem 0.55rem;
  font-size: 0.875rem;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 560px) {
  input.inp.inp--class-no {
    max-width: none;
  }
}

.reports-actions {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 0.4rem 0.5rem;
  flex: 0 0 auto;
}

.reports-btn {
  min-height: 2.4rem;
  padding-left: 0.85rem;
  padding-right: 0.85rem;
  font-size: 0.8125rem;
  font-weight: 600;
  border-radius: var(--radius-control);
}

.reports-btn--export {
  border: 1px solid var(--color-border);
  background: var(--color-surface);
}

@media (max-width: 560px) {
  .reports-actions {
    flex-wrap: wrap;
    width: 100%;
  }
  .reports-btn {
    flex: 1 1 auto;
    min-width: 7rem;
    justify-content: center;
  }
}

.reports-presets {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.35rem 0.45rem;
  flex: 0 0 auto;
}
.reports-presets__label {
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--color-muted);
  margin-right: 0.15rem;
  white-space: nowrap;
}

.reports-chip {
  cursor: pointer;
  border: 1px solid var(--color-border);
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
  font-size: 0.75rem;
  font-weight: 600;
  padding: 0.3rem 0.65rem;
  border-radius: 999px;
  transition:
    background 0.15s ease,
    border-color 0.15s ease,
    box-shadow 0.15s ease;
}
.reports-chip:hover {
  background: #dff2ef;
  border-color: rgba(21, 152, 149, 0.35);
}
.reports-chip:active {
  transform: scale(0.98);
}

.reports-filter-card > .status-line {
  margin-top: 1.25rem;
  margin-bottom: 0;
}

.reports-loading {
  padding: 2rem 0 3rem;
  text-align: center;
  font-size: 0.9rem;
}

/* KPI */
.reports-kpi-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(15rem, 1fr));
  gap: 1.25rem;
  margin-bottom: 1.5rem;
}

.reports-kpi {
  padding: 1.5rem 1.65rem;
  border-radius: var(--radius-card);
  border: 1px solid var(--color-border);
  background: linear-gradient(145deg, #ffffff 0%, #f4faf9 100%);
  box-shadow: var(--shadow-card);
  transition: box-shadow 0.2s ease;
}
.reports-kpi:hover {
  box-shadow: var(--shadow-card-hover);
}
.reports-kpi__label {
  display: block;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--color-muted);
  margin-bottom: 0.5rem;
  line-height: 1.4;
}
.reports-kpi__value {
  font-size: 1.875rem;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--color-primary-dark);
  letter-spacing: -0.02em;
}

.reports-active-filter {
  margin: 0 0 1.75rem;
  padding: 0.65rem 1rem;
  font-size: 0.8125rem;
  line-height: 1.5;
  background: rgba(21, 152, 149, 0.06);
  border: 1px solid rgba(21, 152, 149, 0.15);
  border-radius: var(--radius-control);
}

/* 表格区块 */
.reports-table-section {
  margin-bottom: 2rem;
  padding: 0;
  overflow: hidden;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  background: var(--color-surface);
}
.reports-table-section__head {
  padding: 1.25rem 1.5rem;
  border-bottom: 1px solid var(--color-border);
  background: linear-gradient(180deg, #fafdfd 0%, #ffffff 100%);
}
.reports-table-section__title {
  margin: 0;
  font-size: 1.0625rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}

.reports-table-wrap {
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}

.reports-table {
  min-width: 100%;
  font-size: 0.875rem;
}
.reports-table thead th {
  padding: 0.85rem 1.25rem;
  font-size: 0.8125rem;
  letter-spacing: 0.02em;
  white-space: nowrap;
}
.reports-table tbody td {
  padding: 0.8rem 1.25rem;
  border-bottom: 1px solid rgba(213, 232, 228, 0.65);
}
.reports-table tbody tr:last-child td {
  border-bottom: none;
}
.reports-table tbody tr:hover {
  background: rgba(21, 152, 149, 0.045);
}

.reports-empty {
  padding: 1rem 1.5rem 1.5rem;
  margin: 0;
}

.reports-tail {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-top: 0.5rem;
  padding-top: 0.5rem;
}
.reports-tail__link {
  min-height: 2.5rem;
  padding-left: 1.15rem;
  padding-right: 1.15rem;
  font-weight: 600;
  border-radius: var(--radius-control);
}
</style>
