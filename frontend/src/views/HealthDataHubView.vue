<template>
  <div class="layout-inner">
    <header class="page-head">
      <h1 class="page-head__title">体测数据</h1>
      <p class="page-head__lead">
        在此完成<strong>数据进入</strong>（批量导入）与<strong>按人核对</strong>（体测时间线）的闭环：导入写入库后，可用学号查看该生各期明细，再回到健康工作台做预测与推荐。
      </p>
    </header>

    <div class="hub-grid">
      <section v-if="isStaff" class="card hub-card">
        <header class="card-header">
          <h2>批量导入</h2>
          <p class="section-sub">上传 Excel / CSV，按学号或班号+姓名匹配并写入体测记录。</p>
        </header>
        <p class="muted hub-card__hint">适合学期初集中导入；导入后建议抽查下方「按学号查看」是否与学校表一致。</p>
        <RouterLink to="/data/import" class="btn btn-primary">前往体测导入</RouterLink>
      </section>

      <section class="card hub-card">
        <header class="card-header">
          <h2>按学号查看记录</h2>
          <p class="section-sub">打开该生的体测时间线（按测量日期倒序），与画像、预测使用的「最近一条」同源。</p>
        </header>
        <div class="hub-form">
          <label class="field-label-inline hub-form__row">
            <span class="field-label-text">学号</span>
            <input
              v-model.trim="studentNo"
              type="text"
              class="inp inp--no"
              placeholder="如 202101001"
              @keyup.enter="goRecords"
            />
          </label>
          <button type="button" class="btn btn-primary" @click="goRecords">查看体测记录</button>
        </div>
        <p v-if="localHint" class="muted hub-card__hint">{{ localHint }}</p>
      </section>

      <section v-if="isStaff" class="card hub-card hub-card--wide">
        <header class="card-header">
          <h2>从学生列表进入</h2>
          <p class="section-sub">在列表中筛选班级/学院后，每行可打开「体测记录」或「健康工作台」。</p>
        </header>
        <RouterLink to="/students" class="btn btn-ghost">打开学生与班级</RouterLink>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const studentNo = ref('')
const localHint = ref('')

const isStaff = computed(() => {
  const r = localStorage.getItem('user_role')
  return r === 'ADMIN' || r === 'COUNSELOR'
})

onMounted(() => {
  const own = (localStorage.getItem('user_student_no') || '').trim()
  if (own) {
    studentNo.value = own
  }
})

function pathSeg(no) {
  return encodeURIComponent(String(no ?? '').trim())
}

function goRecords() {
  localHint.value = ''
  const no = studentNo.value.trim()
  if (!no) {
    localHint.value = '请先填写学号。'
    return
  }
  router.push(`/students/${pathSeg(no)}/records`)
}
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
</style>
