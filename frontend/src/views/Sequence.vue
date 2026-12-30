<template>
  <div>
    <div class="page-card" style="display:flex;gap:8px">
      <el-button type="primary" @click="create">+ 新建序列</el-button>
      <el-select v-model="customerId" placeholder="选择客户加入序列">
        <el-option v-for="c in customers" :key="c.id" :label="c.company" :value="c.id" />
      </el-select>
    </div>
    <el-alert :title="hint" type="info" show-icon />
    <div class="page-card">
      <el-table :data="rows">
        <el-table-column prop="name" label="序列" />
        <el-table-column prop="status" label="状态" />
        <el-table-column label="操作"><template #default="{ row }"><el-button size="small" @click="enroll(row)">加入客户</el-button></template></el-table-column>
      </el-table>
    </div>
    <div class="page-card">
      <h3>{{ autoSocial ? '待人工提醒' : '待人工发送清单' }}</h3>
      <el-table :data="manual">
        <el-table-column prop="company" label="客户" />
        <el-table-column prop="channel" label="渠道" />
        <el-table-column prop="content" label="文案" />
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" @click="sent(row)">标记已处理</el-button>
            <el-button size="small" @click="reply(row)">模拟回复</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>
<script setup lang="ts">
import { onMounted, ref } from 'vue'
import api from '../api'
const rows = ref<any[]>([])
const manual = ref<any[]>([])
const customers = ref<any[]>([])
const customerId = ref<number>()
const autoSocial = ref(true)
const hint = ref('模拟/官方接口模式：邮件和社媒到期后自动发送；客户回复后停止后续步骤。')
async function load() {
  rows.value = (await api.get('/dev/sequences')).data.data
  manual.value = (await api.get('/dev/outreach/manual')).data.data
  customers.value = (await api.get('/crm/customers')).data.data.records
}
async function create() { await api.post('/dev/sequences', { name: '默认培育序列' }); load() }
async function enroll(row: any) { await api.post(`/dev/sequences/${row.id}/enroll`, { customerId: customerId.value }); load() }
async function sent(row: any) { await api.post(`/dev/outreach/${row.id}/manual-sent`); load() }
async function reply(row: any) { await api.post(`/dev/outreach/${row.id}/mock-reply`); load() }
onMounted(async () => {
  const runtime = (await api.get('/dev/channels/runtime')).data.data
  autoSocial.value = !!runtime.autoSocial
  if (!autoSocial.value) hint.value = '个人号模式：邮件模拟自动发送；WhatsApp / Facebook 只生成草稿，需人工复制发送。'
  await load()
})
</script>
