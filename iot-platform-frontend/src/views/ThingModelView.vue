<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import {
  getThingModel,
  createProperty,
  updateProperty,
  deleteProperty,
  createService,
  updateService,
  deleteService,
  createEvent,
  updateEvent,
  deleteEvent,
} from '@/api/products'
import { prettyJson } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const productId = route.params.id
const loading = ref(false)
const activeTab = ref('properties')

const model = ref({ properties: [], services: [], events: [] })

const dialogVisible = ref(false)
const dialogMode = ref('create')
const dialogKind = ref('property')
const editingId = ref(null)

const propertyForm = ref(emptyPropertyForm())
const serviceForm = ref(emptyServiceForm())
const eventForm = ref(emptyEventForm())

function emptyPropertyForm() {
  return {
    name: '',
    identifier: '',
    dataType: 'double',
    minValue: '',
    maxValue: '',
    unit: '',
    accessMode: 'read',
  }
}

function emptyServiceForm() {
  return {
    name: '',
    identifier: '',
    inputParams: '',
    outputParams: '',
    description: '',
  }
}

function emptyEventForm() {
  return {
    name: '',
    identifier: '',
    eventType: 'info',
    description: '',
  }
}

function accessModeLabel(mode) {
  return mode === 'read_write' ? '读写' : '只读'
}

function eventTypeLabel(type) {
  const map = { info: '信息', warn: '警告', error: '错误' }
  return map[type] || type
}

function formatRange(row) {
  if (row.minValue != null && row.minValue !== '' && row.maxValue != null && row.maxValue !== '') {
    return `${row.minValue}~${row.maxValue}`
  }
  if (row.minValue != null && row.minValue !== '') return `≥ ${row.minValue}`
  if (row.maxValue != null && row.maxValue !== '') return `≤ ${row.maxValue}`
  return '—'
}

function displayJson(value) {
  if (!value) return '—'
  if (typeof value === 'string') {
    try {
      return JSON.stringify(JSON.parse(value), null, 0)
    } catch {
      return value
    }
  }
  return JSON.stringify(value)
}

async function loadModel() {
  loading.value = true
  try {
    const data = await getThingModel(productId)
    model.value = {
      properties: data?.properties || [],
      services: data?.services || [],
      events: data?.events || [],
    }
  } finally {
    loading.value = false
  }
}

function openCreate(kind) {
  dialogKind.value = kind
  dialogMode.value = 'create'
  editingId.value = null
  if (kind === 'property') propertyForm.value = emptyPropertyForm()
  if (kind === 'service') serviceForm.value = emptyServiceForm()
  if (kind === 'event') eventForm.value = emptyEventForm()
  dialogVisible.value = true
}

function openEdit(kind, row) {
  dialogKind.value = kind
  dialogMode.value = 'edit'
  editingId.value = row.id
  if (kind === 'property') {
    propertyForm.value = {
      name: row.name,
      identifier: row.identifier,
      dataType: row.dataType,
      minValue: row.minValue || '',
      maxValue: row.maxValue || '',
      unit: row.unit || '',
      accessMode: row.accessMode,
    }
  }
  if (kind === 'service') {
    serviceForm.value = {
      name: row.name,
      identifier: row.identifier,
      inputParams: row.inputParams ? prettyJson(row.inputParams) : '',
      outputParams: row.outputParams ? prettyJson(row.outputParams) : '',
      description: row.description || '',
    }
  }
  if (kind === 'event') {
    eventForm.value = {
      name: row.name,
      identifier: row.identifier,
      eventType: row.eventType,
      description: row.description || '',
    }
  }
  dialogVisible.value = true
}

function parseOptionalJson(text, label) {
  const trimmed = (text || '').trim()
  if (!trimmed) return undefined
  try {
    JSON.parse(trimmed)
    return trimmed
  } catch {
    ElMessage.error(`${label} 必须是合法 JSON`)
    throw new Error('invalid json')
  }
}

function validatePropertyForm() {
  const f = propertyForm.value
  if (!f.name.trim()) { ElMessage.warning('请填写属性名称'); return false }
  if (!f.identifier.trim()) { ElMessage.warning('请填写属性标识符'); return false }
  if (!f.dataType) { ElMessage.warning('请选择数据类型'); return false }
  if (!f.accessMode) { ElMessage.warning('请选择读写模式'); return false }
  return true
}

function validateServiceForm() {
  const f = serviceForm.value
  if (!f.name.trim()) { ElMessage.warning('请填写服务名称'); return false }
  if (!f.identifier.trim()) { ElMessage.warning('请填写服务标识符'); return false }
  return true
}

