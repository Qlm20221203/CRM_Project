<template>
  <el-container class="layout">
    <el-aside width="220px" class="side">
      <div class="logo">GlowKid CRM</div>
      <el-menu :default-active="$route.path" router background-color="#111b2b" text-color="#c7d2e2" active-text-color="#fff">
        <el-menu-item index="/dashboard">{{ en ? 'Dashboard' : '概览' }}</el-menu-item>
        <el-menu-item index="/customers">{{ en ? 'Customers' : '客户管理' }}</el-menu-item>
        <el-menu-item index="/orders">{{ en ? 'Orders' : '订单与收款' }}</el-menu-item>
        <el-menu-item index="/docs">{{ en ? 'Documents' : '单证生成' }}</el-menu-item>
        <el-menu-item index="/leads">{{ en ? 'Leads' : '多渠道线索池' }}</el-menu-item>
        <el-menu-item index="/profile">{{ en ? 'Profiles' : '客户画像' }}</el-menu-item>
        <el-menu-item index="/sequence">{{ en ? 'Sequences' : '自动化序列' }}</el-menu-item>
        <el-menu-item index="/analytics">{{ en ? 'Analytics' : '效果看板' }}</el-menu-item>
        <el-menu-item index="/settings">{{ en ? 'Settings' : '系统设置' }}</el-menu-item>
      </el-menu>
      <div class="mode">当前：{{ modeText }}<br />{{ modeHint }}</div>
    </el-aside>
    <el-container>
      <el-header class="top">
        <b>{{ title }}</b>
        <div class="spacer" />
        <el-switch v-model="en" active-text="EN" inactive-text="中文" @change="toggleLang" />
        <el-badge :value="notices.length" :hidden="!notices.length"><el-button @click="showNotice=true">{{ en ? 'Notices' : '通知' }}</el-button></el-badge>
        <el-tag type="warning">{{ user.realName }} / {{ roleName }}</el-tag>
        <el-button @click="logout">{{ en ? 'Logout' : '退出' }}</el-button>
      </el-header>
      <el-main><router-view /></el-main>
      <el-dialog v-model="showNotice" :title="en ? 'Notices' : '通知中心'">
        <el-empty v-if="!notices.length" :description="en ? 'No notices' : '暂无通知'" />
        <div v-for="n in notices" :key="n.id" style="margin-bottom:8px"><b>{{ n.title }}</b><div>{{ n.content }}</div></div>
      </el-dialog>
    </el-container>
  </el-container>
</template>
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'

const route = useRoute()
const router = useRouter()
const user = JSON.parse(localStorage.getItem('user') || '{}')
const en = ref(localStorage.getItem('lang') === 'en')
const notices = ref<any[]>([])
const showNotice = ref(false)
const modeText = ref('模拟官方接口')
const modeHint = ref('无密钥时不调用真实 Meta')
onMounted(async () => {
  try { notices.value = (await api.get('/sys/notices')).data.data || [] } catch { notices.value = [] }
  try {
    const runtime = (await api.get('/dev/channels/runtime')).data.data
    modeText.value = runtime.mode === 'PERSONAL' ? '个人号合规模式' : runtime.mode === 'OFFICIAL_API' ? '官方 API 模式' : '模拟官方接口'
    modeHint.value = runtime.mode === 'PERSONAL' ? '社媒仅人工发送' : '自动找客和自动联系'
  } catch { /* 保持默认提示 */ }
})
const titles: Record<string, [string, string]> = {
  '/dashboard': ['概览', 'Dashboard'], '/customers': ['客户管理', 'Customers'], '/orders': ['订单与收款', 'Orders'], '/docs': ['单证生成', 'Documents'],
  '/leads': ['多渠道线索池', 'Leads'], '/profile': ['客户画像', 'Profiles'], '/sequence': ['自动化序列', 'Sequences'], '/analytics': ['效果看板', 'Analytics'], '/settings': ['系统设置', 'Settings']
}
const title = computed(() => (titles[route.path] || ['GlowKid CRM', 'GlowKid CRM'])[en.value ? 1 : 0])
const roleName = computed(() => ({ ADMIN: '管理员', MANAGER: '业务主管', SALES: '业务员' }[user.roleCode as string] || user.roleCode))
function toggleLang() {
  localStorage.setItem('lang', en.value ? 'en' : 'zh')
}
function logout() {
  localStorage.clear()
  router.push('/login')
}
</script>
<style scoped>
.layout { min-height: 100vh; }
.side { background: #111b2b; color: #fff; }
.logo { padding: 18px; font-weight: 700; }
.mode { padding: 16px; font-size: 12px; color: #8fa3bf; }
.top { display: flex; align-items: center; gap: 12px; background: #fff; }
.spacer { flex: 1; }
@media (max-width: 760px) {
  .side { width: 72px !important; }
  .logo, .mode { display: none; }
}
</style>
