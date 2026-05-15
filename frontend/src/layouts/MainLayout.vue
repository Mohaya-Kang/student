<template>
  <div class="app-layout">
    <aside class="aside" aria-label="主导航">
      <div class="aside__brand">
        <RouterLink to="/workspace" class="aside__title">大学生健康预测</RouterLink>
        <p class="aside__sub">体测 · 预测 · 推荐</p>
      </div>
      <nav class="aside__nav">
        <RouterLink
          to="/workspace"
          class="aside-link"
          :class="{ 'aside-link--active': isWorkspaceNavActive }"
        >
          健康工作台
        </RouterLink>
        <RouterLink
          v-if="isStaff"
          to="/students"
          class="aside-link"
          active-class="aside-link--active"
        >
          学生与班级
        </RouterLink>
        <div v-if="isStaff" class="aside-nav-group">
          <div class="aside-nav-group__label">体测数据</div>
          <RouterLink
            to="/data"
            class="aside-link aside-link--sub"
            :class="{ 'aside-link--active': route.path === '/data' }"
          >
            总览
          </RouterLink>
          <RouterLink
            to="/data/import"
            class="aside-link aside-link--sub"
            :class="{ 'aside-link--active': route.path === '/data/import' }"
          >
            批量导入
          </RouterLink>
        </div>
        <RouterLink
          v-if="isStaff"
          to="/predictions"
          class="aside-link"
          active-class="aside-link--active"
        >
          预测与任务
        </RouterLink>
        <RouterLink
          v-if="isStaff"
          to="/recommendations/rules"
          class="aside-link"
          active-class="aside-link--active"
        >
          推荐与规则
        </RouterLink>
        <RouterLink
          v-if="isStaff"
          to="/reports"
          class="aside-link"
          active-class="aside-link--active"
        >
          统计报表
        </RouterLink>
        <RouterLink to="/system" class="aside-link" active-class="aside-link--active">
          系统与用户
        </RouterLink>
      </nav>
      <div v-if="!isStudent" class="aside__footer">
        <p v-if="displayName" class="aside__user">
          {{ displayName }}<span v-if="roleLabel"> · {{ roleLabel }}</span>
        </p>
        <button
          type="button"
          class="aside-link aside-link--ghost aside-link--btn"
          @click="switchAccount"
        >
          登录 / 切换账号
        </button>
      </div>
    </aside>
    <div class="app-layout__body">
      <RouterView />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

/** 已登录时 RouterLink 到 /login 会被全局守卫立即打回工作台，故先清令牌再跳转 */
function switchAccount() {
  try {
    localStorage.removeItem('access_token')
    localStorage.removeItem('user_role')
    localStorage.removeItem('user_name')
    localStorage.removeItem('user_student_no')
  } catch {
    /* ignore */
  }
  router.push('/login')
}
const sessionRole = ref('')
const displayName = ref('')

function readSession() {
  sessionRole.value = localStorage.getItem('user_role') || ''
  displayName.value = localStorage.getItem('user_name') || ''
}

onMounted(readSession)
watch(() => route.fullPath, readSession)

const isStaff = computed(() => sessionRole.value === 'ADMIN' || sessionRole.value === 'COUNSELOR')
const isStudent = computed(() => sessionRole.value === 'STUDENT')
const roleLabel = computed(() => {
  const r = sessionRole.value
  if (r === 'ADMIN') return '管理员'
  if (r === 'COUNSELOR') return '辅导员'
  if (r === 'STUDENT') return '学生'
  return r || ''
})

/** 工作台总览或某生 /workspace 子路由 */
const isWorkspaceNavActive = computed(() => {
  if (route.path === '/workspace') return true
  return /^\/students\/[^/]+\/workspace$/.test(route.path)
})
</script>

<style scoped>
.app-layout {
  min-height: 100vh;
  background: var(--color-page);
  --aside-width: 220px;
}
.aside {
  position: fixed;
  top: 0;
  left: 0;
  z-index: 100;
  width: var(--aside-width);
  height: 100vh;
  height: 100dvh;
  overflow-x: hidden;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  background: linear-gradient(180deg, #164f63 0%, #1a5f7a 55%, #135a6e 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  padding: 1.1rem 0.9rem;
  box-shadow: 4px 0 24px rgba(22, 79, 99, 0.12);
}
.aside__brand {
  margin-bottom: 1.25rem;
  padding: 0 0.35rem;
}
.aside__title {
  font-size: 1rem;
  font-weight: 700;
  color: #fff;
  text-decoration: none;
  letter-spacing: -0.02em;
  line-height: 1.35;
  display: block;
}
.aside__title:hover {
  opacity: 0.92;
}
.aside__sub {
  margin: 0.35rem 0 0;
  font-size: 0.72rem;
  opacity: 0.85;
  font-weight: 400;
}
.aside__nav {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  flex: 1;
}
.aside-nav-group {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  margin-bottom: 0.15rem;
}
.aside-nav-group__label {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.55);
  padding: 0.35rem 0.75rem 0.15rem;
}
.aside-link--sub {
  font-size: 0.8125rem;
  font-weight: 600;
  padding-left: 1rem;
  margin-left: 0.25rem;
  border-left: 2px solid rgba(255, 255, 255, 0.2);
  border-radius: 0 10px 10px 0;
}
.aside-link {
  display: block;
  padding: 0.55rem 0.75rem;
  border-radius: 10px;
  font-size: 0.875rem;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.9);
  text-decoration: none;
  transition: background 0.15s ease;
}
.aside-link:hover {
  background: rgba(255, 255, 255, 0.1);
}
.aside-link--active {
  background: rgba(255, 255, 255, 0.22);
  border: 1px solid rgba(255, 255, 255, 0.28);
}
.aside-link--ghost {
  font-weight: 500;
  font-size: 0.8125rem;
  opacity: 0.88;
}
.aside-link--btn {
  border: none;
  background: transparent;
  width: 100%;
  text-align: left;
  cursor: pointer;
  font: inherit;
}
.aside__footer {
  padding-top: 0.75rem;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
}
.aside__user {
  margin: 0 0 0.5rem;
  padding: 0 0.35rem;
  font-size: 0.72rem;
  line-height: 1.4;
  color: rgba(255, 255, 255, 0.82);
  word-break: break-all;
}
.app-layout__body {
  margin-left: var(--aside-width);
  min-width: 0;
  min-height: 100vh;
}
</style>
