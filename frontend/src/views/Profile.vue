<template>
  <div>
    <div class="page-card" style="display:flex;gap:8px">
      <el-select v-model="customerId" placeholder="选择客户" @change="load">
        <el-option v-for="c in customers" :key="c.id" :label="c.company" :value="c.id" />
      </el-select>
      <el-button @click="analyze">重新分析</el-button>
      <el-button type="primary" @click="draft">生成开发信</el-button>
    </div>
    <div class="page-card" v-if="data.customer">
      <h3>{{ data.customer.company }} <el-tag>{{ data.profile?.score || 0 }} 分</el-tag></h3>
      <p>{{ data.profile?.summary }}</p>
      <el-tag v-for="t in data.tags || []" :key="t.id" style="margin-right:6px">{{ t.tag_value }}</el-tag>
    </div>
    <div class="page-card" v-if="similar.length">
      <h3>相似客户</h3>
      <el-table :data="similar">
        <el-table-column prop="company" label="公司" />
        <el-table-column prop="country" label="国家" />
        <el-table-column prop="stage" label="阶段" />
        <el-table-column prop="score" label="意向分" />
      </el-table>
    </div>
    <el-dialog v-model="show" title="开发信草稿（人工发送）">
      <el-alert title="系统不会自动向 WhatsApp / Facebook 群发，请复制后手动发送。" type="warning" />
      <el-input v-model="draftText" type="textarea" :rows="8" />
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
const route = useRoute()
const customers = ref<any[]>([])
const customerId = ref<number>()
const data = ref<any>({})
const show = ref(false)
const draftText = ref('')
const similar = ref<any[]>([])
async function load() {
  if (!customerId.value) return
  data.value = (await api.get(`/dev/profiles/${customerId.value}`)).data.data
  similar.value = (await api.get(`/dev/profiles/${customerId.value}/similar`)).data.data
}
async function analyze() { data.value = (await api.post(`/dev/profiles/${customerId.value}/analyze`)).data.data }
async function draft() { draftText.value = (await api.get(`/dev/drafts/${customerId.value}`)).data.data; show.value = true }
onMounted(async () => {
  customers.value = (await api.get('/crm/customers')).data.data.records
  customerId.value = Number(route.query.id || customers.value[0]?.id)
  load()
})
</script>
