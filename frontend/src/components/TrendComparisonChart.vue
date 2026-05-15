<template>
  <div ref="hostRef" class="trend-chart-host" />
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  /** 与后端 TrendPredictResponse / predict_row JSON 一致 */
  trend: { type: Object, required: true },
})

const hostRef = ref(null)
let chart = null

function num(t, snake, camel) {
  const v = t[snake] != null ? t[snake] : t[camel]
  if (v == null || v === '') return null
  const n = Number(v)
  return Number.isFinite(n) ? n : null
}

function pair(pred, delta) {
  if (pred == null || delta == null) return null
  const cur = pred - delta
  return { cur, pred }
}

function buildOption(t) {
  const bmi = pair(
    num(t, 'predicted_bmi_6m', 'predictedBmi6m'),
    num(t, 'delta_bmi_6m', 'deltaBmi6m')
  )
  const run = pair(
    num(t, 'predicted_run_1000m_seconds_6m', 'predictedRun1000mSeconds6m'),
    num(t, 'delta_endurance_sec_6m', 'deltaEnduranceSec6m')
  )
  const flex = pair(
    num(t, 'predicted_flex_strength_6m', 'predictedFlexStrength6m'),
    num(t, 'delta_strength_6m', 'deltaStrength6m')
  )

  const xCat = ['当前', '约6个月后']
  const grids = []
  const xAxes = []
  const yAxes = []
  const series = []

  const blocks = [
    { key: 'bmi', name: 'BMI', pair: bmi, color: '#1a5f7a', fmt: (v) => v.toFixed(2) },
    { key: 'run', name: '1000米（秒）', pair: run, color: '#c62828', fmt: (v) => v.toFixed(1) },
    { key: 'flex', name: '柔韧力量分', pair: flex, color: '#2e7d32', fmt: (v) => v.toFixed(2) },
  ].filter((b) => b.pair != null)

  const n = blocks.length || 1
  const padTop = 11
  const padBottom = 4
  const inner = 100 - padTop - padBottom
  const gap = 1.5
  const eachH = (inner - gap * (n - 1)) / n

  let topPct = padTop
  blocks.forEach((b, i) => {
    grids.push({
      left: '14%',
      right: '8%',
      top: `${topPct}%`,
      height: `${eachH}%`,
    })
    xAxes.push({
      type: 'category',
      gridIndex: i,
      data: xCat,
      axisLabel: { fontSize: 11 },
      axisTick: { alignWithLabel: true },
    })
    yAxes.push({
      type: 'value',
      gridIndex: i,
      name: b.name,
      nameLocation: 'middle',
      nameGap: 36,
      nameTextStyle: { fontSize: 11, fontWeight: 600, color: '#37474f' },
      scale: true,
      splitLine: { lineStyle: { type: 'dashed', opacity: 0.5 } },
      axisLabel: { fontSize: 10 },
    })
    series.push({
      name: b.name,
      type: 'line',
      xAxisIndex: i,
      yAxisIndex: i,
      data: [b.pair.cur, b.pair.pred],
      smooth: false,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { width: 2.5, color: b.color },
      itemStyle: { color: b.color },
      label: {
        show: true,
        position: 'top',
        formatter: (p) => b.fmt(p.value),
        fontSize: 10,
        color: '#455a64',
      },
      endLabel: { show: false },
    })
    topPct += eachH + gap
  })

  if (!blocks.length) {
    return {
      title: {
        text: '趋势数据不完整，无法绘制对比图',
        left: 'center',
        top: 'center',
        textStyle: { fontSize: 13, color: '#90a4ae' },
      },
    }
  }

  return {
    title: {
      text: '当前 vs 约6个月后（由预测值与 Δ 反推当前点）',
      left: 'center',
      top: '1%',
      textStyle: { fontSize: 13, fontWeight: 600, color: '#1a5f7a' },
    },
    grid: grids,
    xAxis: xAxes,
    yAxis: yAxes,
    series,
    tooltip: {
      trigger: 'axis',
      formatter(params) {
        if (!params?.length) return ''
        const p = params[0]
        const idx = p.dataIndex
        const lab = idx === 0 ? '当前（由预测值−Δ 反推）' : '约6个月后（预测）'
        return `${p.seriesName}<br/>${lab}<br/><strong>${p.value}</strong>`
      },
    },
  }
}

function render() {
  if (!hostRef.value || !props.trend) return
  if (!chart) {
    chart = echarts.init(hostRef.value)
  }
  chart.setOption(buildOption(props.trend), true)
}

function resize() {
  chart?.resize()
}

watch(
  () => props.trend,
  () => {
    render()
  },
  { deep: true }
)

onMounted(() => {
  render()
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  window.removeEventListener('resize', resize)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.trend-chart-host {
  width: 100%;
  height: 360px;
  min-height: 300px;
  margin-bottom: 1rem;
  background: #fafdfd;
  border: 1px solid #d5e8e4;
  border-radius: 12px;
  padding: 0.25rem;
}
</style>
