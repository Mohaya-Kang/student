<template>
  <div class="card login-card">
    <h2>登录</h2>
    <form @submit.prevent="onSubmit">
      <div class="field">
        <label>学号 / 用户名</label>
        <input
          v-model="username"
          type="text"
          required
          autocomplete="username"
          placeholder="学生填学号，教职工填用户名"
        />
      </div>
      <div class="field">
        <label>密码</label>
        <input v-model="password" type="password" required autocomplete="current-password" />
      </div>
      <p v-if="error" class="err">{{ error }}</p>
      <button type="submit" class="btn btn-primary" :disabled="loading">
        {{ loading ? '登录中…' : '登录' }}
      </button>
    </form>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '@/api/healthApi'

const router = useRouter()
const route = useRoute()

function safeRedirectPath(raw) {
  if (typeof raw !== 'string' || !raw.startsWith('/') || raw.startsWith('//')) {
    return null
  }
  return raw
}
const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

async function onSubmit() {
  error.value = ''
  loading.value = true
  try {
    const res = await login(username.value, password.value)
    const token = res.data?.accessToken || res.data?.access_token
    if (token) {
      localStorage.setItem('access_token', token)
    }
    const role = res.data?.role
    if (role) {
      localStorage.setItem('user_role', role)
    } else {
      localStorage.removeItem('user_role')
    }
    const loginAccount = username.value.trim()
    localStorage.setItem('user_name', loginAccount)
    const sno = res.data?.studentNo
    if (sno) {
      localStorage.setItem('user_student_no', String(sno).trim())
    } else {
      localStorage.removeItem('user_student_no')
    }
    const r = safeRedirectPath(String(route.query.redirect || ''))
    if (r) {
      router.push(r)
    } else if (role === 'STUDENT' && sno) {
      router.push(`/students/${encodeURIComponent(String(sno).trim())}/workspace`)
    } else {
      router.push('/workspace')
    }
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-card {
  max-width: 420px;
  margin: 2.5rem auto;
}
.login-card h2 {
  margin-bottom: 0.35rem;
}
.field {
  margin-bottom: 0.75rem;
}
.field label {
  display: block;
  font-size: 0.85rem;
  margin-bottom: 0.25rem;
}
.field input {
  width: 100%;
  padding: 0.5rem 0.6rem;
  border: 1px solid #cfd8dc;
  border-radius: 8px;
}
.err {
  color: #c62828;
  font-size: 0.85rem;
}
button {
  margin-top: 0.5rem;
  width: 100%;
}
</style>
