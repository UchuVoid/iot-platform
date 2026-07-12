<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { sendCommand, listCommands } from '@/api/commands'
import { listDevices } from '@/api/devices'
import { getThingModel } from '@/api/products'
import { formatDateTime } from '@/utils/format'
import { storeToRefs } from 'pinia'
import { useRealtimeStore } from '@/stores/realtime'

const loading = ref(true)
const sending = ref(false)
const commands = ref([])
const devices = ref([])
const services = ref([])
const updatedCommandId = ref('')

const dispatchForm = ref({
  deviceId: '',
  serviceIdentifier: '',
  params: '{}',
})

const statusMap = { success: '成功', pending: '等待中', failed: '失败' }
const pipeline = ['已创建', '已发布', '等待响应', '完成']

const selectedDevice = computed(() =>
  devices.value.find(d => d.deviceId === dispatchForm.value.deviceId),
)
const { lastCommand } = storeToRefs(useRealtimeStore())

async function loadDevices() {
  devices.value = (await listDevices()) || []
  if (!dispatchForm.value.deviceId && devices.value.length > 0) {
    dispatchForm.value.deviceId = devices.value[0].deviceId
  }
}

async function loadCommands() {
  commands.value = (await listCommands()) || []
}

async function loadServices(productId) {
  if (!productId) {
    services.value = []
    return
  }
  try {
    const model = await getThingModel(productId)
    services.value = model?.services || []
    if (services.value.length > 0 && !services.value.some(s => s.identifier === dispatchForm.value.serviceIdentifier)) {
      dispatchForm.value.serviceIdentifier = services.value[0].identifier
    }
  } catch {
    services.value = []
  }
}

async function reload() {
  loading.value = true
  try {
    await Promise.all([loadDevices(), loadCommands()])
  } finally {
    loading.value = false
  }
}

function defaultParamsFor(serviceIdentifier) {
  const svc = services.value.find(s => s.identifier === serviceIdentifier)
  if (!svc?.inputParams) return '{}'
  try {
    const defs = JSON.parse(svc.inputParams)
    const defaults = {}
    // Array format: [{ identifier, dataType, min, max, ... }]
    if (Array.isArray(defs)) {
      for (const p of defs) {
        const key = p.identifier || p.name
        if (!key) continue
        const t = (p.dataType || p.type || '').toLowerCase()
        if (t === 'int' || t === 'integer') defaults[key] = p.min ?? 0
        else if (t === 'double' || t === 'float' || t === 'number') defaults[key] = p.min ?? 0
        else if (t === 'boolean' || t === 'bool') defaults[key] = false
        else if (t === 'string') defaults[key] = ''
        else defaults[key] = 0
      }
    } else if (typeof defs === 'object') {
      // Legacy key-value format: { brightness: "int" }
      for (const [key, type] of Object.entries(defs)) {
        if (type === 'int' || type === 'integer') defaults[key] = 0
        else if (type === 'double' || type === 'float' || type === 'number') defaults[key] = 0
        else if (type === 'boolean' || type === 'bool') defaults[key] = false
        else if (type === 'string') defaults[key] = ''
        else defaults[key] = 0
      }
    }
    return JSON.stringify(defaults, null, 2)
  } catch {
    return '{}'
  }
}

watch(
  () => dispatchForm.value.deviceId,
  async (deviceId) => {
    const device = devices.value.find(d => d.deviceId === deviceId)
    dispatchForm.value.serviceIdentifier = ''
    await loadServices(device?.productId)
    if (dispatchForm.value.serviceIdentifier) {
      dispatchForm.value.params = defaultParamsFor(dispatchForm.value.serviceIdentifier)
    } else {
      dispatchForm.value.params = '{}'
    }
  },
  { immediate: true },
)

watch(
  () => dispatchForm.value.serviceIdentifier,
  (identifier) => {
    if (identifier) {
      dispatchForm.value.params = defaultParamsFor(identifier)
    }
  },
)

watch(lastCommand, (msg) => {
  if (!msg?.commandId) return
  const index = commands.value.findIndex((item) => item.commandId === msg.commandId)
  if (index >= 0) {
    commands.value[index] = { ...commands.value[index], ...msg }
  } else {
    commands.value = [msg, ...commands.value].slice(0, 100)
  }
  updatedCommandId.value = msg.commandId
  window.setTimeout(() => {
    if (updatedCommandId.value === msg.commandId) updatedCommandId.value = ''
  }, 1800)
})

onMounted(reload)

