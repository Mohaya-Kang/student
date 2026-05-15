import http from './http'

/** 登录 POST /auth/login */
export function login(username, password) {
  return http.post('/auth/login', { username, password })
}

/** 注册 POST /auth/register */
export function register(payload) {
  return http.post('/auth/register', payload)
}

/** 体测批量同步 POST /data/sync */
export function syncHealthData(rows) {
  return http.post('/data/sync', { rows })
}

/** 触发预测 POST /predictions/run */
export function runPrediction(payload) {
  return http.post('/predictions/run', payload)
}

/** 查询预测 GET /predictions/:id */
export function getPrediction(id, studentId) {
  return http.get(`/predictions/${id}`, { params: { studentId } })
}

/** 预测流水 GET /predictions/history */
export function listPredictionHistory(studentId, limit = 50) {
  return http.get('/predictions/history', { params: { studentId, limit } })
}

/** 历史柱状图 GET /predictions/history-bars */
export function getPredictionHistoryBars(studentId, limit = 3, fillMissing = true) {
  return http.get('/predictions/history-bars', {
    params: { studentId, limit, fillMissing },
  })
}

/** 为最近若干期体测补写预测 POST /predictions/backfill-recent */
export function backfillRecentPredictions(studentId, limit = 12) {
  return http.post(
    `/predictions/backfill-recent?studentId=${encodeURIComponent(studentId)}&limit=${encodeURIComponent(limit)}`
  )
}

/** 推荐列表 GET /recommendations（后端按类型+标题去重，默认最多 12 条） */
export function listRecommendations(studentId, recommendType, limit = 12) {
  return http.get('/recommendations', {
    params: { studentId, recommendType, limit },
  })
}

/** 推荐规则模板库 GET /recommendation-rules（STUDENT：仅启用；ADMIN：全部） */
export function listRecommendationRules() {
  return http.get('/recommendation-rules')
}

/** 统计报表总览 GET /reports/overview?from=&to=（体测业务日，含边界；可只传一端） */
export function getReportOverview(params = {}) {
  return http.get('/reports/overview', { params })
}

/** 当前登录用户 GET /system/me */
export function getSystemMe() {
  return http.get('/system/me')
}

/** 系统只读参数 GET /system/info */
export function getSystemInfo() {
  return http.get('/system/info')
}

/** 操作日志分页 GET /system/operation-logs（辅导员/管理员） */
export function getOperationLogs(page = 0, size = 20) {
  return http.get('/system/operation-logs', { params: { page, size } })
}

/** 体测明细 CSV 下载 URL（需自行 fetch + Authorization，避免 axios 当 JSON 解析） */
export function buildReportExportDetailCsvUrl(from, to, college, classNo) {
  const base = import.meta.env.VITE_API_BASE || '/api/v1'
  const q = new URLSearchParams()
  if (from) q.set('from', from)
  if (to) q.set('to', to)
  const c = college != null ? String(college).trim() : ''
  if (c) q.set('college', c)
  if (classNo != null && classNo !== '' && !Number.isNaN(Number(classNo))) {
    q.set('classNo', String(Number(classNo)))
  }
  const qs = q.toString()
  return `${base}/reports/export-detail.csv${qs ? `?${qs}` : ''}`
}

/** 新建规则模板 POST /recommendation-rules（需 ADMIN） */
export function createRecommendationRule(payload) {
  return http.post('/recommendation-rules', payload)
}

/** 更新规则模板 PUT /recommendation-rules/:id（需 ADMIN） */
export function updateRecommendationRule(id, payload) {
  return http.put(`/recommendation-rules/${encodeURIComponent(id)}`, payload)
}

/** 删除规则模板 DELETE /recommendation-rules/:id（需 ADMIN） */
export function deleteRecommendationRule(id) {
  return http.delete(`/recommendation-rules/${encodeURIComponent(id)}`)
}

/** 学生画像 GET /students/:id/profile（内部主键，兼容旧链接） */
export function getStudentProfile(id) {
  return http.get(`/students/${id}/profile`)
}

/** 学生画像 GET /students/no/:studentNo/profile */
export function getStudentProfileByStudentNo(studentNo) {
  const enc = encodeURIComponent(String(studentNo ?? '').trim())
  return http.get(`/students/no/${enc}/profile`)
}

/** 体测记录 GET /students/no/:studentNo/health-records */
export function getStudentHealthRecordsByStudentNo(studentNo) {
  const enc = encodeURIComponent(String(studentNo ?? '').trim())
  return http.get(`/students/no/${enc}/health-records`)
}

/** 学生分页目录 GET /students */
export function listStudents(params) {
  return http.get('/students', { params })
}

/** 某学生体测记录列表 GET /students/:id/health-records */
export function getStudentHealthRecords(studentId) {
  return http.get(`/students/${studentId}/health-records`)
}

/** 趋势预测 POST /trends/run */
export function runTrendPrediction(payload) {
  return http.post('/trends/run', payload)
}

/** 最近一次趋势 GET /trends/latest?studentId= */
export function getLatestTrend(studentId) {
  return http.get('/trends/latest', { params: { studentId } })
}
