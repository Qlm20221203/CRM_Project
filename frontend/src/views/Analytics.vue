<template>
  <div>
    <el-row :gutter="12">
      <el-col :span="6"><div class="page-card"><div>线索总数</div><div class="stat-num">{{ data.leadCount || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>已分析</div><div class="stat-num">{{ data.analyzed || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>已触达</div><div class="stat-num">{{ data.reached || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>成交</div><div class="stat-num">{{ data.won || 0 }}</div></div></el-col>
    </el-row>
    <div class="page-card">
      <div>回复率 {{ data.replyRate || 0 }}%</div>
      <el-button style="margin-top:8px" @click="exportReport">导出报表</el-button>
    </div>
    <div class="page-card">
      <h3>渠道线索贡献</h3>
      <el-table :data="data.channels || []">
        <el-table-column prop="channel" label="渠道" />
        <el-table-column prop="cnt" label="线索数" />
        <el-table-column prop="replied" label="回复数" />
      </el-table>
    </div>
  </div>
</template>
<script setup lang="ts">
import { onMounted, ref } from 'vue'
import api from '../api'
const data = ref<any>({})
onMounted(async () => { data.value = (await api.get('/dev/stats/funnel')).data.data })
async function exportReport() {
  const res = await api.get('/dev/stats/export', { responseType: 'blob' })
  const url = URL.createObjectURL(res.data)
  const a = document.createElement('a'); a.href = url; a.download = 'crm-report.csv'; a.click()
}
</script>