function validateEventForm() {
  const f = eventForm.value
  if (!f.name.trim()) { ElMessage.warning('请填写事件名称'); return false }
  if (!f.identifier.trim()) { ElMessage.warning('请填写事件标识符'); return false }
  if (!f.eventType) { ElMessage.warning('请选择事件类型'); return false }
  return true
}

async function submitDialog() {
  try {
    if (dialogKind.value === 'property') {
      if (!validatePropertyForm()) return
      const f = propertyForm.value
      const payload = {
        name: f.name.trim(),
        identifier: f.identifier.trim(),
        dataType: f.dataType,
        minValue: f.minValue.trim() || undefined,
        maxValue: f.maxValue.trim() || undefined,
        unit: f.unit.trim() || undefined,
        accessMode: f.accessMode,
      }
      if (dialogMode.value === 'create') {
        await createProperty(productId, payload)
        ElMessage.success('属性创建成功')
      } else {
        await updateProperty(editingId.value, payload)
        ElMessage.success('属性更新成功')
      }
    }

    if (dialogKind.value === 'service') {
      if (!validateServiceForm()) return
      const f = serviceForm.value
      const payload = {
        name: f.name.trim(),
        identifier: f.identifier.trim(),
        inputParams: parseOptionalJson(f.inputParams, '输入参数'),
        outputParams: parseOptionalJson(f.outputParams, '输出参数'),
        description: f.description.trim() || undefined,
      }
      if (dialogMode.value === 'create') {
        await createService(productId, payload)
        ElMessage.success('服务创建成功')
      } else {
        await updateService(editingId.value, payload)
        ElMessage.success('服务更新成功')
      }
    }

    if (dialogKind.value === 'event') {
      if (!validateEventForm()) return
      const f = eventForm.value
      const payload = {
        name: f.name.trim(),
        identifier: f.identifier.trim(),
        eventType: f.eventType,
        description: f.description.trim() || undefined,
      }
      if (dialogMode.value === 'create') {
        await createEvent(productId, payload)
        ElMessage.success('事件创建成功')
      } else {
        await updateEvent(editingId.value, payload)
        ElMessage.success('事件更新成功')
      }
    }

    dialogVisible.value = false
    await loadModel()
  } catch (e) {
    if (e?.message === 'invalid json') return
  }
}

