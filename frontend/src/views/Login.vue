<template>
  <div class="login-wrap">
    <el-card class="login-card">
      <h2>GlowKid CRM</h2>
      <p>{{ en ? 'Foreign-trade B2B CRM' : '外贸 B2B 客户管理系统' }}</p>
      <el-switch v-model="en" active-text="EN" inactive-text="中文" @change="toggleLang" />
      <el-form @submit.prevent="onLogin">
        <el-form-item :label="en ? 'Account' : '账号'"><el-input v-model="username" /></el-form-item>
        <el-form-item :label="en ? 'Password' : '密码'"><el-input v-model="password" type="password" show-password /></el-form-item>
        <el-button type="primary" style="width:100%" @click="onLogin">{{ en ? 'Login' : '登录' }}</el-button>
      </el-form>
      <p class="hint">{{ en ? 'Default accounts admin / manager / sales / sales2, password admin123' : '默认账号 admin / manager / sales / sales2，密码都是 admin123' }}</p>
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'

const username = ref('admin')
const password = ref('admin123')
const en = ref(localStorage.getItem('lang') === 'en')
function toggleLang() { localStorage.setItem('lang', en.value ? 'en' : 'zh') }
// 演示环境预填默认密码，方便首次登录

const router = useRouter()

async function onLogin() {
  const { data } = await api.post('/auth/login', { username: username.value, password: password.value })
  localStorage.setItem('token', data.data.token)
  localStorage.setItem('user', JSON.stringify(data.data.user))
  router.push('/dashboard')
}
</script>
<style scoped>
.login-wrap { min-height: 100vh; display: grid; place-items: center; background: #111b2b; }
.login-card { width: 380px; }
.hint { color: #6b7685; font-size: 12px; }
</style>
