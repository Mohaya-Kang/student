/**
 * 将「最近一条体测」画像字段映射为雷达五维 0～100。
 * 规则参考《国家学生体质健康标准》大学段常见区间，做分段线性插值，便于答辩展示，非官方体测换算分。
 *
 * 五维顺序须与 PredictionCharts 中 radarDimensions 一致：
 * 有氧耐力、柔韧力量、速度灵巧、肺活量、体态 BMI
 */

function clamp(n, lo, hi) {
  return Math.max(lo, Math.min(hi, n))
}

/** @param {unknown} run1000mDisplay @param {unknown} run1000mSeconds */
export function parseRun1000Seconds(run1000mDisplay, run1000mSeconds) {
  const sec = Number(run1000mSeconds)
  if (Number.isFinite(sec) && sec > 0) return sec
  if (run1000mDisplay == null || run1000mDisplay === '' || run1000mDisplay === '—') return null
  const str = String(run1000mDisplay).trim()
  const m1 = str.match(/(\d+)\s*['\u2019]\s*(\d+)/)
  if (m1) return parseInt(m1[1], 10) * 60 + parseInt(m1[2], 10)
  const m2 = str.match(/^(\d+(?:\.\d+)?)\s*s$/i)
  if (m2) return Math.round(Number(m2[1]))
  return null
}

function linearPiecewise(xs, ys, x) {
  if (xs.length !== ys.length || xs.length < 2) return 0
  if (x <= xs[0]) return ys[0]
  for (let i = 0; i < xs.length - 1; i++) {
    if (x <= xs[i + 1]) {
      const t = (x - xs[i]) / (xs[i + 1] - xs[i])
      return ys[i] + t * (ys[i + 1] - ys[i])
    }
  }
  return ys[ys.length - 1]
}

/** 1000 米：秒数越少越好 */
function scoreAerobic(runSeconds, gender) {
  if (runSeconds == null || !Number.isFinite(runSeconds) || runSeconds <= 0) return null
  const isFemale = gender === 2
  const good = isFemale ? 228 : 208
  const bad = isFemale ? 338 : 318
  if (runSeconds <= good) return 100
  if (runSeconds >= bad) return 0
  return ((bad - runSeconds) / (bad - good)) * 100
}

/** 坐位体前屈（cm）：越大越好；男女达标区间不同 */
function scoreFlexibility(flexCm, gender) {
  if (!Number.isFinite(flexCm)) return null
  const isFemale = gender === 2
  if (isFemale) {
    const lo = -0.5
    const hi = 24
    return clamp(((flexCm - lo) / (hi - lo)) * 100, 0, 100)
  }
  const lo = -4
  const hi = 21
  return clamp(((flexCm - lo) / (hi - lo)) * 100, 0, 100)
}

/** 速度灵巧：库中为综合得分，越大越好（与种子数据正相关） */
function scoreSpeedAgility(raw) {
  if (!Number.isFinite(raw)) return null
  const lo = 165
  const hi = 255
  return clamp(((raw - lo) / (hi - lo)) * 100, 0, 100)
}

/** 肺活量 ml：越大越好 */
function scoreVitalCapacity(ml, gender) {
  if (!Number.isFinite(ml) || ml <= 0) return null
  const isFemale = gender === 2
  if (isFemale) {
    const poor = 2000
    const great = 3900
    return clamp(((ml - poor) / (great - poor)) * 100, 0, 100)
  }
  const poor = 2900
  const great = 5100
  return clamp(((ml - poor) / (great - poor)) * 100, 0, 100)
}

/** BMI：接近正常中段得分高，过轻/过重递减 */
function scoreBmiPosture(bmi) {
  if (!Number.isFinite(bmi)) return null
  const xs = [15, 17, 18.5, 20, 21.5, 23.5, 25, 27, 29, 32, 36]
  const ys = [28, 45, 72, 88, 100, 98, 82, 62, 45, 28, 12]
  return clamp(linearPiecewise(xs, ys, bmi), 0, 100)
}

const NEUTRAL = 50

function toNumOrNull(v) {
  if (v == null || v === '') return null
  const n = Number(v)
  return Number.isFinite(n) ? n : null
}

/**
 * @param {Record<string, unknown>} profile 与 mapProfileVo 输出一致，可含 gender、bmi、vitalCapacity、flex、speed、run1000m、run1000mSeconds
 * @returns {{ values: number[], hasHealthRecord: boolean }}
 */
export function computeRadarValues(profile) {
  if (!profile || typeof profile !== 'object') {
    return { values: [NEUTRAL, NEUTRAL, NEUTRAL, NEUTRAL, NEUTRAL], hasHealthRecord: false }
  }
  const gender = profile.gender === 2 ? 2 : 1
  const sec = parseRun1000Seconds(profile.run1000m, profile.run1000mSeconds)
  const bmi = toNumOrNull(profile.bmi)
  const vital = toNumOrNull(profile.vitalCapacity)
  const flex = toNumOrNull(profile.flex)
  const speed = toNumOrNull(profile.speed)

  const aerobic = scoreAerobic(sec, gender)
  const flexSc = flex == null ? null : scoreFlexibility(flex, gender)
  const speedSc = speed == null ? null : scoreSpeedAgility(speed)
  const vitalSc = vital == null ? null : scoreVitalCapacity(vital, gender)
  const bmiSc = bmi == null ? null : scoreBmiPosture(bmi)

  const dims = [aerobic, flexSc, speedSc, vitalSc, bmiSc]
  const hasHealthRecord = dims.some((x) => x != null)
  const values = dims.map((x) => {
    if (x == null) return NEUTRAL
    return Math.round(clamp(x, 0, 100))
  })
  return { values, hasHealthRecord }
}
