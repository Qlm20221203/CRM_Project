<template>
  <div>
    <div class="page-card" style="display:flex;gap:8px;flex-wrap:wrap">
      <el-button type="primary" @click="show=true">+ 手动录入</el-button>
      <el-upload :show-file-list="false" :http-request="importCsv"><el-button>导入线索</el-button></el-upload>
      <el-input v-model="keyword" placeholder="找客关键词，如 toy importer" style="width:180px" />
      <el-select v-model="finderChannel" style="width:140px">
        <el-option label="Facebook" value="FACEBOOK" />
        <el-option label="WhatsApp" value="WHATSAPP" />
      </el-select>
      <el-button type="success" @click="runFinder">启动找客</el-button>
    </div>
    <el-alert :title="hint" type="warning" show-icon />
    <div class="page-card" style="overflow-x:auto">
      <el-table :data="rows" style="width:100%" >
        <el-table-column prop="company" label="公司" min-width="130" show-overflow-tooltip />
        <el-table-column prop="channel" label="渠道" width="110" show-overflow-tooltip />
        <el-table-column label="状态" width="84">
          <template #default="{ row }">{{ statusText(row.status) }}</template>
        </el-table-column>
        <el-table-column label="最近聊天" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ preview(row.last_message) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="300">
          <template #default="{ row }">
            <div class="lead-actions">
              <el-button size="small" @click="analyze(row)">分析</el-button>
              <el-button size="small" @click="assign(row)">分配</el-button>
              <el-button size="small" @click="convert(row)">转客户</el-button>
              <el-button size="small" @click="openChat(row)">聊天</el-button>
              <el-button size="small" @click="mockInbound(row)">回复</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-dialog v-model="show" title="手动录入线索">
      <el-input v-model="form.company" placeholder="公司名称" />
      <el-select v-model="form.channel" style="margin-top:8px;width:100%">
        <el-option label="WhatsApp" value="WHATSAPP" /><el-option label="Facebook" value="FACEBOOK" />
        <el-option label="邮件" value="EMAIL" /><el-option label="展会" value="EXHIBITION" />
      </el-select>
      <el-input v-model="form.country" placeholder="国家" style="margin-top:8px" />
      <template #footer><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
    <el-dialog v-model="chatShow" title="聊天记录">
      <el-empty v-if="!messages.length" description="暂无聊天" />
      <div v-for="m in messages" :key="m.id" style="margin-bottom:8px">
        <b>{{ m.direction === 'IN' ? '客户' : '系统' }}</b>：{{ m.content }}
      </div>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
const rows = ref<any[]>([])
const messages = ref<any[]>([])
const show = ref(false)
const chatShow = ref(false)
const keyword = ref('toy importer')
const finderChannel = ref('FACEBOOK')
const hint = ref('当前为模拟官方接口模式：可手工导入，也可启动找客；系统会自动联系并按聊天更新状态。')
const form = reactive({ company: '', channel: 'EMAIL', country: '' })
const statusMap: Record<string, string> = {
  NEW: '新线索', ANALYZED: '已分析', ASSIGNED: '已分配', CONTACTED: '已联系',
  REPLIED: '已回复', IN_TALK: '沟通中', ENROLLED: '已加入序列', CONVERTED: '已转客户', INVALID: '无效'
}
let timer: number | undefined
function statusText(status: string) { return statusMap[status] || status }
function preview(text: string) { return !text ? '' : String(text).replace(/\s+/g, ' ').slice(0, 40) }
async function load() { rows.value = (await api.get('/dev/leads')).data.data }
async function save() { await api.post('/dev/leads', form); show.value = false; load() }
async function analyze(row: any) { await api.post(`/dev/leads/${row.id}/analyze`); load() }
async function convert(row: any) { await api.post(`/dev/leads/${row.id}/convert`); load() }
async function assign(row: any) {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  await api.post(`/dev/leads/${row.id}/assign`, { ownerId: user.id })
  load()
}
async function importCsv(opt: any) { const fd = new FormData(); fd.append('file', opt.file); await api.post('/dev/leads/import', fd); load() }
async function runFinder() {
  const res = await api.post('/dev/finder', { keyword: keyword.value, channel: finderChannel.value })
  ElMessage.success('找客完成，新增 ' + res.data.data.created + ' 条线索')
  load()
}
async function openChat(row: any) {
  messages.value = (await api.get(`/dev/leads/${row.id}/messages`)).data.data
  chatShow.value = true
}
async function mockInbound(row: any) {
  await api.post(`/dev/leads/${row.id}/mock-inbound`, { content: 'We are interested, please send catalog.' })
  load()
}
onMounted(async () => {
  const runtime = (await api.get('/dev/channels/runtime')).data.data
  if (runtime.mode === 'PERSONAL') hint.value = '当前为个人号模式：社媒只生成草稿，需人工发送。'
  if (runtime.mode === 'OFFICIAL_API') hint.value = '当前为官方接口模式。未填写密钥时仍使用模拟发送。'
  await load()
  timer = window.setInterval(load, 5000)
})
onUnmounted(() => { if (timer) window.clearInterval(timer) })
</script>
<style scoped>
.lead-actions { display: flex; flex-wrap: wrap; gap: 4px; max-width: 250px; }
.lead-actions .el-button { margin: 0; padding: 5px 7px; }
</style>
