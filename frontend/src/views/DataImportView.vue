<template>
  <div class="layout-inner">
    <header class="page-head">
      <nav class="breadcrumb">
        <RouterLink to="/data">体测数据</RouterLink>
        <span aria-hidden="true"> / </span>
        <span>批量导入</span>
      </nav>
      <h1 class="page-head__title">体测数据 · 批量导入</h1>
      <p class="page-head__lead">
        把学校导出的<strong>表格</strong>（Excel 或 CSV）上传到系统，系统会<strong>优先按学号</strong>匹配学生；若无学号列则按「<strong>班号 + 姓名</strong>」认人并写入体测记录；若没有这名学生，会自动新建档案（建议填写学号、学院、班级列以便与花名册一致）。
      </p>
      <ol class="steps">
        <li>按下方说明准备表格（或下载模板填空）。</li>
        <li>点「<strong>选择文件</strong>」，选中您的表格。</li>
        <li>在<strong>预览表</strong>里核对人数和内容，确认无误后点「<strong>提交导入</strong>」。</li>
      </ol>
    </header>

    <section class="card">
      <header class="card-header">
        <h2>表格里需要哪些列？</h2>
        <p class="section-sub">第一行必须是「列标题」，从第二行开始每人一行。下列标题写错或缺失时，这一行可能无法导入。</p>
      </header>
      <div class="table-wrap">
        <table class="data-table help-table">
          <thead>
            <tr>
              <th>列名（任写一种即可）</th>
              <th>是否必填</th>
              <th>填写说明</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>学号</td>
              <td><span class="tag tag--opt">强烈建议</span></td>
              <td>与学校教务/花名册一致；有学号时优先用它匹配学生，避免重名混档。</td>
            </tr>
            <tr>
              <td>班号</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>数字，如 201（新建学生时与姓名一起作为辅助标识）。</td>
            </tr>
            <tr>
              <td>姓名</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>与花名册一致；无学号时系统靠「班号 + 姓名」认人。</td>
            </tr>
            <tr>
              <td>学院、班级</td>
              <td><span class="tag tag--opt">建议填</span></td>
              <td>学院全称或简称均可；班级为行政班描述（如「计科 2101 班」），便于列表与画像展示。</td>
            </tr>
            <tr>
              <td>性别</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>填 <strong>1</strong> 表示男生，<strong>2</strong> 表示女生。</td>
            </tr>
            <tr>
              <td>身高、体重</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>单位：厘米、千克；可写小数。</td>
            </tr>
            <tr>
              <td>BMI</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>体测报告上的 BMI 数值。</td>
            </tr>
            <tr>
              <td>肺活量</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>单位：毫升（ml）。</td>
            </tr>
            <tr>
              <td>1000 米成绩、1000 米秒数</td>
              <td><span class="tag tag--opt">建议填</span></td>
              <td>
                可写「几分几秒」形式（如 4'10），或单独一列写总秒数。女生若学校测的是 800 米，仍按学校给出的成绩列填写即可。
              </td>
            </tr>
            <tr>
              <td>柔韧力量、速度灵巧</td>
              <td><span class="tag tag--req">必填</span></td>
              <td>填体测表上的分数（与学校导出列名一致即可，如「柔韧力量类项目成绩」）。</td>
            </tr>
            <tr>
              <td>体测日期</td>
              <td><span class="tag tag--opt">可不填</span></td>
              <td>不写则按「今天」记。建议写，格式如 2025-04-08。</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="muted footnote">
        若学校已有标准导出表（列名是中文），一般可直接上传；系统会识别常见列名。导入完成后，请到「学生与班级 → 体测记录」里抽查。
      </p>
    </section>

    <section class="card">
      <header class="card-header">
        <h2>上传与提交</h2>
      </header>
      <div class="toolbar">
        <label class="btn btn-primary file-label">
          选择文件
          <input
            type="file"
            accept=".csv,text/csv,.xlsx,.xls,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,.json,application/json"
            class="file-input"
            @change="onFile"
          />
        </label>
        <button type="button" class="btn btn-ghost" @click="loadExample">加载一条示例</button>
        <button type="button" class="btn btn-ghost" @click="downloadTemplate">下载空白模板（CSV）</button>
        <button v-if="previewRows.length" type="button" class="btn btn-ghost" @click="clearAll">清空预览</button>
      </div>
      <p class="file-hint muted">支持 Excel（.xlsx、.xls）和 CSV；表格里有多张工作表时，默认只读<strong>第一张</strong>。</p>

      <div v-if="previewRows.length" class="preview-block">
        <h3 class="preview-title">预览（共 {{ previewRows.length }} 条）</h3>
        <p class="muted preview-tip">若发现数字或姓名不对，请在 Excel 里改好后重新「选择文件」，不必接触下方技术格式。</p>
        <p v-if="skipHint" class="muted skip-hint">{{ skipHint }}</p>
        <div class="table-scroll">
          <table class="data-table preview-table">
            <thead>
              <tr>
                <th>学号</th>
                <th>班号</th>
                <th>姓名</th>
                <th>学院</th>
                <th>班级</th>
                <th>性别</th>
                <th>身高</th>
                <th>体重</th>
                <th>BMI</th>
                <th>肺活量</th>
                <th>1000米</th>
                <th>秒</th>
                <th>柔韧</th>
                <th>速度</th>
                <th>体测日</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in previewRows" :key="idx">
                <td>{{ r.studentNo ?? '—' }}</td>
                <td>{{ r.classNo }}</td>
                <td><strong>{{ r.fullName }}</strong></td>
                <td>{{ r.college ?? '—' }}</td>
                <td>{{ r.classLabel ?? '—' }}</td>
                <td>{{ genderLabel(r.gender) }}</td>
                <td>{{ r.heightCm }}</td>
                <td>{{ r.weightKg }}</td>
                <td>{{ r.bmi }}</td>
                <td>{{ r.vitalCapacityMl }}</td>
                <td>{{ r.run1000mRaw || '—' }}</td>
                <td>{{ r.run1000mSeconds ?? '—' }}</td>
                <td>{{ r.flexStrengthScore }}</td>
                <td>{{ r.speedAgilityScore }}</td>
                <td>{{ r.measureDate || '（按当天）' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
      <p v-else class="muted empty-tip">尚未载入数据。请先「选择文件」，或点「加载一条示例」试用流程。</p>

      <div class="submit-row">
        <button
          type="button"
          class="btn btn-primary"
          :disabled="submitting || !previewRows.length"
          @click="submit"
        >
          {{ submitting ? '正在提交…' : '提交导入' }}
        </button>
      </div>
      <p v-if="resultHint" :class="resultClass">{{ resultHint }}</p>
    </section>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { syncHealthData } from '@/api/healthApi'
import { workbookBufferToHealthRows } from '@/utils/tabularHealthImport'

const EXAMPLE_ROWS = [
  {
    studentNo: '202199999',
    classNo: 201,
    fullName: '示例同学（可删改后提交）',
    college: '计算机学院',
    classLabel: '计科 2101 班',
    gender: 1,
    heightCm: 174.5,
    weightKg: 69.0,
    bmi: 22.65,
    vitalCapacityMl: 3600,
    run1000mRaw: "4'20",
    run1000mSeconds: 260,
    flexStrengthScore: 11.5,
    speedAgilityScore: 225,
    measureDate: '2024-12-01',
    sourceBatch: 'demo-row',
  },
]

const previewRows = ref([])
const submitting = ref(false)
const resultHint = ref('')
const skipHint = ref('')

const resultClass = computed(() => {
  if (!resultHint.value) return 'muted status-line'
  if (/失败|错误|无法/.test(resultHint.value)) return 'muted status-line status-line--warn'
  return 'muted status-line status-line--ok'
})

function genderLabel(g) {
  if (g === 1) return '男'
  if (g === 2) return '女'
  return String(g ?? '—')
}

function clearAll() {
  previewRows.value = []
  skipHint.value = ''
  resultHint.value = ''
}

function loadExample() {
  previewRows.value = EXAMPLE_ROWS.map((r) => ({ ...r }))
  skipHint.value = ''
  resultHint.value = '已加载一条示例。请核对预览；确认要试用时再点「提交导入」（会写入数据库）。不需要时点「清空预览」。'
}

function downloadTemplate() {
  const header =
    '班号,学号,姓名,学院,班级,性别,身高,体重,肺活量,1000米,柔韧力量类项目成绩,速度灵巧类项目成绩,run_1000m_seconds,bmi,体测日期'
  const blob = new Blob([`\uFEFF${header}\n`], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '体测导入模板.csv'
  a.click()
  URL.revokeObjectURL(a.href)
  resultHint.value = '模板已下载：用 Excel 打开后从第二行开始填写，保存为 CSV 或 xlsx 再回到本页上传。'
}

async function onFile(ev) {
  const f = ev.target.files?.[0]
  if (!f) return
  const name = f.name.toLowerCase()
  resultHint.value = ''
  skipHint.value = ''
  try {
    if (name.endsWith('.json')) {
      const text = await f.text()
      const body = JSON.parse(text)
      const rows = Array.isArray(body.rows) ? body.rows : []
      if (!rows.length) {
        resultHint.value = 'JSON 里没有有效的「rows」列表，请检查文件。'
        return
      }
      previewRows.value = rows
      resultHint.value = `已从 JSON 读取 ${rows.length} 条，请在预览表中核对。`
      return
    }
    if (name.endsWith('.csv') || name.endsWith('.xlsx') || name.endsWith('.xls')) {
      const buf = await f.arrayBuffer()
      const { rows, sheetName, skipped } = workbookBufferToHealthRows(buf, f.name)
      if (!rows.length) {
        resultHint.value =
          '没有读出有效数据。请确认：第一行是列标题，且包含班号、姓名、性别、身高、体重、BMI、肺活量、柔韧与速度相关成绩等必填信息；建议同时提供学号、学院、班级列。'
        return
      }
      previewRows.value = rows
      skipHint.value =
        skipped.length > 0
          ? `有 ${skipped.length} 行因缺数据或格式不对已跳过（例如第 ${skipped[0].line} 行：${skipped[0].reason}）。`
          : ''
      resultHint.value = `已从文件「${f.name}」中的「${sheetName}」读出 ${rows.length} 条，请核对预览后提交。`
      return
    }
    resultHint.value = '请选择 Excel（.xlsx / .xls）、CSV 或 JSON 文件。'
  } catch (e) {
    if (e instanceof SyntaxError) {
      resultHint.value = 'JSON 文件格式不对，无法解析。'
    } else {
      resultHint.value = e.message || '读取文件失败，请换用 UTF-8 编码的 CSV 或标准 xlsx 再试。'
    }
  } finally {
    ev.target.value = ''
  }
}

async function submit() {
  resultHint.value = ''
  if (!previewRows.value.length) {
    resultHint.value = '请先在上方选择文件或加载示例，表格中出现预览后再提交。'
    return
  }
  submitting.value = true
  try {
    const res = await syncHealthData(previewRows.value)
    const d = res.data || {}
      resultHint.value = `导入成功：共涉及 ${d.importedStudents ?? '—'} 名学生，新写入体测记录 ${d.importedHealthRecords ?? '—'} 条。可在「体测数据」总览按学号查看时间线，或在「学生与班级」中核对。`
  } catch (e) {
    resultHint.value = e.message || '提交失败，请检查是否已登录，或联系管理员查看服务器日志。'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page-head {
  margin-bottom: 1rem;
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
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.page-head__lead {
  margin: 0.5rem 0 0;
  font-size: 0.95rem;
  color: var(--color-text-secondary);
  max-width: 46rem;
  line-height: 1.6;
}
.steps {
  margin: 0.85rem 0 0;
  padding-left: 1.25rem;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  line-height: 1.75;
  max-width: 44rem;
}
.table-wrap {
  overflow-x: auto;
}
.help-table {
  font-size: 0.84rem;
}
.help-table td:first-child {
  font-weight: 600;
  white-space: nowrap;
}
.tag {
  display: inline-block;
  font-size: 0.72rem;
  font-weight: 700;
  padding: 0.12rem 0.45rem;
  border-radius: 6px;
}
.tag--req {
  background: rgba(21, 152, 149, 0.15);
  color: var(--color-primary-dark);
}
.tag--opt {
  background: #eceff1;
  color: #546e7a;
}
.footnote {
  margin: 0.85rem 0 0;
  font-size: 0.8125rem;
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.35rem;
}
.file-hint {
  font-size: 0.8125rem;
  margin: 0 0 1rem;
}
.file-label {
  position: relative;
  overflow: hidden;
  cursor: pointer;
}
.file-input {
  position: absolute;
  opacity: 0;
  width: 0;
  height: 0;
}
.preview-block {
  margin-bottom: 1rem;
}
.preview-title {
  margin: 0 0 0.35rem;
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.preview-tip {
  font-size: 0.8125rem;
  margin: 0 0 0.5rem;
}
.skip-hint {
  font-size: 0.8125rem;
  margin: 0 0 0.5rem;
}
.table-scroll {
  overflow-x: auto;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-control);
}
.preview-table {
  margin: 0;
  font-size: 0.8125rem;
}
.preview-table th,
.preview-table td {
  white-space: nowrap;
}
.empty-tip {
  margin: 0.5rem 0 1rem;
  font-size: 0.875rem;
}
.submit-row {
  margin-top: 0.25rem;
}
</style>
