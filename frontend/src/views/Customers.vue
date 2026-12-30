<template>
  <div>
    <div class="page-card" style="display:flex;gap:8px;flex-wrap:wrap">
      <el-select v-model="stage" placeholder="全部阶段" clearable style="width:140px">
        <el-option v-for="s in stages" :key="s" :label="s.label" :value="s.value" />
      </el-select>
      <el-select v-model="source" placeholder="全部来源" clearable style="width:140px">
        <el-option label="WhatsApp" value="WHATSAPP" /><el-option label="Facebook" value="FACEBOOK" />
        <el-option label="邮件开发" value="EMAIL" /><el-option label="展会" value="EXHIBITION" />
      </el-select>
      <el-input v-model="keyword" placeholder="搜索公司/国家" style="width:200px" />
      <el-button @click="load">筛选</el-button>
      <el-button @click="exportCsv">导出</el-button>
      <el-upload :show-file-list="false" :http-request="importCsv"><el-button>导入</el-button></el-upload>
      <el-button type="primary" @click="openCreate">+ 新建客户</el-button>
    </div>
    <div class="page-card">
      <el-table :data="records">
        <el-table-column label="♡" width="50">
          <template #default="{ row }"><el-button link @click="fav(row)">{{ row.favorite ? '♥' : '♡' }}</el-button></template>
        </el-table-column>
        <el-table-column prop="company" label="公司名称" />
        <el-table-column prop="country" label="国家" />
        <el-table-column prop="source_channel" label="来源" />
        <el-table-column prop="stage" label="阶段" />
        <el-table-column prop="score" label="意向分" />
        <el-table-column prop="owner_name" label="负责人" />
        <el-table-column prop="next_follow_at" label="下次跟进" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="$router.push('/profile?id=' + row.id)">画像</el-button>
            <el-button size="small" @click="openFollow(row)">跟进</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-dialog v-model="showCreate" title="新建客户">
      <el-form label-width="90px">
        <el-form-item label="公司名称"><el-input v-model="form.company" /></el-form-item>
        <el-form-item label="国家"><el-input v-model="form.country" /></el-form-item>
        <el-form-item label="来源"><el-select v-model="form.sourceChannel"><el-option label="邮件开发" value="EMAIL" /><el-option label="WhatsApp" value="WHATSAPP" /><el-option label="Facebook" value="FACEBOOK" /><el-option label="展会" value="EXHIBITION" /></el-select></el-form-item>
        <el-form-item label="联系人"><el-input v-model="form.contactName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
    <el-dialog v-model="showFollow" title="新增跟进">
      <el-form label-width="90px">
        <el-form-item label="方式">
          <el-select v-model="follow.channel">
            <el-option label="邮件" value="EMAIL" /><el-option label="WhatsApp" value="WHATSAPP" />
            <el-option label="Facebook" value="FACEBOOK" /><el-option label="电话" value="PHONE" />
            <el-option label="会议" value="MEETING" /><el-option label="展会" value="EXHIBITION" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容"><el-input v-model="follow.content" type="textarea" /></el-form-item>
        <el-form-item label="下次跟进"><el-date-picker v-model="follow.nextFollowAt" value-format="YYYY-MM-DD" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="saveFollow">保存</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import api from '../api'
const records = ref<any[]>([])
const stage = ref('')
const source = ref('')
const keyword = ref('')
const showCreate = ref(false)
const showFollow = ref(false)
const currentId = ref<number>()
const form = reactive<any>({ company: '', country: '', sourceChannel: 'EMAIL', contactName: '', email: '' })
const follow = reactive<any>({ channel: 'EMAIL', content: '', nextFollowAt: '' })
const stages = [
  { label: '线索', value: 'LEAD' }, { label: '意向客户', value: 'INTENT' }, { label: '已发送报价', value: 'QUOTED' },
  { label: '样品试用', value: 'SAMPLE' }, { label: '成交', value: 'WON' }, { label: '丢单', value: 'LOST' }
]
async function load() {
  const res = await api.get('/crm/customers', { params: { stage: stage.value, source: source.value, keyword: keyword.value } })
  records.value = res.data.data.records
}
function openCreate() { showCreate.value = true }
async function save() { await api.post('/crm/customers', form); showCreate.value = false; load() }
async function fav(row: any) { await api.post(`/crm/customers/${row.id}/favorite`); load() }
function openFollow(row: any) { currentId.value = row.id; showFollow.value = true }
async function saveFollow() { await api.post(`/crm/customers/${currentId.value}/follow-ups`, follow); showFollow.value = false; load() }
async function exportCsv() {
  const res = await api.get('/crm/customers/export', { responseType: 'blob' })
  const url = URL.createObjectURL(res.data)
  const a = document.createElement('a'); a.href = url; a.download = 'customers.csv'; a.click()
}
async function importCsv(opt: any) {
  const fd = new FormData(); fd.append('file', opt.file)
  await api.post('/crm/customers/import', fd); load()
}
onMounted(load)
</script>
