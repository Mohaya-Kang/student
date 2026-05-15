<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">健康工作台</h1>
      <p class="page-head__lead">
        <template v-if="isStaff">
          在此进入<strong>单生体质预测、半年趋势与个性化推荐</strong>。请先在下方输入学号，或到「学生与班级」从列表打开；进入后请先点「同步画像」再使用预测与图表。
        </template>
        <template v-else>
          学生账号仅可查看<strong>本人</strong>的体质预测与推荐。请使用下方学号进入工作台（一般已自动填入你的学号）；进入后请先点「同步画像」。
        </template>
      </p>
    </header>

    <p v-if="route.query.needbind === '1'" class="muted banner-warn">
      当前账号未关联学生档案，无法进入工作台。请联系管理员绑定或改用已关联学号的账号登录。
    </p>
    <p v-if="route.query.noaccess === '1'" class="muted banner-warn">
      当前角色无权访问该页面，已从菜单中隐藏相关入口。
    </p>

    <div class="hub-grid">
      <section class="card hub-card">
        <header class="card-header">
          <h2>按学号进入</h2>
          <p class="section-sub">与花名册一致；系统将打开该生的工作台页面（画像、雷达、预测、推荐）。</p>
        </header>
        <div class="hub-form">
          <label class="field-label-inline hub-form__row">
            <span class="field-label-text">学号</span>
            <input
              v-model.trim="studentNo"
              type="text"
              class="inp inp--no"
              placeholder="如 202101001"
              @keyup.enter="goWorkspace"
            />
          </label>
          <button type="button" class="btn btn-primary" @click="goWorkspace">进入工作台</button>
        </div>
        <p v-if="localHint" class="muted hub-card__hint">{{ localHint }}</p>
      </section>

      <section v-if="isStaff" class="card hub-card">
        <header class="card-header">
          <h2>从学生列表进入</h2>
          <p class="section-sub">按班号、学院或关键字筛选后，点击某一行的「健康工作台」。</p>
        </header>
        <RouterLink to="/students" class="btn btn-ghost">打开学生与班级</RouterLink>
      </section>

      <section v-if="isStaff" class="card hub-card hub-card--wide">
        <header class="card-header">
          <h2>相关入口</h2>
          <p class="section-sub">数据与任务与当前工作台使用同一套后端能力。</p>
        </header>
        <div class="hub-actions">
          <RouterLink to="/data" class="btn btn-ghost">体测数据</RouterLink>
          <RouterLink to="/predictions" class="btn btn-ghost">预测与任务</RouterLink>
          <RouterLink to="/recommendations/rules" class="btn btn-ghost">推荐与规则</RouterLink>
          <RouterLink to="/reports" class="btn btn-ghost">统计报表</RouterLink>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const LAST_NO_KEY = 'health_last_student_no'

const router = useRouter()
const route = useRoute()
const studentNo = ref('')
const localHint = ref('')

const isStaff = computed(() => {
  const r = localStorage.getItem('user_role')
  return r === 'ADMIN' || r === 'COUNSELOR'
})

function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

function goWorkspace() {
  localHint.value = ''
  const no = studentNo.value.trim()
  if (!no) {
    localHint.value = '请先填写学号。'
    return
  }
  try {
    localStorage.setItem(LAST_NO_KEY, no)
  } catch {
    /* ignore */
  }
  router.push(`/students/${pathSeg(no)}/workspace`)
}

onMounted(() => {
  try {
    const own = (localStorage.getItem('user_student_no') || '').trim()
    if (own) {
      studentNo.value = own
      return
    }
    const saved = localStorage.getItem(LAST_NO_KEY)
    if (saved && !studentNo.value) {
      studentNo.value = saved
    }
  } catch {
    /* ignore */
  }
})
</script>

<style scoped>
.page-head {
  margin-bottom: 1.25rem;
}
.page-head__title {
  margin: 0;
  font-size: 1.35rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}
.page-head__lead {
  margin: 0.5rem 0 0;
  font-size: 0.9rem;
  color: var(--color-muted);
  max-width: 46rem;
  line-height: 1.55;
}
.hub-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(17rem, 1fr));
  gap: 1rem;
}
.hub-card--wide {
  grid-column: 1 / -1;
}
@media (min-width: 720px) {
  .hub-card--wide {
    grid-column: span 2;
  }
}
.hub-card__hint {
  margin: 0 0 0.75rem;
  font-size: 0.8125rem;
}
.hub-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0.65rem 0.75rem;
  align-items: flex-end;
  margin-bottom: 0.25rem;
}
.hub-form__row {
  flex: 1;
  min-width: 12rem;
}
.inp--no {
  min-width: 10rem;
  width: 100%;
  max-width: 16rem;
}
.hub-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}
.banner-warn {
  margin: 0 0 1rem;
  padding: 0.5rem 0.65rem;
  border-radius: 8px;
  background: rgba(198, 40, 40, 0.08);
  border: 1px solid rgba(198, 40, 40, 0.2);
  max-width: 46rem;
  line-height: 1.5;
}
</style>
