<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">推荐与规则</h1>
    </header>

    <p v-if="!isAdmin" class="card banner banner--info">
      当前以非管理员身份浏览，仅显示<strong>已启用</strong>规则。维护功能已隐藏；若需管理请使用管理员账号登录后刷新。
    </p>

    <section v-if="isAdmin" class="card form-card">
      <header class="card-header">
        <h2>{{ editingId == null ? '新增规则' : `编辑规则 #${editingId}` }}</h2>
      </header>
      <div class="form-grid">
        <label class="field-label-inline">
          <span class="field-label-text">类型</span>
          <select v-model="form.recommendType" class="inp">
            <option v-for="t in typeOptions" :key="t" :value="t">{{ t }}</option>
          </select>
        </label>
        <label class="field-label-inline">
          <span class="field-label-text">排序</span>
          <input v-model.number="form.sortOrder" type="number" class="inp inp--num" />
        </label>
        <label class="field-label-inline">
          <span class="field-label-text">优先级 1～9</span>
          <input v-model.number="form.priority" type="number" min="1" max="9" class="inp inp--num" />
        </label>
        <label class="field-label-inline field-label-inline--check">
          <input v-model="form.enabled" type="checkbox" />
          <span class="field-label-text">启用</span>
        </label>
        <label class="field-label-inline field-span-2">
          <span class="field-label-text">标题</span>
          <input v-model.trim="form.title" type="text" class="inp" maxlength="128" />
        </label>
        <label class="field-label-inline field-span-2">
          <span class="field-label-text">适用场景</span>
          <input v-model.trim="form.scenarioHint" type="text" class="inp" maxlength="255" />
        </label>
        <label class="field-label-inline field-span-full">
          <span class="field-label-text">建议要点</span>
          <textarea v-model.trim="form.content" class="inp ta" rows="4" placeholder="支持多行正文" />
        </label>
      </div>
      <div class="form-actions">
        <button type="button" class="btn btn-primary" :disabled="saving" @click="submitForm">
          {{ saving ? '保存中…' : editingId == null ? '创建' : '保存修改' }}
        </button>
        <button type="button" class="btn btn-ghost" :disabled="saving" @click="resetForm">清空 / 改为新增</button>
      </div>
      <p v-if="formHint" :class="formHintClass">{{ formHint }}</p>
    </section>

    <section class="card">
      <header class="card-header">
        <h2>规则模板列表</h2>
      </header>
      <p v-if="hint" :class="hintClass">{{ hint }}</p>
      <div v-if="loading" class="muted">加载中…</div>
      <div v-else class="table-scroll">
        <table class="data-table rules-table">
          <thead>
            <tr>
              <th v-if="isAdmin" class="num">ID</th>
              <th>类型</th>
              <th>标题</th>
              <th>适用场景</th>
              <th class="num">优先级</th>
              <th v-if="isAdmin" class="center">启用</th>
              <th>建议要点</th>
              <th v-if="isAdmin" class="actions">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id" :class="{ 'row--disabled': isAdmin && row.enabled === false }">
              <td v-if="isAdmin" class="num mono">{{ row.id }}</td>
              <td><span class="type-tag" :class="`type-tag--${row.recommendType}`">{{ typeLabel(row.recommendType) }}</span></td>
              <td><strong>{{ row.title }}</strong></td>
              <td>{{ row.scenarioHint || '—' }}</td>
              <td class="num">{{ row.priority ?? '—' }}</td>
              <td v-if="isAdmin" class="center">
                <span v-if="row.enabled" class="tag tag--on">是</span>
                <span v-else class="tag tag--off">否</span>
              </td>
              <td class="content-cell">{{ row.content || '—' }}</td>
              <td v-if="isAdmin" class="actions">
                <button type="button" class="btn btn-ghost btn--sm" @click="startEdit(row)">编辑</button>
                <button type="button" class="btn btn-ghost btn--sm btn--danger" @click="onDelete(row)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-if="!loading && !rows.length" class="muted empty">暂无规则模板。请先执行数据库迁移脚本并插入种子数据。</p>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  listRecommendationRules,
  createRecommendationRule,
  updateRecommendationRule,
  deleteRecommendationRule,
} from '@/api/healthApi'

const typeOptions = ['exercise', 'diet', 'sleep', 'general', 'mental']

const rows = ref([])
const loading = ref(false)
const hint = ref('')
const saving = ref(false)
const formHint = ref('')
const isAdmin = ref(false)
const editingId = ref(null)

const form = reactive({
  recommendType: 'exercise',
  title: '',
  content: '',
  priority: 5,
  enabled: true,
  scenarioHint: '',
  sortOrder: 0,
})

