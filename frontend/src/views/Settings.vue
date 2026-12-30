<template>
  <div>
    <el-tabs>
      <el-tab-pane label="公司与单证">
        <div class="page-card">
          <el-form label-width="100px">
            <el-form-item label="公司名称"><el-input v-model="company.name" /></el-form-item>
            <el-form-item label="地址"><el-input v-model="company.address" /></el-form-item>
            <el-button type="primary" @click="saveCompany">保存抬头</el-button>
          </el-form>
        </div>
        <div class="page-card">
          <el-form label-width="100px">
            <el-form-item label="PI 模板"><el-input v-model="rule.pi_template" /></el-form-item>
            <el-form-item label="CI 模板"><el-input v-model="rule.ci_template" /></el-form-item>
            <el-form-item label="PL 模板"><el-input v-model="rule.pl_template" /></el-form-item>
            <el-button type="primary" @click="saveRule">保存规则</el-button>
          </el-form>
        </div>
      </el-tab-pane>
      <el-tab-pane label="字段与阶段">
        <div class="page-card">
          <el-table :data="fields"><el-table-column prop="label" label="字段" /><el-table-column prop="field_type" label="类型" /></el-table>
          <el-input v-model="field.label" placeholder="新字段名" style="width:200px;margin-top:8px" />
          <el-button @click="saveField">新增字段</el-button>
        </div>
      </el-tab-pane>
      <el-tab-pane label="用户与权限">
        <div class="page-card">
          <el-table :data="users"><el-table-column prop="username" label="账号" /><el-table-column prop="real_name" label="姓名" /><el-table-column prop="role_code" label="角色" /></el-table>
          <el-input v-model="user.username" placeholder="新账号" style="width:160px;margin-top:8px" />
          <el-input v-model="user.realName" placeholder="姓名" style="width:160px" />
          <el-select v-model="user.roleCode" style="width:140px"><el-option label="业务员" value="SALES" /><el-option label="主管" value="MANAGER" /></el-select>
          <el-button @click="saveUser">新增用户</el-button>
        </div>
      </el-tab-pane>
      <el-tab-pane label="渠道账号">
        <div class="page-card">
          <p>当前模式：{{ runtime.mode || 'MOCK' }}。没有真实密钥时，官方模式也会回退到模拟发送。</p>
          <el-button @click="switchMode('MOCK')">模拟官方接口</el-button>
          <el-button @click="switchMode('PERSONAL')">个人号模式</el-button>
          <el-button @click="switchMode('OFFICIAL_API')">官方 API 模式</el-button>
        </div>
        <div class="page-card">
          <el-form label-width="140px">
            <el-form-item label="Facebook Token"><el-input v-model="channel.facebookToken" placeholder="可留空，留空则继续模拟" /></el-form-item>
            <el-form-item label="Facebook 主页 ID"><el-input v-model="channel.pageId" /></el-form-item>
            <el-form-item label="WhatsApp Token"><el-input v-model="channel.whatsappToken" placeholder="可留空，留空则继续模拟" /></el-form-item>
            <el-form-item label="WhatsApp 号码 ID"><el-input v-model="channel.phoneNumberId" /></el-form-item>
            <el-form-item label="SMTP 主机"><el-input v-model="channel.smtpHost" placeholder="可留空，留空则继续模拟" /></el-form-item>
            <el-button type="primary" @click="saveChannel">保存预留配置</el-button>
          </el-form>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import api from '../api'
const company = reactive<any>({})
const rule = reactive<any>({})
const fields = ref<any[]>([])
const users = ref<any[]>([])
const field = reactive({ label: '', fieldKey: '', fieldType: 'text' })
const user = reactive({ username: '', realName: '', roleCode: 'SALES', deptId: 1 })
const runtime = reactive<any>({})
const channel = reactive({ facebookToken: '', pageId: '', whatsappToken: '', phoneNumberId: '', smtpHost: '' })
async function load() {
  const data = (await api.get('/sys/settings')).data.data
  Object.assign(company, data.company)
  Object.assign(rule, data.docRule)
  fields.value = data.fields
  users.value = data.users
  Object.assign(runtime, (await api.get('/dev/channels/runtime')).data.data)
}
async function saveCompany() { await api.post('/sys/company', { name: company.name, nameEn: company.name_en, address: company.address, phone: company.phone, email: company.email, bankInfo: company.bank_info }) }
async function saveRule() { await api.post('/sys/doc-rule', { piTemplate: rule.pi_template, ciTemplate: rule.ci_template, plTemplate: rule.pl_template }) }
async function saveField() { field.fieldKey = field.label; await api.post('/sys/fields', field); load() }
async function saveUser() { await api.post('/sys/users', user); load() }
async function switchMode(mode: string) { await api.post('/dev/channels/mode', { mode }); load() }
async function saveChannel() {
  await api.post('/dev/channels/config', { channel: 'FACEBOOK', accessToken: channel.facebookToken, pageId: channel.pageId })
  await api.post('/dev/channels/config', { channel: 'WHATSAPP', accessToken: channel.whatsappToken, phoneNumberId: channel.phoneNumberId })
  await api.post('/dev/channels/config', { channel: 'EMAIL', smtpHost: channel.smtpHost, accountName: 'SMTP' })
}
onMounted(load)
</script>
