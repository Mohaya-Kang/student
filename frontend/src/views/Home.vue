<template>
  <div class="layout-inner home">
    <nav v-if="navStudentNo" class="workspace-nav card">
      <template v-if="isStaff">
        <RouterLink to="/workspace" class="btn btn-ghost">工作台首页</RouterLink>
        <RouterLink to="/students" class="btn btn-ghost">学生列表</RouterLink>
      </template>
      <RouterLink :to="`/students/${pathSeg(navStudentNo)}/records`" class="btn btn-ghost">体测记录</RouterLink>
      <RouterLink
        v-if="isStaff"
        class="btn btn-ghost"
        :to="{ path: '/predictions', query: { studentNo: navStudentNo } }"
      >
        预测流水
      </RouterLink>
    </nav>
    <p v-if="isStaff" class="page-lead">
      <template v-if="navStudentNo">
        当前路由学号 <strong>{{ navStudentNo }}</strong>。可先「同步画像」再预测与趋势；亦可修改下方学号后点「同步画像」查看其他学生（与地址栏可不同步）。
      </template>
      <template v-else>
        按顺序操作即可：先确认下方<strong>学号</strong> → 同步画像与预测 → 查看图表与推荐。
      </template>
    </p>

    <!-- 健康画像 -->
    <section class="card">
      <header class="card-header">
        <h2>健康画像</h2>
        <p class="section-sub">
          {{ isStudent ? '展示你在库中的体测摘要；进入页面后请先点「同步画像」。' : '展示当前学生在库中的体测摘要；更换学号后请先点「同步画像」。' }}
        </p>
      </header>
      <div class="action-bar">
        <div class="action-bar__grow">
          <label class="field-label-inline">
            <span class="field-label-text">学号</span>
            <input v-model.trim="studentNoInput" type="text" class="inp inp--student-no" placeholder="如 202101001" />
          </label>
          <span v-if="isStudent" class="field-hint">学号与本人账号一致；预测与趋势关联你的档案。</span>
        </div>
        <div class="action-bar__btns">
          <button type="button" class="btn btn-ghost" @click="loadStudentProfile">同步画像</button>
          <button type="button" class="btn btn-ghost" @click="loadRecommendations">刷新推荐</button>
          <button type="button" class="btn btn-primary" @click="runPred">预测最新体测</button>
        </div>
      </div>
      <p v-if="apiHint" :class="hintLineClass(apiHint)">{{ apiHint }}</p>
      <HealthPortrait :profile="displayProfile" />
    </section>

    <!-- 半年趋势 -->
    <section class="card">
      <header class="card-header">
        <h2>半年健康趋势</h2>
        <p class="section-sub">
          展望约 6 个月后 BMI、耐力、力量等变化（需本机 Python 服务及已训练的 trend 模型）。
        </p>
      </header>
      <div class="action-bar">
        <div class="action-bar__btns">
          <button type="button" class="btn btn-primary" @click="runTrend">生成趋势分析</button>
          <button type="button" class="btn btn-ghost" @click="loadLatestTrend">载入已保存趋势</button>
        </div>
      </div>
      <p v-if="trendHint" :class="hintLineClass(trendHint)">{{ trendHint }}</p>
      <TrendComparisonChart v-if="trendSnapshot" :trend="trendSnapshot" />
      <div v-if="trendSnapshot" class="trend-grid">
        <div class="trend-item">
          <span class="trend-label">Δ BMI（6 月）</span>
          <strong>{{ fmtNum(trendField('delta_bmi_6m', 'deltaBmi6m')) }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">预测 BMI</span>
          <strong>{{ fmtNum(trendField('predicted_bmi_6m', 'predictedBmi6m')) }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">BMI 趋势</span>
          <strong>{{ trendField('bmi_trend_text', 'bmiTrendText') || '—' }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">耐力（1000 米）</span>
          <strong>{{ trendField('endurance_trend_text', 'enduranceTrendText') || '—' }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">预测 1000 米（秒）</span>
          <strong>{{ fmtNum(trendField('predicted_run_1000m_seconds_6m', 'predictedRun1000mSeconds6m')) }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">力量趋势</span>
          <strong>{{ trendField('strength_trend_text', 'strengthTrendText') || '—' }}</strong>
        </div>
        <div class="trend-item">
          <span class="trend-label">预测柔韧力量分</span>
          <strong>{{ fmtNum(trendField('predicted_flex_strength_6m', 'predictedFlexStrength6m')) }}</strong>
        </div>
      </div>
      <p v-else-if="!trendHint" class="muted empty-hint">
        尚无趋势结果。请先登录，确认 Python 已启动后点击「生成趋势分析」。
      </p>
    </section>

    <!-- 图表与预测 -->
    <section class="card">
      <header class="card-header">
        <h2>体质预测与图表</h2>
        <p class="section-sub">
          左侧雷达由<strong>最近一条体测</strong>按达标区间线性映射为 0～100；右侧为各期「有氧能力预测指数」。悬停柱子可查看数据来源说明。
        </p>
      </header>
      <div class="action-bar">
        <div class="action-bar__btns">
          <button type="button" class="btn btn-ghost" @click="loadPredictionHistoryBars">刷新图表数据</button>
          <button type="button" class="btn btn-ghost" @click="runBackfillPredictions">补全历史各期预测</button>
        </div>
      </div>
      <div v-if="lastPrediction" class="kpi-strip">
        <div class="kpi-strip__item">
          <span class="kpi-strip__label">当前预测标签</span>
          <span class="kpi-strip__value">{{ lastPrediction.predictedLabel }}</span>
        </div>
        <div class="kpi-strip__item">
          <span class="kpi-strip__label">有氧能力指数（0～1）</span>
          <span class="kpi-strip__value">{{ lastPrediction.predictedScore }}</span>
        </div>
      </div>
      <p v-if="historyBarsHint" :class="hintLineClass(historyBarsHint)">{{ historyBarsHint }}</p>
      <ul class="hint-list">
        <li>
          雷达五维依次为：1000 米（有氧耐力）、坐位体前屈（柔韧力量）、速度灵巧得分、肺活量、BMI（体态）；参考大学体测常见优良/及格区间做分段映射，非官方总分。无体测数据时各维为中性分 50。
        </li>
        <li>柱状横轴为体测月份；指数越高，表示有氧耐力越需加强（结合 1000 米、BMI 等综合估算）。</li>
        <li>若仅点击「预测最新体测」，系统默认只写入<strong>最近一期</strong>体测；更早的柱子可能显示「即时估算」。可点「补全历史各期预测」写入库。</li>
      </ul>
      <PredictionCharts
        :radar-values="chartRadarValues"
        :bar-series="chartBarSeries"
      />
    </section>

    <!-- 推荐 -->
    <section class="card">
      <header class="card-header">
        <h2>个性化推荐</h2>
        <p class="section-sub">
          系统已自动合并「同类型 + 同标题」的重复项，默认最多展示 12 条最新内容。
          <RouterLink v-if="isStaff" to="/recommendations/rules" class="link-inline">推荐类型与规则库</RouterLink>
        </p>
      </header>
      <RecommendationCards :items="recommendations" />
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute } from 'vue-router'
import HealthPortrait from '@/components/HealthPortrait.vue'
import TrendComparisonChart from '@/components/TrendComparisonChart.vue'
import PredictionCharts from '@/components/PredictionCharts.vue'
import RecommendationCards from '@/components/RecommendationCards.vue'
import {
  backfillRecentPredictions,
  getLatestTrend,
  getPredictionHistoryBars,
  getStudentProfileByStudentNo,
  listRecommendations,
  runPrediction,
  runTrendPrediction,
} from '@/api/healthApi'
import { computeRadarValues } from '@/utils/radarFromProfile'

const route = useRoute()

const isStaff = computed(() => {
  const r = localStorage.getItem('user_role')
  return r === 'ADMIN' || r === 'COUNSELOR'
})
const isStudent = computed(() => localStorage.getItem('user_role') === 'STUDENT')

/** 路径片段编码（学号可能含特殊字符） */
function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

const studentNoInput = ref('')
/** 同步画像后由后端返回的内部主键，用于预测/趋势/推荐等接口 */
const studentId = ref(null)

const navStudentNo = computed(() => {
  const p = route.params.studentNo
  if (p != null && p !== '') return String(p)
  return (studentNoInput.value || '').trim()
})

watch(
  () => route.params.studentNo,
  (raw) => {
    if (raw != null && raw !== '') {
      studentNoInput.value = String(raw)
    }
  },
  { immediate: true }
)
const apiHint = ref('')
const recommendations = ref([])
const lastPrediction = ref(null)

/** 无后端时的演示画像 */
const mockProfile = {
  name: '演示同学',
  studentNo: '—',
  classNo: 201,
  classLabel: '—',
  college: '—',
  gender: 1,
  bmi: 22.1,
  vitalCapacity: 3800,
  run1000m: "3'40\"",
  run1000mSeconds: 220,
  flex: 12.5,
  speed: 235,
}

const displayProfile = ref({ ...mockProfile })

/** 趋势预测快照（与后端 TrendPredictResponse 驼峰一致） */
const trendSnapshot = ref(null)
const trendHint = ref('')

function hintLineClass(msg) {
  if (!msg) return 'muted status-line'
  if (/失败|错误|不可用|暂无趋势记录|补全失败|加载失败/.test(msg)) return 'muted status-line status-line--warn'
  if (/已|成功|完成|无需|更新/.test(msg)) return 'muted status-line status-line--ok'
  return 'muted status-line status-line--info'
}

function fmtNum(v) {
  if (v == null || v === '') return '—'
  return typeof v === 'number' ? (Number.isInteger(v) ? v : v.toFixed(2)) : v
}

function trendField(snake, camel) {
  const t = trendSnapshot.value
  if (!t) return undefined
  return t[snake] != null ? t[snake] : t[camel]
}

async function loadLatestTrend() {
  const id = Number(studentId.value)
  if (!Number.isFinite(id) || id < 1) {
    trendSnapshot.value = null
    trendHint.value = ''
    return
  }
  trendHint.value = ''
  try {
    const res = await getLatestTrend(id)
    trendSnapshot.value = res.data
    trendHint.value = '已载入该学生最近一次保存的趋势结果。'
  } catch (e) {
    trendSnapshot.value = null
    trendHint.value = `暂无可展示的趋势：${e.message}`
  }
}

async function runTrend() {
  const id = Number(studentId.value)
  if (!Number.isFinite(id) || id < 1) {
    trendHint.value = '请先「同步画像」解析学号后再生成趋势。'
    return
  }
  trendHint.value = ''
  try {
    const res = await runTrendPrediction({ studentId: id, healthRecordId: null })
    const body = res.data
    if (body?.trendJson) {
      try {
        trendSnapshot.value = JSON.parse(body.trendJson)
      } catch {
        trendSnapshot.value = null
      }
    }
    trendHint.value = `趋势分析已完成（记录 #${body?.predictionId ?? '—'}），推荐列表已同步。`
    await loadRecommendations()
  } catch (e) {
    trendHint.value = `趋势分析未成功：${e.message}`
  }
}

function mapProfileVo(d) {
  if (!d) return { ...mockProfile }
  return {
    name: d.fullName || '—',
    studentNo: d.studentNo ?? '—',
    classNo: d.classNo,
    classLabel: d.classLabel ?? '—',
    college: d.college ?? '—',
    gender: d.gender,
    bmi: d.bmi,
    vitalCapacity: d.vitalCapacityMl,
    run1000m:
      d.run1000mRaw ||
      (d.run1000mSeconds != null ? `${d.run1000mSeconds}s` : '—'),
    run1000mSeconds: d.run1000mSeconds ?? null,
    flex: d.flexStrengthScore,
    speed: d.speedAgilityScore,
  }
}

async function loadStudentProfile() {
  const no = String(studentNoInput.value || '').trim()
  if (!no) {
    displayProfile.value = { ...mockProfile }
    studentId.value = null
    apiHint.value = '请先填写学号，再点「同步画像」。'
    return
  }
  try {
    const res = await getStudentProfileByStudentNo(no)
    const d = res.data
    displayProfile.value = mapProfileVo(d)
    studentId.value = d.studentId != null ? Number(d.studentId) : null
    apiHint.value = '健康画像已与服务器同步。'
    try {
      localStorage.setItem('health_last_student_no', no)
    } catch {
      /* ignore */
    }
  } catch (e) {
    displayProfile.value = { ...mockProfile }
    studentId.value = null
    apiHint.value = `画像未加载（请检查学号或是否已登录）：${e.message}`
  }
}

const chartRadarValues = ref(computeRadarValues(mockProfile).values)

watch(
  displayProfile,
  (p) => {
    chartRadarValues.value = computeRadarValues(p).values
  },
  { deep: true, immediate: true }
)
/** @type {import('vue').Ref<Array<{ name: string, value: number|null, measureDate?: string, predictedLabel?: string, source?: string }>>} */
const chartBarSeries = ref([])
const historyBarsHint = ref('')

async function loadPredictionHistoryBars() {
  const id = Number(studentId.value)
  if (!Number.isFinite(id) || id < 1) {
    chartBarSeries.value = []
    historyBarsHint.value = ''
    return
  }
  historyBarsHint.value = ''
  try {
    const res = await getPredictionHistoryBars(id, 3, true)
    const rows = Array.isArray(res.data) ? res.data : []
    chartBarSeries.value = rows.map((r) => ({
      name: r.periodLabel || '—',
      value: r.indexValue != null ? Number(r.indexValue) : null,
      measureDate: r.measureDate,
      predictedLabel: r.predictedLabel,
      source: r.source,
    }))
  } catch (e) {
    chartBarSeries.value = []
    historyBarsHint.value = `图表数据未加载（通常需先登录）：${e.message}`
  }
}

async function runBackfillPredictions() {
  const id = Number(studentId.value)
  if (!Number.isFinite(id) || id < 1) {
    historyBarsHint.value = '请先同步画像后再补全预测。'
    return
  }
  historyBarsHint.value = ''
  try {
    const res = await backfillRecentPredictions(id, 12)
    const list = Array.isArray(res.data) ? res.data : []
    historyBarsHint.value =
      list.length > 0
        ? `已为 ${list.length} 期体测写入预测结果，图表将显示「已保存」来源。`
        : '各期体测均已存在预测记录，无需补全。'
    await loadPredictionHistoryBars()
    await loadRecommendations()
    if (list.length > 0) {
      lastPrediction.value = list[0]
    }
  } catch (e) {
    historyBarsHint.value = `补全未成功：${e.message}`
  }
}

async function loadRecommendations() {
  apiHint.value = ''
  const sid = studentId.value
  if (sid == null || !Number.isFinite(Number(sid)) || Number(sid) < 1) {
    recommendations.value = mockRecommendations()
    apiHint.value = '同步画像后将根据该生档案加载推荐。'
    return
  }
  try {
    const res = await listRecommendations(sid, undefined)
    const data = res.data
    recommendations.value = Array.isArray(data) ? data : []
    apiHint.value = '推荐列表已更新。'
  } catch (e) {
    recommendations.value = mockRecommendations()
    apiHint.value = `推荐暂用本地示例（网络或登录异常）：${e.message}`
  }
}

async function runPred() {
  apiHint.value = ''
  const sid = studentId.value
  if (sid == null || !Number.isFinite(Number(sid)) || Number(sid) < 1) {
    apiHint.value = '请先「同步画像」解析学号后再预测。'
    return
  }
  try {
    const res = await runPrediction({
      studentId: sid,
      healthRecordId: null,
      modelName: 'heuristic_v1',
    })
    lastPrediction.value = res.data
    apiHint.value = '最新一期体测预测已完成，图表已刷新。'
    await loadPredictionHistoryBars()
  } catch (e) {
    lastPrediction.value = null
    apiHint.value = `预测未完成：${e.message}`
    await loadPredictionHistoryBars()
  }
}

function mockRecommendations() {
  return [
    {
      id: 1,
      recommendType: 'exercise',
      title: '有氧耐力提升（示例）',
      content: '每周 3 次慢跑，每次 30 分钟，心率控制在最大心率 60%~70%。',
      priority: 8,
      score: 0.85,
      createdAt: new Date().toISOString(),
    },
    {
      id: 2,
      recommendType: 'diet',
      title: '均衡饮食（示例）',
      content: '三餐规律，增加蔬菜与优质蛋白，减少含糖饮料。',
      priority: 5,
      score: 0.6,
      createdAt: new Date().toISOString(),
    },
  ]
}

watch(studentId, (id) => {
  if (id == null || !Number.isFinite(Number(id)) || Number(id) < 1) return
  loadLatestTrend()
  loadPredictionHistoryBars()
  loadRecommendations()
})

onMounted(() => {
  loadRecommendations()
  loadStudentProfile()
  loadLatestTrend()
  loadPredictionHistoryBars()
})
</script>

<style scoped>
.workspace-nav {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  align-items: center;
  margin-bottom: 1rem;
  padding: 0.65rem 1rem;
}
.workspace-nav .btn {
  text-decoration: none;
}
.trend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(11.5rem, 1fr));
  gap: 0.75rem;
  margin-top: 0.25rem;
}
.trend-item {
  background: linear-gradient(145deg, #f7fcfb, #f0f7f6);
  border-radius: 10px;
  padding: 0.65rem 0.85rem;
  border: 1px solid var(--color-border, #d5e8e4);
}
.trend-label {
  display: block;
  font-size: 0.74rem;
  color: #607d8b;
  margin-bottom: 0.3rem;
  font-weight: 500;
}
.trend-item strong {
  font-size: 1rem;
  color: #1a5f7a;
}
.empty-hint {
  margin: 0.5rem 0 0;
}
.inp--student-no {
  min-width: 11rem;
  max-width: 100%;
}
.link-inline {
  margin-left: 0.35rem;
  font-weight: 600;
  color: var(--color-primary-dark);
  text-decoration: none;
}
.link-inline:hover {
  text-decoration: underline;
}
</style>