const hintClass = computed(() => {
  if (!hint.value) return 'muted status-line'
  if (/失败|错误|权限|无权限/.test(hint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--info'
})

const formHintClass = computed(() => {
  if (!formHint.value) return 'muted status-line'
  if (/失败|错误|权限/.test(formHint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--ok'
})

function typeLabel(t) {
  const m = {
    exercise: '运动',
    diet: '饮食',
    sleep: '作息',
    general: '综合',
    mental: '心理',
  }
  return m[t] || t || '—'
}

function refreshRole() {
  isAdmin.value = localStorage.getItem('user_role') === 'ADMIN'
}

function resetForm() {
  editingId.value = null
  form.recommendType = 'exercise'
  form.title = ''
  form.content = ''
  form.priority = 5
  form.enabled = true
  form.scenarioHint = ''
  form.sortOrder = 0
  formHint.value = ''
}

function startEdit(row) {
  editingId.value = row.id
  form.recommendType = row.recommendType || 'general'
  form.title = row.title || ''
  form.content = row.content || ''
  form.priority = row.priority != null ? Number(row.priority) : 5
  form.enabled = row.enabled !== false
  form.scenarioHint = row.scenarioHint || ''
  form.sortOrder = row.sortOrder != null ? Number(row.sortOrder) : 0
  formHint.value = ''
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function payloadFromForm() {
  return {
    recommendType: form.recommendType.trim(),
    title: form.title.trim(),
    content: form.content.trim() || null,
    priority: Math.min(9, Math.max(1, Number(form.priority) || 5)),
    enabled: !!form.enabled,
    scenarioHint: form.scenarioHint.trim() || null,
    sortOrder: Number.isFinite(Number(form.sortOrder)) ? Number(form.sortOrder) : 0,
  }
}

async function submitForm() {
  formHint.value = ''
  if (!form.title.trim()) {
    formHint.value = '请填写标题。'
    return
  }
  saving.value = true
  try {
    const body = payloadFromForm()
    if (editingId.value == null) {
      await createRecommendationRule(body)
      formHint.value = '已创建。'
    } else {
      await updateRecommendationRule(editingId.value, body)
      formHint.value = '已保存。'
    }
    await loadRows()
    resetForm()
  } catch (e) {
    formHint.value = e.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  if (!row?.id) return
  if (!window.confirm(`确定删除规则「${row.title}」？此操作不可恢复。`)) return
  formHint.value = ''
  try {
    await deleteRecommendationRule(row.id)
    if (editingId.value === row.id) {
      resetForm()
    }
    await loadRows()
    formHint.value = '已删除。'
  } catch (e) {
    formHint.value = e.message || '删除失败'
  }
}

async function loadRows() {
  loading.value = true
  hint.value = ''
  try {
    const res = await listRecommendationRules()
    rows.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    rows.value = []
    hint.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  refreshRole()
  await loadRows()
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
.page-head__lead {
  margin: 0.5rem 0 0;
  font-size: 0.9rem;
  color: var(--color-muted);
  max-width: 48rem;
  line-height: 1.55;
}
.page-head__lead code {
  font-size: 0.8em;
}
.banner {
  padding: 0.65rem 1rem;
  border-radius: 10px;
  font-size: 0.875rem;
  margin-bottom: 1rem;
  line-height: 1.5;
}
.banner--info {
  background: #e3f2fd;
  color: #1565c0;
  border: 1px solid #90caf9;
}
.form-card {
  margin-bottom: 1rem;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(12rem, 1fr));
  gap: 0.75rem 1rem;
  margin-bottom: 0.75rem;
}
.field-span-2 {
  grid-column: span 2;
}
.field-span-full {
  grid-column: 1 / -1;
}
.field-label-inline--check {
  display: flex;
  align-items: center;
  gap: 0.4rem;
}
.inp--num {
  max-width: 6rem;
}
.ta {
  width: 100%;
  min-height: 5rem;
  resize: vertical;
  font-family: inherit;
}
.form-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.35rem;
}
.table-scroll {
  overflow-x: auto;
}
.rules-table {
  font-size: 0.875rem;
}
.rules-table .content-cell {
  max-width: 18rem;
  line-height: 1.45;
  white-space: normal;
  word-break: break-word;
}
.mono {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 0.8125rem;
}
.center {
  text-align: center;
}
.actions {
  white-space: nowrap;
}
.btn--sm {
  padding: 0.3rem 0.5rem;
  font-size: 0.75rem;
}
.btn--danger {
  color: #c62828;
}
.row--disabled {
  opacity: 0.55;
}
.type-tag {
  display: inline-block;
  font-size: 0.72rem;
  font-weight: 700;
  padding: 0.15rem 0.45rem;
  border-radius: 6px;
  background: #eceff1;
  color: #37474f;
}
.type-tag--exercise {
  background: rgba(21, 152, 149, 0.18);
  color: #0d5c5a;
}
.type-tag--diet {
  background: rgba(255, 152, 0, 0.2);
  color: #b45309;
}
.type-tag--sleep {
  background: rgba(66, 165, 245, 0.2);
  color: #1565c0;
}
.type-tag--general {
  background: #eceff1;
  color: #455a64;
}
.tag {
  display: inline-block;
  font-size: 0.7rem;
  font-weight: 700;
  padding: 0.1rem 0.4rem;
  border-radius: 4px;
}
.tag--on {
  background: rgba(21, 152, 149, 0.2);
  color: #0d5c5a;
}
.tag--off {
  background: #eceff1;
  color: #78909c;
}
.empty {
  margin-top: 0.75rem;
}
@media (max-width: 720px) {
  .field-span-2 {
    grid-column: 1 / -1;
  }
}
</style>
