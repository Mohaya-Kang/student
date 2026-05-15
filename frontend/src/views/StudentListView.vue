<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">学生与班级</h1>
      <p class="page-head__desc">
        在库学生目录（未删除）。可按班号、学院、姓名或学号关键字筛选；点击「健康工作台」进入体质预测与推荐核心页。
      </p>
    </header>

    <section class="card">
      <header class="card-header">
        <h2>筛选</h2>
      </header>
      <div class="filters">
        <label class="field-label-inline">
          <span class="field-label-text">班号</span>
          <input v-model.number="filters.classNo" type="number" min="1" class="inp" placeholder="如 201" />
        </label>
        <label class="field-label-inline">
          <span class="field-label-text">学院</span>
          <input v-model.trim="filters.college" type="text" class="inp inp--wide" placeholder="关键字" />
        </label>
        <label class="field-label-inline">
          <span class="field-label-text">姓名</span>
          <input v-model.trim="filters.keyword" type="text" class="inp inp--wide" placeholder="关键字" />
        </label>
        <div class="filters__btns">
          <button type="button" class="btn btn-primary" @click="search(0)">查询</button>
          <button type="button" class="btn btn-ghost" @click="reset">重置</button>
        </div>
      </div>
    </section>

    <section class="card">
      <header class="card-header">
        <h2>学生列表</h2>
        <p class="section-sub">共 {{ totalElements }} 人 · 第 {{ page + 1 }} / {{ totalPages || 1 }} 页</p>
      </header>
      <p v-if="hint" :class="hintClass">{{ hint }}</p>
      <div v-if="loading" class="muted">加载中…</div>
      <table v-else class="data-table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>性别</th>
            <th class="num">班号</th>
            <th>班级</th>
            <th>学院</th>
            <th class="num">体测条数</th>
            <th>最近体测</th>
            <th class="actions">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td class="mono">{{ row.studentNo || '—' }}</td>
            <td><strong>{{ row.fullName }}</strong></td>
            <td>{{ genderText(row.gender) }}</td>
            <td class="num">{{ row.classNo ?? '—' }}</td>
            <td>{{ row.classLabel || '—' }}</td>
            <td>{{ row.college || '—' }}</td>
            <td class="num">{{ row.healthRecordCount ?? 0 }}</td>
            <td>{{ row.lastMeasureDate || '—' }}</td>
            <td class="actions">
              <RouterLink
                v-if="row.studentNo"
                class="btn btn-primary btn--sm"
                :to="`/students/${pathSeg(row.studentNo)}/workspace`"
              >
                健康工作台
              </RouterLink>
              <span v-else class="muted btn--sm">无学号</span>
              <RouterLink
                v-if="row.studentNo"
                class="btn btn-ghost btn--sm"
                :to="`/students/${pathSeg(row.studentNo)}/records`"
              >
                体测记录
              </RouterLink>
              <RouterLink
                v-if="row.studentNo"
                class="btn btn-ghost btn--sm"
                :to="{ path: '/predictions', query: { studentNo: row.studentNo } }"
              >
                预测流水
              </RouterLink>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!loading && !rows.length" class="muted empty">暂无数据，请调整筛选或先导入体测。</div>
      <div v-if="totalPages > 1" class="pager">
        <button type="button" class="btn btn-ghost" :disabled="page <= 0" @click="search(page - 1)">上一页</button>
        <button type="button" class="btn btn-ghost" :disabled="page >= totalPages - 1" @click="search(page + 1)">
          下一页
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { listStudents } from '@/api/healthApi'

function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

const filters = reactive({
  classNo: undefined,
  college: '',
  keyword: '',
})
const page = ref(0)
const size = ref(20)
const rows = ref([])
const totalElements = ref(0)
const totalPages = ref(0)
const loading = ref(false)
const hint = ref('')

function genderText(g) {
  if (g === 1) return '男'
  if (g === 2) return '女'
  return '—'
}

const hintClass = computed(() => {
  if (!hint.value) return 'muted status-line'
  if (/失败|错误/.test(hint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--info'
})

async function search(nextPage) {
  page.value = Math.max(0, nextPage)
  loading.value = true
  hint.value = ''
  try {
    const params = {
      page: page.value,
      size: size.value,
    }
    if (Number.isFinite(filters.classNo) && filters.classNo > 0) {
      params.classNo = filters.classNo
    }
    if (filters.college) params.college = filters.college
    if (filters.keyword) params.keyword = filters.keyword
    const res = await listStudents(params)
    const d = res.data || {}
    rows.value = Array.isArray(d.content) ? d.content : []
    totalElements.value = d.totalElements ?? 0
    totalPages.value = d.totalPages ?? 0
  } catch (e) {
    rows.value = []
    hint.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.classNo = undefined
  filters.college = ''
  filters.keyword = ''
  search(0)
}

onMounted(() => search(0))
</script>

<style scoped>
.page-head {
  margin-bottom: 1rem;
}
.page-head__title {
  margin: 0;
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.page-head__desc {
  margin: 0.4rem 0 0;
  font-size: 0.875rem;
  color: var(--color-muted);
  max-width: 48rem;
}
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem 1rem;
  align-items: flex-end;
}
.filters__btns {
  display: flex;
  gap: 0.5rem;
}
.inp--wide {
  min-width: 10rem;
}
.btn--sm {
  padding: 0.35rem 0.65rem;
  font-size: 0.8125rem;
}
.mono {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 0.8125rem;
}
.pager {
  display: flex;
  gap: 0.5rem;
  margin-top: 1rem;
}
.empty {
  margin-top: 0.75rem;
}
</style>
