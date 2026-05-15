import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'
import Home from '../views/Home.vue'
import Login from '../views/Login.vue'
import StudentListView from '../views/StudentListView.vue'
import HealthRecordsView from '../views/HealthRecordsView.vue'
import DataImportView from '../views/DataImportView.vue'
import HealthDataHubView from '../views/HealthDataHubView.vue'
import WorkspaceHubView from '../views/WorkspaceHubView.vue'
import PredictionTasksView from '../views/PredictionTasksView.vue'
import RecommendRulesView from '../views/RecommendRulesView.vue'
import ReportsView from '../views/ReportsView.vue'
import SystemView from '../views/SystemView.vue'

const STAFF_ROLES = ['ADMIN', 'COUNSELOR']

function guardStudentOwnStudentNo(to, from, next, redirectSuffix) {
  const role = localStorage.getItem('user_role') || ''
  // 未登录时 localStorage 无 role，不能当作「教职工」放行，须先由全局守卫拦到登录页
  if (role !== 'STUDENT') {
    next()
    return
  }
  const own = (localStorage.getItem('user_student_no') || '').trim()
  if (!own) {
    next({ path: '/workspace', query: { needbind: '1' } })
    return
  }
  const param = decodeURIComponent(String(to.params.studentNo || '')).trim()
  if (param !== own) {
    next({ path: `/students/${encodeURIComponent(own)}${redirectSuffix}`, replace: true })
    return
  }
  next()
}

const routes = [
  { path: '/login', name: 'login', component: Login, meta: { title: '登录', plain: true } },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', redirect: '/workspace' },
      { path: 'workspace', name: 'workspace-hub', component: WorkspaceHubView, meta: { title: '工作台首页' } },
      {
        path: 'students',
        name: 'students',
        component: StudentListView,
        meta: { title: '学生与班级', roles: STAFF_ROLES },
      },
      {
        path: 'students/:studentNo/workspace',
        name: 'student-workspace',
        component: Home,
        meta: { title: '健康工作台' },
        beforeEnter(to, from, next) {
          guardStudentOwnStudentNo(to, from, next, '/workspace')
        },
      },
      {
        path: 'students/:studentNo/records',
        name: 'student-records',
        component: HealthRecordsView,
        meta: { title: '体测记录' },
        beforeEnter(to, from, next) {
          guardStudentOwnStudentNo(to, from, next, '/records')
        },
      },
      {
        path: 'data/import',
        name: 'data-import',
        component: DataImportView,
        meta: { title: '体测数据 · 批量导入', roles: STAFF_ROLES },
      },
      { path: 'data', name: 'health-data-hub', component: HealthDataHubView, meta: { title: '体测数据' } },
      {
        path: 'predictions',
        name: 'prediction-tasks',
        component: PredictionTasksView,
        meta: { title: '预测与任务' },
      },
      {
        path: 'recommendations/rules',
        name: 'recommendation-rules',
        component: RecommendRulesView,
        meta: { title: '推荐与规则' },
      },
      {
        path: 'reports',
        name: 'reports',
        component: ReportsView,
        meta: { title: '统计报表', roles: STAFF_ROLES },
      },
      { path: 'system', name: 'system', component: SystemView, meta: { title: '系统与用户' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

function safeRedirectPath(raw) {
  if (typeof raw !== 'string' || !raw.startsWith('/') || raw.startsWith('//')) {
    return null
  }
  return raw
}

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('access_token')
  const onLogin = to.name === 'login'

  if (!token && !onLogin) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  if (token && onLogin) {
    const r = safeRedirectPath(String(to.query.redirect || ''))
    if (r) {
      next(r)
    } else {
      const role = localStorage.getItem('user_role')
      const own = (localStorage.getItem('user_student_no') || '').trim()
      if (role === 'STUDENT' && own) {
        next({ path: `/students/${encodeURIComponent(own)}/workspace`, replace: true })
      } else {
        next({ path: '/workspace' })
      }
    }
    return
  }

  // 学生：跳过「按学号进入」中间页，直接进入本人工作台
  if (token && to.name === 'workspace-hub') {
    const role = localStorage.getItem('user_role') || ''
    const own = (localStorage.getItem('user_student_no') || '').trim()
    if (role === 'STUDENT' && own) {
      next({ path: `/students/${encodeURIComponent(own)}/workspace`, replace: true })
      return
    }
  }

  // 学生：不可使用体测数据总览、预测与任务、推荐与规则（仅教职工菜单）
  if (token) {
    const r = localStorage.getItem('user_role') || ''
    if (r === 'STUDENT') {
      const p = to.path
      if (
        p === '/data' ||
        p.startsWith('/data/') ||
        p === '/predictions' ||
        p.startsWith('/predictions/') ||
        p === '/recommendations/rules' ||
        p.startsWith('/recommendations/')
      ) {
        next({ path: '/workspace', query: { noaccess: '1' }, replace: true })
        return
      }
    }
  }

  const role = localStorage.getItem('user_role') || ''
  const blocked = to.matched.find((m) => m.meta.roles)
  if (blocked?.meta.roles?.length && !blocked.meta.roles.includes(role)) {
    next({ path: '/workspace', query: { noaccess: '1' } })
    return
  }
  next()
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 健康系统` : '健康系统'
})

export default router
