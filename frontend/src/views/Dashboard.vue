<template>
  <div>
    <el-row :gutter="12">
      <el-col :span="6"><div class="page-card"><div>客户总数</div><div class="stat-num">{{ data.customerCount || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>进行中订单</div><div class="stat-num">{{ data.openOrders || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>待收款</div><div class="stat-num">{{ data.pendingAmount || 0 }}</div></div></el-col>
      <el-col :span="6"><div class="page-card"><div>待跟进</div><div class="stat-num">{{ (data.todayFollows || []).length }}</div></div></el-col>
    </el-row>
    <div class="page-card">
      <h3>该跟的客户</h3>
      <el-table :data="data.todayFollows || []">
        <el-table-column prop="company" label="公司" />
        <el-table-column prop="next_follow_at" label="下次跟进" />
      </el-table>
    </div>
    <div class="page-card">
      <h3>待收款提醒</h3>
      <el-table :data="data.pendingPayments || []">
        <el-table-column prop="company" label="客户" />
        <el-table-column prop="order_no" label="订单号" />
        <el-table-column prop="pending_amount" label="待收" />
        <el-table-column prop="due_date" label="到期日" />
      </el-table>
    </div>
  </div>
</template>
<script setup lang="ts">
import { onMounted, ref } from 'vue'
import api from '../api'
const data = ref<any>({})
onMounted(async () => {
  const res = await api.get('/crm/dashboard')
  data.value = res.data.data
})
</script>
