<template>
  <div>
    <div class="page-card">
      <el-button type="primary" @click="show=true">+ 生成 PI</el-button>
      <p>流程：确认 PI 锁定编号 → 下载客户文件夹包完成归档 → 再生成 CI / PL。</p>
    </div>
    <div class="page-card">
      <el-table :data="pis">
        <el-table-column prop="pi_no" label="PI 号" />
        <el-table-column prop="company" label="客户" />
        <el-table-column prop="status" label="状态" />
        <el-table-column label="操作" width="360">
          <template #default="{ row }">
            <el-button size="small" @click="confirm(row)">确认 PI</el-button>
            <el-button size="small" @click="archive(row)">下载归档包</el-button>
            <el-button size="small" @click="gen(row,'CI')">生成 CI</el-button>
            <el-button size="small" @click="gen(row,'PL')">生成 PL</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="page-card">
      <h3>已生成单证</h3>
      <el-table :data="docs">
        <el-table-column prop="doc_no" label="单证号" />
        <el-table-column prop="doc_type" label="类型" />
        <el-table-column prop="company" label="客户" />
      </el-table>
    </div>
    <el-dialog v-model="show" title="生成 PI">
      <el-select v-model="form.customerId" placeholder="客户"><el-option v-for="c in customers" :key="c.id" :label="c.company" :value="c.id" /></el-select>
      <el-input v-model="form.productName" placeholder="产品" style="margin-top:8px" />
      <el-input v-model="form.totalAmount" placeholder="金额" style="margin-top:8px" />
      <template #footer><el-button type="primary" @click="create">保存</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
const pis = ref<any[]>([])
const docs = ref<any[]>([])
const customers = ref<any[]>([])
const show = ref(false)
const form = reactive<any>({ customerId: undefined, productName: 'MODEL-A2', totalAmount: '18500' })
async function load() {
  pis.value = (await api.get('/crm/pis')).data.data
  docs.value = (await api.get('/crm/documents')).data.data
  customers.value = (await api.get('/crm/customers')).data.data.records
}
async function create() { await api.post('/crm/pis', form); show.value = false; load() }
async function confirm(row: any) { await api.post(`/crm/pis/${row.id}/confirm`); load() }
async function archive(row: any) {
  const res = await api.post(`/crm/pis/${row.id}/archive`, {}, { responseType: 'blob' })
  const url = URL.createObjectURL(res.data)
  const a = document.createElement('a'); a.href = url; a.download = 'customer-pack.zip'; a.click()
  load()
}
async function gen(row: any, type: string) {
  const res = await api.post(`/crm/pis/${row.id}/docs/${type}`)
  ElMessage.success('已生成 ' + res.data.data.docNo)
  load()
}
onMounted(load)
</script>
