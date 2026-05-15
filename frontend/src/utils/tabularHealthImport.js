/**
 * 将 Excel/CSV 首行表头 + 数据行映射为后端 HealthRowDto 结构（camelCase）。
 * 支持英文列名与项目内 processed_micro.csv 中文表头。
 */

import * as XLSX from 'xlsx'

/** @type {Record<string, string[]>} 目标字段 -> 允许的表头别名（含中文） */
const FIELD_ALIASES = {
  studentNo: ['studentNo', '学号', 'student_no'],
  college: ['college', '学院'],
  classLabel: ['classLabel', '班级', '行政班', 'class_label', '班级名称'],
  classNo: ['classNo', '班号', 'class_no'],
  fullName: ['fullName', '姓名', 'full_name', 'name'],
  gender: ['gender', '性别'],
  heightCm: ['heightCm', '身高', 'height_cm', '身高cm', 'heightCM'],
  weightKg: ['weightKg', '体重', 'weight_kg', '体重kg'],
  bmi: ['bmi', 'BMI'],
  vitalCapacityMl: ['vitalCapacityMl', '肺活量', 'vital_capacity_ml'],
  run1000mRaw: ['run1000mRaw', '1000米', 'run_1000m_raw', 'run1000m', '1000米成绩'],
  run1000mSeconds: ['run1000mSeconds', 'run_1000m_seconds', '1000米秒', 'run1000m_sec'],
  flexStrengthScore: ['flexStrengthScore', '柔韧力量类项目成绩', 'flex_strength_score', '柔韧'],
  speedAgilityScore: ['speedAgilityScore', '速度灵巧类项目成绩', 'speed_agility_score', '速度灵巧'],
  measureDate: ['measureDate', '体测日期', 'measure_date', '日期', 'testDate'],
  sourceBatch: ['sourceBatch', 'source_batch', '批次'],
}

/** 去掉 UTF-8 BOM 等，避免首列名为「﻿班号」时匹配失败 */
function trimKey(k) {
  return String(k).replace(/^\uFEFF/, '').replace(/^\uFFFE/, '').trim()
}

/**
 * @param {Record<string, unknown>} row
 * @param {string[]} aliases
 */
function pick(row, aliases) {
  const keys = Object.keys(row)
  for (const a of aliases) {
    const low = trimKey(a).toLowerCase()
    const orig = keys.find((k) => trimKey(k).toLowerCase() === low)
    if (orig == null) continue
    const v = row[orig]
    if (v !== '' && v != null) return v
  }
  return undefined
}

function toFiniteNumber(v, field) {
  if (v === '' || v == null) throw new Error(`${field} 为空`)
  const n = Number(v)
  if (!Number.isFinite(n)) throw new Error(`${field} 非数字: ${v}`)
  return n
}

function toInt(v, field) {
  return Math.round(toFiniteNumber(v, field))
}

function toBigDecimal(v, field) {
  const n = toFiniteNumber(v, field)
  return Number.isInteger(n) ? n : Math.round(n * 10000) / 10000
}

/** Excel 序列日期 -> yyyy-MM-dd（1900 日期系） */
function excelSerialToIsoDate(serial) {
  if (typeof serial !== 'number' || !Number.isFinite(serial)) return undefined
  const utcMs = Math.round((serial - 25569) * 86400 * 1000)
  const d = new Date(utcMs)
  if (Number.isNaN(d.getTime())) return undefined
  return d.toISOString().slice(0, 10)
}

function coerceMeasureDate(v) {
  if (v === '' || v == null) return undefined
  if (typeof v === 'number' && Number.isFinite(v)) {
    const iso = excelSerialToIsoDate(v)
    if (iso) return iso
  }
  const s = String(v).trim()
  const m = s.match(/^(\d{4})[-/](\d{1,2})[-/](\d{1,2})/)
  if (m) {
    const y = m[1]
    const mo = String(m[2]).padStart(2, '0')
    const da = String(m[3]).padStart(2, '0')
    return `${y}-${mo}-${da}`
  }
  return undefined
}

function parseSecondsFromRaw(raw) {
  if (raw == null || raw === '') return undefined
  const s = String(raw).trim()
  const m = s.match(/(\d+)\s*['′']\s*(\d+)/)
  if (m) return parseInt(m[1], 10) * 60 + parseInt(m[2], 10)
  const m2 = s.match(/^(\d+)\s*s$/i)
  if (m2) return parseInt(m2[1], 10)
  return undefined
}

/**
 * @param {Record<string, unknown>} raw 来自 sheet_to_json 的一行
 * @returns {Record<string, unknown>|null} null 表示跳过（空行）
 */