async function handleDelete(kind, row) {
  const labels = { property: '属性', service: '服务', event: '事件' }
  try {
    await ElMessageBox.confirm(`确定要删除该${labels[kind]}「${row.name}」吗？`, '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  if (kind === 'property') await deleteProperty(row.id)
  if (kind === 'service') await deleteService(row.id)
  if (kind === 'event') await deleteEvent(row.id)
  ElMessage.success('删除成功')
  await loadModel()
}

const dialogTitle = () => {
  const kindLabel = { property: '属性', service: '服务', event: '事件' }[dialogKind.value]
  const modeLabel = dialogMode.value === 'create' ? '添加' : '编辑'
  return `${modeLabel}${kindLabel}`
}

onMounted(loadModel)
</script>

<template>
  <div class="page">
    <div class="page-header">
      <button class="back-btn" title="返回产品管理" @click="router.push('/products')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"/></svg>
      </button>
      <div>
        <h2>{{ productId }}</h2>
        <p class="subtitle">物模型定义 — 属性、服务、事件</p>
      </div>
    </div>

    <div class="segmented">
      <button :class="{ active: activeTab === 'properties' }" @click="activeTab = 'properties'">属性定义</button>
      <button :class="{ active: activeTab === 'services' }" @click="activeTab = 'services'">服务定义</button>
      <button :class="{ active: activeTab === 'events' }" @click="activeTab = 'events'">事件定义</button>
    </div>

    <!-- Properties -->
    <div v-if="activeTab === 'properties'" class="tab-panel">
      <div class="tab-toolbar">
        <button class="btn-primary" @click="openCreate('property')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          添加属性
        </button>
      </div>
      <div class="table-card">
        <div v-if="loading" class="empty">加载中...</div>
        <table v-else class="apple-table">
          <thead>
            <tr>
              <th>名称</th><th>标识符</th><th>数据类型</th><th>取值范围</th><th>单位</th><th>读写</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in model.properties" :key="p.id">
              <td class="fw5">{{ p.name }}</td>
              <td class="mono">{{ p.identifier }}</td>
              <td><span class="type-badge">{{ p.dataType }}</span></td>
              <td class="mono">{{ formatRange(p) }}</td>
              <td>{{ p.unit || '—' }}</td>
              <td>
                <span class="rw-tag" :class="p.accessMode === 'read_write' ? 'rw' : 'ro'">
                  {{ accessModeLabel(p.accessMode) }}
                </span>
              </td>
              <td class="actions">
                <button class="link-btn" @click="openEdit('property', p)">编辑</button>
                <button class="link-btn danger" @click="handleDelete('property', p)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!loading && model.properties.length === 0" class="empty">暂无属性定义</div>
      </div>
    </div>

    <!-- Services -->
    <div v-if="activeTab === 'services'" class="tab-panel">
      <div class="tab-toolbar">
        <button class="btn-primary" @click="openCreate('service')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          添加服务
        </button>
      </div>
      <div class="table-card">
        <div v-if="loading" class="empty">加载中...</div>
        <table v-else class="apple-table">
          <thead>
            <tr>
              <th>名称</th><th>标识符</th><th>输入参数</th><th>输出参数</th><th>描述</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in model.services" :key="s.id">
              <td class="fw5">{{ s.name }}</td>
              <td class="mono">{{ s.identifier }}</td>
              <td class="mono sm">{{ displayJson(s.inputParams) }}</td>
              <td class="mono sm">{{ displayJson(s.outputParams) }}</td>
              <td class="desc-cell">{{ s.description || '—' }}</td>
              <td class="actions">
                <button class="link-btn" @click="openEdit('service', s)">编辑</button>
                <button class="link-btn danger" @click="handleDelete('service', s)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!loading && model.services.length === 0" class="empty">暂无服务定义</div>
      </div>
    </div>

    <!-- Events -->
    <div v-if="activeTab === 'events'" class="tab-panel">
      <div class="tab-toolbar">
        <button class="btn-primary" @click="openCreate('event')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          添加事件
        </button>
      </div>
      <div class="table-card">
        <div v-if="loading" class="empty">加载中...</div>
        <table v-else class="apple-table">
          <thead>
            <tr>
              <th>名称</th><th>标识符</th><th>类型</th><th>描述</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="e in model.events" :key="e.id">
              <td class="fw5">{{ e.name }}</td>
              <td class="mono">{{ e.identifier }}</td>
              <td>
                <span class="level-tag" :class="e.eventType">{{ eventTypeLabel(e.eventType) }}</span>
              </td>
              <td class="desc-cell">{{ e.description || '—' }}</td>
              <td class="actions">
                <button class="link-btn" @click="openEdit('event', e)">编辑</button>
                <button class="link-btn danger" @click="handleDelete('event', e)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!loading && model.events.length === 0" class="empty">暂无事件定义</div>
      </div>
    </div>

    <!-- Element Plus Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle()"
      width="480px"
      class="thing-dialog"
      destroy-on-close
    >
      <!-- Property Form -->
      <template v-if="dialogKind === 'property'">
        <div class="form-group">
          <label>属性名称 <span class="req">*</span></label>
          <el-input v-model="propertyForm.name" placeholder="如：温度" />
        </div>
        <div class="form-group">
          <label>标识符 <span class="req">*</span></label>
          <el-input v-model="propertyForm.identifier" placeholder="如：temperature" />
        </div>
        <div class="form-group">
          <label>数据类型 <span class="req">*</span></label>
          <el-select v-model="propertyForm.dataType" style="width: 100%">
            <el-option label="int" value="int" />
            <el-option label="double" value="double" />
            <el-option label="boolean" value="boolean" />
            <el-option label="string" value="string" />
          </el-select>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>最小值</label>
            <el-input v-model="propertyForm.minValue" placeholder="如：-20" />
          </div>
          <div class="form-group">
            <label>最大值</label>
            <el-input v-model="propertyForm.maxValue" placeholder="如：50" />
          </div>
        </div>
        <div class="form-group">
          <label>单位</label>
          <el-input v-model="propertyForm.unit" placeholder="如：°C" />
        </div>
        <div class="form-group">
          <label>读写模式 <span class="req">*</span></label>
          <el-select v-model="propertyForm.accessMode" style="width: 100%">
            <el-option label="只读 (read)" value="read" />
            <el-option label="读写 (read_write)" value="read_write" />
          </el-select>
        </div>
      </template>

      <!-- Service Form -->
      <template v-if="dialogKind === 'service'">
        <div class="form-group">
          <label>服务名称 <span class="req">*</span></label>
          <el-input v-model="serviceForm.name" placeholder="如：设置亮度" />
        </div>
        <div class="form-group">
          <label>标识符 <span class="req">*</span></label>
          <el-input v-model="serviceForm.identifier" placeholder="如：setBrightness" />
        </div>
        <div class="form-group">
          <label>输入参数 (JSON)</label>
          <el-input
            v-model="serviceForm.inputParams"
            type="textarea"
            :rows="4"
            placeholder='如：[{"name":"brightness","type":"int"}]'
          />
        </div>
        <div class="form-group">
          <label>输出参数 (JSON)</label>
          <el-input
            v-model="serviceForm.outputParams"
            type="textarea"
            :rows="4"
            placeholder='如：[{"name":"success","type":"bool"}]'
          />
        </div>
        <div class="form-group">
          <label>描述</label>
          <el-input v-model="serviceForm.description" placeholder="服务说明" />
        </div>
      </template>

      <!-- Event Form -->
      <template v-if="dialogKind === 'event'">
        <div class="form-group">
          <label>事件名称 <span class="req">*</span></label>
          <el-input v-model="eventForm.name" placeholder="如：高温告警" />
        </div>
        <div class="form-group">
          <label>标识符 <span class="req">*</span></label>
          <el-input v-model="eventForm.identifier" placeholder="如：tempAlert" />
        </div>
        <div class="form-group">
          <label>事件类型 <span class="req">*</span></label>
          <el-select v-model="eventForm.eventType" style="width: 100%">
            <el-option label="信息 (info)" value="info" />
            <el-option label="警告 (warn)" value="warn" />
            <el-option label="错误 (error)" value="error" />
          </el-select>
        </div>
        <div class="form-group">
          <label>描述</label>
          <el-input v-model="eventForm.description" placeholder="事件说明" />
        </div>
      </template>

      <template #footer>
        <button class="btn-ghost" @click="dialogVisible = false">取消</button>
        <button class="btn-primary" @click="submitDialog">确认</button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }
.page-header { display: flex; align-items: center; gap: 12px; margin-bottom: 20px; }
.page-header h2 { font-size: 22px; font-weight: 700; }
.subtitle { font-size: 14px; color: var(--text2); margin-top: 4px; }

.back-btn {
  width: 36px; height: 36px; border: 1.5px solid rgba(0,0,0,0.08); border-radius: 10px;
  background: var(--card); color: var(--text2); cursor: pointer;
  display: grid; place-items: center; flex-shrink: 0;
  transition: all 0.15s;
}
.back-btn:hover { background: rgba(0,122,255,0.06); color: var(--accent); border-color: rgba(0,122,255,0.15); }
.back-btn svg { width: 18px; height: 18px; }

.segmented {
  display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 10px; padding: 3px; margin-bottom: 16px;
}
.segmented button {
  padding: 8px 20px; border: none; border-radius: 8px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.tab-panel { margin-bottom: 20px; }
.tab-toolbar { display: flex; justify-content: flex-end; margin-bottom: 12px; }

.btn-primary {
  display: flex; align-items: center; gap: 6px;
  height: 36px; padding: 0 16px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary svg { width: 14px; height: 14px; }

.btn-ghost {
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: rgba(0,0,0,0.04); color: var(--text2); font: inherit; font-size: 14px;
  font-weight: 500; cursor: pointer; transition: background 0.15s;
}
.btn-ghost:hover { background: rgba(0,0,0,0.08); }

.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; }
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th {
  text-align: left; padding: 12px 16px; font-size: 12px; font-weight: 600;
  color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}
.apple-table td { padding: 14px 16px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }

.fw5 { font-weight: 500; }
.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.mono.sm { font-size: 12px; max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.desc-cell { font-size: 13px; color: var(--text2); max-width: 160px; }

.type-badge {
  display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px;
  font-family: var(--mono); background: rgba(175,82,222,0.1); color: var(--purple);
}
.rw-tag { display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.rw-tag.ro { background: rgba(0,0,0,0.04); color: var(--text2); }
.rw-tag.rw { background: rgba(0,122,255,0.1); color: var(--accent); }
.level-tag { display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.level-tag.error { background: rgba(255,59,48,0.1); color: var(--danger); }
.level-tag.warn { background: rgba(255,159,10,0.1); color: var(--warn); }
.level-tag.info { background: rgba(0,122,255,0.1); color: var(--accent); }

.actions { display: flex; gap: 12px; white-space: nowrap; }
.link-btn {
  background: none; border: none; color: var(--accent); font: inherit; font-size: 13px;
  cursor: pointer; padding: 0; font-weight: 500; transition: color 0.15s;
}
.link-btn:hover { color: var(--accent-h); }
.link-btn.danger { color: var(--danger); }
.link-btn.danger:hover { color: #d63028; }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }

.form-group { margin-bottom: 16px; }
.form-group label {
  display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 6px;
}
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.req { color: var(--danger); }
</style>

<style>
.thing-dialog .el-dialog {
  border-radius: 16px;
  box-shadow: var(--shadow-lg);
}
.thing-dialog .el-dialog__header {
  padding: 20px 24px 0;
}
.thing-dialog .el-dialog__title {
  font-size: 18px;
  font-weight: 700;
}
.thing-dialog .el-dialog__body {
  padding: 20px 24px;
}
.thing-dialog .el-dialog__footer {
  padding: 0 24px 20px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
