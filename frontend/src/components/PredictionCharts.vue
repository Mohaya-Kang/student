<template>
  <div class="charts">
    <div ref="radarRef" class="chart-box" />
    <div ref="barRef" class="chart-box" />
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  /** 雷达图各维得分 0-100 */
  radarDimensions: {
    type: Array,
    default: () => [
      { name: '有氧耐力', max: 100 },
      { name: '柔韧力量', max: 100 },
      { name: '速度灵巧', max: 100 },
      { name: '肺活量', max: 100 },
      { name: '体态BMI', max: 100 },
    ],
  },
  radarValues: {
    type: Array,
    default: () => [72, 68, 82, 75, 78],
  },
  /**
   * 柱状：各期体测对应的有氧能力预测指数（0~1）。
   * name 一般为 yyyy-MM；value 可为 null（无数据）；可选 measureDate、predictedLabel、source。
   */
  barSeries: {
    type: Array,
    default: () => [],
  },
})

const radarRef = ref(null)
const barRef = ref(null)
let chartRadar = null
let chartBar = null

function sourceHint(source) {
  if (source === 'CACHED') return '数据来源：已保存的预测记录'
  if (source === 'COMPUTED') return '数据来源：按该期体测即时估算（未写入数据库）'
  if (source === 'NONE') return '该期尚无预测结果'
  return ''
}

function buildBarOption() {
  const rows = props.barSeries || []
  if (!rows.length) {
    return {
      title: {
        text: '有氧能力指数（按体测期）',
        left: 'center',
        textStyle: { fontSize: 14, fontWeight: 600 },
      },
      graphic: [
        {
          type: 'text',
          left: 'center',
          top: '52%',
          style: {
            text: '暂无数据，请确认学生 ID 并已登录',
            fill: '#90a4ae',
            fontSize: 13,
          },
        },
      ],
      xAxis: { type: 'category', data: [] },
      yAxis: {
        type: 'value',
        min: 0,
        max: 1,
        name: '指数(0~1)',
        nameTextStyle: { fontSize: 11 },
      },
      series: [{ type: 'bar', data: [] }],
    }
  }

  const barValues = rows.map((x) => (x.value == null || Number.isNaN(x.value) ? '-' : x.value))

  return {
    title: {
      text: '有氧能力指数（按体测期）',
      left: 'center',
      textStyle: { fontSize: 14, fontWeight: 600 },
    },
    graphic: [],
    tooltip: {
      trigger: 'axis',
      formatter(p) {
        if (!p?.length) return ''
        const i = p[0].dataIndex
        const row = rows[i]
        if (!row) return ''
        const v = row.value
        const vText = v == null || Number.isNaN(v) ? '暂无' : Number(v).toFixed(3)
        const dateLine = row.measureDate ? `体测日：${row.measureDate}` : ''
        const labelLine = row.predictedLabel ? `标签：${row.predictedLabel}` : ''
        const src = sourceHint(row.source)
        return [
          `<strong>${row.name}</strong>`,
          dateLine,
          `有氧能力预测指数：${vText}`,
          labelLine,
          src,
        ]
          .filter(Boolean)
          .join('<br/>')
      },
    },
    xAxis: {
      type: 'category',
      data: rows.map((x) => x.name),
      axisLabel: { fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 1,
      name: '指数(0~1)',
      nameTextStyle: { fontSize: 11 },
    },
    series: [
      {
        type: 'bar',
        data: barValues,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#1a5f7a' },
            { offset: 1, color: '#57c5b6' },
          ]),
        },
      },
    ],
  }
}

function initCharts() {
  if (radarRef.value) {
    chartRadar = echarts.init(radarRef.value)
    chartRadar.setOption({
      title: { text: '综合体能（最近体测 → 0～100）', left: 'center', textStyle: { fontSize: 14, fontWeight: 600 } },
      tooltip: {},
      radar: {
        indicator: props.radarDimensions,
        radius: '62%',
      },
      series: [
        {
          type: 'radar',
          data: [{ value: props.radarValues, name: '得分', areaStyle: { opacity: 0.25 } }],
          lineStyle: { color: '#159895' },
          itemStyle: { color: '#159895' },
        },
      ],
    })
  }
  if (barRef.value) {
    chartBar = echarts.init(barRef.value)
    // replaceMerge：否则从「空态 graphic」切到有数据时，默认 merge 无法移除占位文字
    chartBar.setOption(buildBarOption(), { replaceMerge: ['graphic', 'title'] })
  }
}

function resize() {
  chartRadar?.resize()
  chartBar?.resize()
}

function updateCharts() {
  chartRadar?.setOption({
    radar: { indicator: props.radarDimensions },
    series: [{ data: [{ value: props.radarValues }] }],
  })
  chartBar?.setOption(buildBarOption(), { replaceMerge: ['graphic', 'title'] })
}

watch(
  () => [props.radarValues, props.barSeries, props.radarDimensions],
  () => {
    if (chartRadar && chartBar) updateCharts()
  },
  { deep: true }
)

onMounted(() => {
  initCharts()
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  window.removeEventListener('resize', resize)
  chartRadar?.dispose()
  chartBar?.dispose()
})
</script>

<style scoped>
.charts {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem;
}
.chart-box {
  height: 300px;
  min-width: 0;
  background: #fafdfd;
  border: 1px solid #d5e8e4;
  border-radius: 12px;
  padding: 0.35rem;
  box-sizing: border-box;
}
@media (max-width: 800px) {
  .charts {
    grid-template-columns: 1fr;
  }
}
</style>
