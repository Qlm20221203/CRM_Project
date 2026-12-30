<template>
  <div>
    <div class="page-card"><el-button type="primary" @click="show=true">+ 新建订单</el-button></div>
    <div class="page-card">
      <el-table :data="orders">
        <el-table-column prop="order_no" label="订单号" />
        <el-table-column prop="company" label="客户" />
        <el-table-column prop="total_amount" label="金额" />
        <el-table-column prop="paid_amount" label="已收" />
        <el-table-column prop="pending_amount" label="待收" />
        <el-table-column prop="eta" label="预计完工" />
        <el-table-column prop="status" label="状态" />
        <el-table-column label="延误"><template #default="{ row }">{{ row.is_delayed ? '生产延误' : '-' }}</template></el-table-column>
        <el-table-column label="操作" width="360">
          <template #default="{ row }">
            <el-button size="small" @click="pay(row)">登记收款</el-button>
            <el-button size="small" @click="changeEta(row)">改ETA</el-button>
            <el-button size="small" @click="apply(row)">申请发货</el-button>
            <el-button size="small" @click="approve(row)">审批</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-dialog v-model="show" title="新建订单">
      <el-form label-width="90px">
        <el-form-item label="客户"><el-select v-model="form.customerId"><el-option v-for="c in customers" :key="c.id" :label="c.company" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="金额"><el-input v-model="form.totalAmount" /></el-form-item>
        <el-form-item label="ETA"><el-date-picker v-model="form.eta" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="产品"><el-input v-model="form.productName" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import api from '../api'
const orders = ref<any[]>([])
const customers = ref<any[]>([])
const show = ref(false)
const form = reactive<any>({ customerId: undefined, totalAmount: '1000', eta: '', productName: 'MODEL-A2' })
async function load() {
  orders.value = (await api.get('/crm/orders')).data.data
  customers.value = (await api.get('/crm/customers')).data.data.records
}
async function save() { await api.post('/crm/orders', form); show.value = false; load() }
async function pay(row: any) {
  const { value } = await ElMessageBox.prompt('收款金额', '登记收款', { inputValue: String(row.pending_amount || 0) })
  await api.post('/crm/payments', { orderId: row.id, paidAmount: value })
  load()
}
async function changeEta(row: any) {
  const { value } = await ElMessageBox.prompt('新的预计完工日期 YYYY-MM-DD', '调整 ETA', { inputValue: row.eta || '' })
  await api.post(`/crm/orders/${row.id}/eta`, { eta: value })
  load()
}
async function apply(row: any) { await api.post(`/crm/orders/${row.id}/ship-apply`); load() }
async function approve(row: any) { await api.post(`/crm/orders/${row.id}/ship-approve`); load() }
onMounted(load)
</script>
