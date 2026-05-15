<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">系统与用户</h1>
    </header>

    <section class="card">
      <header class="card-header">
        <h2>当前账号</h2>
      </header>
      <p v-if="meLoading" class="muted">加载中…</p>
      <dl v-else-if="me" class="kv">
        <dt>用户名</dt>
        <dd>{{ me.username || '—' }}</dd>
        <dt>角色</dt>
        <dd>{{ roleText(me.role) }}</dd>
        <dt>关联学号</dt>
        <dd>{{ me.studentNo || '（无，辅导员/管理员或未绑定档案）' }}</dd>
      </dl>
      <p v-else class="muted">未能加载账号信息。</p>
    </section>

    <section v-if="isStaff" class="card">
      <header class="card-header">
        <h2>操作日志</h2>
        <p class="section-sub">登录、体测导入、预测、趋势、规则维护等成功操作会落库（分页）。</p>
      </header>
      <p v-if="logHint" class="muted log-hint">{{ logHint }}</p>
      <div v-if="logLoading" class="muted">加载中…</div>
      <div v-else class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>时间</th>
              <th>用户</th>
              <th>角色</th>
              <th>动作</th>
              <th>摘要</th>
              <th>IP</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in logPage?.content || []" :key="r.id">
              <td class="mono">{{ fmtTime(r.createdAt) }}</td>
              <td>{{ r.username }}</td>
              <td>{{ r.role || '—' }}</td>
              <td><code>{{ r.action }}</code></td>
              <td class="detail">{{ r.detail || '—' }}</td>
              <td class="mono">{{ r.ip || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="logPage && logPage.totalPages > 1" class="pager">
        <button type="button" class="btn btn-ghost btn--xs" :disabled="logPageIndex <= 0" @click="prevLog">
          上一页
        </button>
        <span class="muted">
          {{ logPageIndex + 1 }} / {{ logPage.totalPages }}（共 {{ logPage.totalElements }} 条）
        </span>
        <button
          type="button"
          class="btn btn-ghost btn--xs"
          :disabled="logPageIndex >= logPage.totalPages - 1"
          @click="nextLog"
        >
          下一页
        </button>
      </div>
    </section>

    <section class="card actions-card">
      <button type="button" class="btn btn-ghost" @click="logout">退出登录</button>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getOperationLogs, getSystemMe } from '@/api/healthApi'

const router = useRouter()
const me = ref(null)
const meLoading = ref(true)
const logPage = ref(null)
const logLoading = ref(false)
const logHint = ref('')
const logPageIndex = ref(0)

const isStaff = computed(() => {
  const r = localStorage.getItem('user_role')
  return r === 'ADMIN' || r === 'COUNSELOR'
})
function roleText(r) {
  if (r === 'ADMIN') return '管理员'
  if (r === 'COUNSELOR') return '辅导员'
  if (r === 'STUDENT') return '学生'
  return r || '—'
}

function fmtTime(iso) {
  if (!iso) return '—'
  try {
    const d = new Date(iso)
    return d.toLocaleString()
  } catch {
    return String(iso)
  }
}

async function loadMe() {
  meLoading.value = true
  try {
    const res = await getSystemMe()
    me.value = res.data || null
  } catch {
    me.value = null
  } finally {
    meLoading.value = false
  }
}

async function loadLogs() {
  if (!isStaff.value) return
  logLoading.value = true
  logHint.value = ''
  try {
    const res = await getOperationLogs(logPageIndex.value, 20)
    logPage.value = res.data || null
  } catch (e) {
    logPage.value = null
    logHint.value = e.message || '无法加载日志'
  } finally {
    logLoading.value = false
  }
}

function prevLog() {
  if (logPageIndex.value <= 0) return
  logPageIndex.value -= 1
  loadLogs()
}

function nextLog() {
  if (!logPage.value || logPageIndex.value >= logPage.value.totalPages - 1) return
  logPageIndex.value += 1
  loadLogs()
}

function logout() {
  localStorage.removeItem('access_token')
  localStorage.removeItem('user_role')
  localStorage.removeItem('user_name')
  localStorage.removeItem('user_student_no')
  router.push('/login')
}

onMounted(async () => {
  await loadMe()
  await loadLogs()
})
</script>

<style scoped>
.page-head {
  margin-bottom: 1.25rem;
}
.page-head__title {
  margin: 0;
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.card {
  margin-bottom: 1rem;
}
.kv {
  display: grid;
  grid-template-columns: 8rem 1fr;
  gap: 0.35rem 1rem;
  margin: 0;
  font-size: 0.875rem;
}
.kv dt {
  margin: 0;
  color: var(--color-muted);
  font-weight: 600;
}
.kv dd {
  margin: 0;
}
.table-scroll {
  overflow-x: auto;
}
.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.8125rem;
}
.data-table th,
.data-table td {
  border-bottom: 1px solid var(--color-border, #e0e0e0);
  padding: 0.45rem 0.5rem;
  text-align: left;
}
.data-table th {
  font-weight: 600;
  color: var(--color-muted);
}
.mono {
  font-family: ui-monospace, monospace;
  font-size: 0.78rem;
}
.detail {
  max-width: 18rem;
  word-break: break-all;
}
.pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
  margin-top: 0.75rem;
  font-size: 0.8125rem;
}
.btn--xs {
  padding: 0.25rem 0.45rem;
  font-size: 0.75rem;
}
.log-hint {
  margin-bottom: 0.5rem;
}
.actions-card {
  padding: 1rem 1.1rem;
}
</style>
