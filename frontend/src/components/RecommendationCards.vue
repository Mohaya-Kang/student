<template>
  <div class="rec-list">
    <p v-if="items.length" class="rec-score-hint">
      下方「推荐强度」由规则与体测/趋势结果综合标注，表示系统对该条建议的强调程度，<strong>不是</strong>与个人画像的「匹配相似度」。
    </p>
    <article
      v-for="(item, i) in items"
      :key="item.id || i"
      class="rec-card"
      :class="'p-' + (item.priority || 5)"
    >
      <div class="rec-head">
        <div class="rec-badges">
          <span class="badge">{{ typeLabel(item.recommendType) }}</span>
          <span v-if="profileType(item)" class="badge badge--profile">{{ profileType(item) }}</span>
          <span v-if="isTrendItem(item)" class="badge badge--trend">趋势</span>
        </div>
        <h3 class="rec-title">{{ item.title }}</h3>
      </div>
      <p class="rec-body">{{ truncate(humanizeRecommendationContent(item.content), 320) }}</p>
      <p v-if="recommendationReason(item)" class="rec-reason">
        推荐原因：{{ recommendationReason(item) }}
      </p>
      <div class="rec-foot">
        <span v-if="item.score != null" class="rec-score">推荐强度 {{ (item.score * 100).toFixed(0) }}%</span>
        <time class="rec-time" :datetime="item.createdAt">{{ formatTime(item.createdAt) }}</time>
      </div>
    </article>
    <p v-if="!items.length" class="rec-empty">暂无推荐。请先登录，并完成一次「预测最新体测」或「生成趋势分析」。</p>
  </div>
</template>

<script setup>
defineProps({
  items: { type: Array, default: () => [] },
})

function typeLabel(t) {
  const m = {
    exercise: '运动',
    diet: '饮食',
    habit: '习惯',
    mental: '心理',
    trend_exercise: '趋势 · 运动',
    trend_diet: '趋势 · 饮食',
    trend_risk: '趋势 · 关注',
    trend_intensity: '趋势 · 强度',
    trend_other: '趋势',
  }
  return m[t] || t || '推荐'
}

function metaOf(item) {
  if (!item?.metaJson) return null
  if (typeof item.metaJson === 'object') return item.metaJson
  try {
    return JSON.parse(item.metaJson)
  } catch {
    return null
  }
}

function isTrendItem(item) {
  return metaOf(item)?.source === 'trend_6m'
}

function profileType(item) {
  return metaOf(item)?.profile_type || ''
}

function recommendationReason(item) {
  return metaOf(item)?.reason || ''
}

function truncate(s, n) {
  if (!s) return ''
  const t = String(s).replace(/\s+/g, ' ')
  return t.length > n ? t.slice(0, n) + '…' : t
}

/** 兼容历史数据：后端曾把计划以 JSON 字符串写入 content */
function humanizeRecommendationContent(raw) {
  if (raw == null || typeof raw !== 'string') return raw ?? ''
  const t = raw.trim()
  if (!t.startsWith('{')) return raw
  try {
    const o = JSON.parse(t)
    if (Array.isArray(o.daily_outline)) {
      const lines = []
      if (o.title) lines.push(String(o.title))
      for (const row of o.daily_outline) {
        if (!row || typeof row !== 'object') continue
        const head = [row.day, row.activity].filter(Boolean).join('：')
        let line = head ? `· ${head}` : '·'
        if (row.duration_min != null) line += `，约 ${row.duration_min} 分钟`
        if (row.note) line += `。${row.note}`
        lines.push(line)
      }
      if (o.warmup) lines.push(`热身：${o.warmup}`)
      if (o.cooldown) lines.push(`放松：${o.cooldown}`)
      return lines.join('\n')
    }
    const dietOrder = [
      ['breakfast', '早餐'],
      ['lunch', '午餐'],
      ['dinner', '晚餐'],
      ['snack', '加餐'],
      ['hydration', '饮水'],
      ['note', '提示'],
    ]
    if (dietOrder.some(([k]) => o[k])) {
      return dietOrder
        .filter(([k]) => o[k])
        .map(([k, lab]) => `${lab}：${o[k]}`)
        .join('\n')
    }
    const habitMap = { sleep: '睡眠', screen: '屏幕与蓝光', steps: '日常活动' }
    const hk = ['sleep', 'screen', 'steps'].filter((k) => o[k])
    if (hk.length) {
      return hk.map((k) => `· ${habitMap[k] || k}：${o[k]}`).join('\n')
    }
    if (o.daily || o.stretch) {
      const lines = []
      if (o.daily) lines.push(`· 活动建议：${o.daily}`)
      if (o.stretch) lines.push(`· 久坐与放松：${o.stretch}`)
      return lines.join('\n')
    }
  } catch {
    return raw
  }
  return raw
}

function formatTime(t) {
  if (!t) return ''
  try {
    return new Date(t).toLocaleString('zh-CN', {
      year: 'numeric',
      month: 'numeric',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return t
  }
}
</script>

<style scoped>
.rec-list {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}
.rec-score-hint {
  margin: 0 0 0.25rem;
  padding: 0.55rem 0.75rem;
  font-size: 0.75rem;
  line-height: 1.5;
  color: #607d8b;
  background: #f5f9f8;
  border: 1px solid #e0ece9;
  border-radius: 10px;
}
.rec-score-hint strong {
  color: #455a64;
  font-weight: 700;
}
.rec-card {
  border: 1px solid #d5e8e4;
  border-left: 4px solid #159895;
  padding: 0.85rem 1rem 0.95rem;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 10px rgba(26, 95, 122, 0.06);
}
.rec-card.p-8,
.rec-card.p-7 {
  border-left-color: #c62828;
  background: linear-gradient(90deg, rgba(198, 40, 40, 0.04), #fff 12%);
}
.rec-head {
  margin-bottom: 0.5rem;
}
.rec-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-bottom: 0.4rem;
}
.badge {
  font-size: 0.68rem;
  font-weight: 700;
  padding: 0.12rem 0.5rem;
  background: #e8f4f3;
  color: #1a5f7a;
  border-radius: 999px;
  letter-spacing: 0.02em;
}
.badge--trend {
  background: #e8f5e9;
  color: #2e7d32;
}
.badge--profile {
  background: #fff3e0;
  color: #b26a00;
}
.rec-title {
  margin: 0;
  font-size: 0.98rem;
  font-weight: 700;
  color: #1c2b33;
  line-height: 1.35;
}
.rec-body {
  margin: 0;
  font-size: 0.875rem;
  line-height: 1.55;
  color: #37474f;
  white-space: pre-wrap;
}
.rec-reason {
  margin: 0.55rem 0 0;
  padding: 0.55rem 0.65rem;
  font-size: 0.78rem;
  line-height: 1.5;
  color: #455a64;
  background: #fbfaf6;
  border: 1px solid #eee4c8;
  border-radius: 8px;
}
.rec-foot {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: baseline;
  gap: 0.35rem;
  margin-top: 0.65rem;
  padding-top: 0.55rem;
  border-top: 1px solid #eceff1;
  font-size: 0.74rem;
}
.rec-score {
  font-weight: 700;
  color: #159895;
}
.rec-time {
  color: #90a4ae;
}
.rec-empty {
  margin: 0;
  padding: 1.25rem 1rem;
  text-align: center;
  font-size: 0.875rem;
  color: #78909c;
  background: #fafdfd;
  border: 1px dashed #cfd8dc;
  border-radius: 12px;
}
</style>