export function mapTabularRowToHealthDto(raw) {
  if (!raw || typeof raw !== 'object') return null
  const fullName = pick(raw, FIELD_ALIASES.fullName)
  const classNo = pick(raw, FIELD_ALIASES.classNo)
  if ((!fullName || String(fullName).trim() === '') && (classNo == null || classNo === '')) {
    return null
  }
  if (!fullName || String(fullName).trim() === '') {
    throw new Error('缺「姓名」')
  }
  if (classNo == null || classNo === '') {
    throw new Error('缺「班号」')
  }

  const gender = pick(raw, FIELD_ALIASES.gender)
  const heightCm = pick(raw, FIELD_ALIASES.heightCm)
  const weightKg = pick(raw, FIELD_ALIASES.weightKg)
  const bmi = pick(raw, FIELD_ALIASES.bmi)
  const vitalCapacityMl = pick(raw, FIELD_ALIASES.vitalCapacityMl)
  const flexStrengthScore = pick(raw, FIELD_ALIASES.flexStrengthScore)
  const speedAgilityScore = pick(raw, FIELD_ALIASES.speedAgilityScore)
  let run1000mRaw = pick(raw, FIELD_ALIASES.run1000mRaw)
  let run1000mSeconds = pick(raw, FIELD_ALIASES.run1000mSeconds)

  const out = {
    classNo: toInt(classNo, '班号'),
    fullName: String(fullName).trim(),
    gender: toInt(gender, '性别'),
    heightCm: toBigDecimal(heightCm, '身高(cm)'),
    weightKg: toBigDecimal(weightKg, '体重(kg)'),
    bmi: toBigDecimal(bmi, 'BMI'),
    vitalCapacityMl: toInt(vitalCapacityMl, '肺活量'),
    flexStrengthScore: toBigDecimal(flexStrengthScore, '柔韧力量分'),
    speedAgilityScore: toInt(speedAgilityScore, '速度灵巧分'),
  }

  if (run1000mRaw != null) out.run1000mRaw = String(run1000mRaw).trim()
  if (run1000mSeconds != null && run1000mSeconds !== '') {
    out.run1000mSeconds = toInt(run1000mSeconds, '1000米秒')
  }
  if (out.run1000mSeconds == null && out.run1000mRaw) {
    const parsed = parseSecondsFromRaw(out.run1000mRaw)
    if (parsed != null) out.run1000mSeconds = parsed
  }
  if (out.run1000mRaw == null) out.run1000mRaw = ''

  const md = pick(raw, FIELD_ALIASES.measureDate)
  const measureDate = coerceMeasureDate(md)
  if (measureDate) out.measureDate = measureDate

  const sb = pick(raw, FIELD_ALIASES.sourceBatch)
  if (sb != null && String(sb).trim() !== '') out.sourceBatch = String(sb).trim()

  const sno = pick(raw, FIELD_ALIASES.studentNo)
  if (sno != null && String(sno).trim() !== '') out.studentNo = String(sno).trim()

  const col = pick(raw, FIELD_ALIASES.college)
  if (col != null && String(col).trim() !== '') out.college = String(col).trim()

  const clab = pick(raw, FIELD_ALIASES.classLabel)
  if (clab != null && String(clab).trim() !== '') out.classLabel = String(clab).trim()

  return out
}

/**
 * CSV 若用 { type: 'array' } 会被当成二进制表，常解析为空，须按 UTF-8 文本再 read。
 * @param {ArrayBuffer} buf
 * @param {string} [fileName] 用于判断扩展名（含 .csv）
 * @returns {{ rows: object[], sheetName: string, skipped: { line: number, reason: string }[] }}
 */
export function workbookBufferToHealthRows(buf, fileName = '') {
  const lower = String(fileName).toLowerCase()
  let wb
  if (lower.endsWith('.csv')) {
    let text = new TextDecoder('utf-8').decode(buf)
    text = text.replace(/^\uFEFF/, '')
    wb = XLSX.read(text, { type: 'string', FS: ',' })
  } else {
    wb = XLSX.read(buf, { type: 'array' })
  }
  if (!wb.SheetNames?.length) {
    throw new Error('无法读取工作表（文件格式损坏或不是有效的表格/CSV）')
  }
  const sheetName = wb.SheetNames[0]
  const sheet = wb.Sheets[sheetName]
  const rawRows = XLSX.utils.sheet_to_json(sheet, { defval: '', raw: false })
  const rows = []
  const skipped = []
  rawRows.forEach((raw, i) => {
    const line = i + 2
    try {
      const dto = mapTabularRowToHealthDto(raw)
      if (dto) rows.push(dto)
      else skipped.push({ line, reason: '空行' })
    } catch (e) {
      skipped.push({ line, reason: e.message || String(e) })
    }
  })
  return { rows, sheetName, skipped }
}