async function submitCommand() {
  const { deviceId, serviceIdentifier, params } = dispatchForm.value
  if (!deviceId || !serviceIdentifier) return

  let parsed
  try {
    parsed = JSON.parse(params)
  } catch {
    ElMessage.error('参数 JSON 格式不正确')
    return
  }

  sending.value = true
  try {
    await sendCommand(deviceId, {
      serviceIdentifier,
      params: JSON.stringify(parsed),
    })
    ElMessage.success('命令已下发')
    await loadCommands()
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="top-row">
      <div class="dispatch-card">
        <h3>下发命令</h3>
        <div class="form-group">
          <label>目标设备</label>
          <select v-model="dispatchForm.deviceId">
            <option value="" disabled>请选择设备</option>
            <option v-for="d in devices" :key="d.deviceId" :value="d.deviceId">
              {{ d.deviceName || d.deviceId }} ({{ d.deviceId }})
            </option>
          </select>
        </div>
        <div class="form-group">
          <label>服务标识</label>
          <select v-model="dispatchForm.serviceIdentifier" :disabled="services.length === 0">
            <option value="" disabled>请选择服务</option>
            <option v-for="s in services" :key="s.identifier" :value="s.identifier">
              {{ s.name }} ({{ s.identifier }})
            </option>
          </select>
          <p v-if="selectedDevice && services.length === 0" class="hint">该产品暂无可用服务</p>
        </div>
        <div class="form-group">
          <label>参数 JSON</label>
          <textarea v-model="dispatchForm.params" rows="3"></textarea>
        </div>
        <button class="btn-primary" :disabled="sending || !dispatchForm.deviceId || !dispatchForm.serviceIdentifier" @click="submitCommand">
          发布到 MQTT Topic
        </button>
      </div>

      <div class="pipeline-card">
        <h3>命令流转</h3>
        <div class="pipeline">
          <div v-for="(step, i) in pipeline" :key="step" class="step">
            <div class="step-circle">{{ i + 1 }}</div>
            <div class="step-label">{{ step }}</div>
          </div>
          <div class="pipeline-line"></div>
        </div>
        <div class="pipeline-desc">
          <p><strong>已创建</strong> — 生成 commandId，写入 command_log</p>
          <p><strong>已发布</strong> — 向设备 command topic 发布 JSON</p>
          <p><strong>等待响应</strong> — 设备通过 reply topic 返回结果</p>
          <p><strong>完成</strong> — 更新状态，推送 WebSocket</p>
        </div>
      </div>
    </div>

    <div class="section-title">命令记录</div>
    <div class="table-card">
      <table class="apple-table">
        <thead>
          <tr>
            <th>命令 ID</th>
            <th>设备</th>
            <th>服务标识</th>
            <th>服务名称</th>
            <th>参数</th>
            <th>状态</th>
            <th>请求时间</th>
            <th>响应时间</th>
            <th>响应结果</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in commands" :key="c.commandId" :class="{ updated: updatedCommandId === c.commandId }">
            <td class="mono">{{ c.commandId }}</td>
            <td class="mono">{{ c.deviceId }}</td>
            <td class="mono">{{ c.serviceIdentifier }}</td>
            <td>{{ c.commandName || '—' }}</td>
            <td class="params-cell">{{ c.commandParams }}</td>
            <td><span class="status-dot" :class="c.status">{{ statusMap[c.status] || c.status }}</span></td>
            <td class="time">{{ formatDateTime(c.requestTime) }}</td>
            <td class="time">{{ formatDateTime(c.responseTime) }}</td>
            <td class="resp">{{ c.result || '—' }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="commands.length === 0" class="empty">暂无命令记录</div>
      <div v-if="!loading && commands.length" class="table-footer">
        显示 1 至 {{ commands.length }} 共 {{ commands.length }} 条结果
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.top-row { display: flex; gap: 16px; margin-bottom: 24px; }

.dispatch-card, .pipeline-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 24px;
  box-shadow: var(--shadow);
}
.dispatch-card h3, .pipeline-card h3 { font-size: 16px; font-weight: 600; margin-bottom: 16px; }

.form-group { margin-bottom: 14px; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 4px; }
.form-group select, .form-group textarea {
  width: 100%; padding: 8px 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s; background: #fff;
}
.form-group textarea { font-family: var(--mono); font-size: 13px; resize: vertical; }
.form-group select:focus, .form-group textarea:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.form-group select:disabled { opacity: 0.6; cursor: not-allowed; }
.hint { font-size: 12px; color: var(--text3); margin-top: 4px; }

.btn-primary {
  width: 100%; height: 40px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }

.pipeline {
  display: flex; justify-content: space-between; align-items: flex-start;
  position: relative; padding: 0 10px; margin-bottom: 20px;
}
.pipeline-line {
  position: absolute; top: 16px; left: 30px; right: 30px; height: 2px;
  background: rgba(0,122,255,0.2); z-index: 0;
}
.step { display: flex; flex-direction: column; align-items: center; gap: 6px; position: relative; z-index: 1; }
.step-circle {
  width: 32px; height: 32px; border-radius: 50%;
  background: var(--accent); color: #fff;
  display: grid; place-items: center; font-size: 13px; font-weight: 600;
}
.step-label { font-size: 12px; color: var(--text2); white-space: nowrap; }
.pipeline-desc p { font-size: 13px; color: var(--text2); margin-bottom: 6px; }
.pipeline-desc strong { color: var(--text); }

.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; overflow-x: auto; }
.apple-table { width: 100%; border-collapse: collapse; min-width: 960px; }
.apple-table th {
  text-align: left; padding: 12px 14px; font-size: 12px; font-weight: 600;
  color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}
.apple-table td { padding: 12px 14px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }
.apple-table tr.updated td {
  animation: commandUpdated 1.8s ease;
}
@keyframes commandUpdated {
  0% { background: rgba(47,107,255,0.18); }
  100% { background: transparent; }
}

.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.params-cell { font-family: var(--mono); font-size: 12px; color: var(--text2); max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }
.resp { font-size: 13px; }

.table-footer {
  padding: 12px 16px; font-size: 13px; color: var(--text2);
  border-top: 1px solid var(--line);
}

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
