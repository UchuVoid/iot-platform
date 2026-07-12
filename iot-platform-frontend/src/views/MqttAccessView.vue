<script setup>
import { ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getMqttAccess,
  listDevices,
  simulateCommandResponse,
  simulateDeviceOffline,
  simulateDeviceOnline,
  simulateEvent,
  simulateTelemetry,
} from '@/api/devices'
import { getThingModel } from '@/api/products'

const devices = ref([])
const selectedDeviceId = ref('')
const access = ref(null)
const loading = ref(false)
const simulating = ref(false)
const telemetryPayload = ref('{\n  "temperature": 31.5,\n  "humidity": 66\n}')
const eventPayload = ref('{\n  "eventIdentifier": "highTemperature",\n  "eventType": "warn",\n  "temperature": 31.5\n}')
const commandResponsePayload = ref('{\n  "commandId": "CMD_DEMO_001",\n  "status": "success",\n  "result": {\n    "message": "ok"\n  }\n}')

async function loadDevices() {
  try {
    devices.value = await listDevices()
    if (!selectedDeviceId.value && devices.value.length) {
      selectedDeviceId.value = devices.value[0].deviceId
    }
  } catch {
    devices.value = []
    ElMessage.error('加载设备列表失败')
  }
}

async function loadAccess(deviceId) {
  if (!deviceId) {
    access.value = null
    return
  }
  loading.value = true
  try {
    const device = devices.value.find(d => d.deviceId === deviceId)
    const [accessData, thingModel] = await Promise.all([
      getMqttAccess(deviceId),
      device?.productId ? getThingModel(device.productId) : Promise.resolve(null),
    ])
    access.value = accessData
    const properties = thingModel?.properties || []
    const events = thingModel?.events || []
    telemetryPayload.value = buildTelemetryPayload(properties)
    eventPayload.value = buildEventPayload(events)
    commandResponsePayload.value = formatPayload(accessData.commandResponsePayloadExample) || commandResponsePayload.value
  } catch {
    access.value = null
    ElMessage.error('加载 MQTT 接入信息失败')
  } finally {
    loading.value = false
  }
}

watch(selectedDeviceId, (id) => {
  loadAccess(id)
})

onMounted(async () => {
  await loadDevices()
  if (selectedDeviceId.value) {
    await loadAccess(selectedDeviceId.value)
  }
})

async function copyText(text) {
  if (!text) return
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}

function formatPayload(raw) {
  if (!raw) return ''
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
}

function propertyDefaultValue(prop) {
  const t = (prop.dataType || '').toLowerCase()
  if (t === 'boolean') return false
  if (t === 'string') return ''
  if (t === 'int' || t === 'integer') {
    const min = prop.minValue != null ? Number(prop.minValue) : null
    const max = prop.maxValue != null ? Number(prop.maxValue) : null
    if (min != null && max != null) return Math.round((min + max) / 2)
    if (min != null) return min
    return 0
  }
  if (t === 'double' || t === 'float' || t === 'number') {
    const min = prop.minValue != null ? Number(prop.minValue) : null
    const max = prop.maxValue != null ? Number(prop.maxValue) : null
    if (min != null && max != null) return Math.round(((min + max) / 2) * 10) / 10
    if (min != null) return min
    return 0.0
  }
  return null
}

function buildTelemetryPayload(properties) {
  if (!properties || !properties.length) return JSON.stringify({ temperature: 31.5, humidity: 66 }, null, 2)
  const obj = {}
  for (const p of properties) {
    obj[p.identifier] = propertyDefaultValue(p)
  }
  return JSON.stringify(obj, null, 2)
}

function buildEventPayload(events) {
  if (!events || !events.length) return JSON.stringify({ eventIdentifier: 'info', eventType: 'info' }, null, 2)
  const warnEvt = events.find(e => e.eventType === 'warn') || events[0]
  return JSON.stringify({ eventIdentifier: warnEvt.identifier, eventType: warnEvt.eventType }, null, 2)
}

function assertJson(text) {
  try {
    JSON.parse(text)
    return true
  } catch {
    ElMessage.error('Payload 必须是合法 JSON')
    return false
  }
}

async function runSimulation(action, successText, needsJson = false) {
  if (!selectedDeviceId.value || simulating.value) return
  if (needsJson && !assertJson(needsJson)) return
  simulating.value = true
  try {
    await action()
    ElMessage.success(successText)
  } finally {
    simulating.value = false
  }
}

function markOnline() {
  return runSimulation(() => simulateDeviceOnline(selectedDeviceId.value), '设备已上线')
}

function markOffline() {
  return runSimulation(() => simulateDeviceOffline(selectedDeviceId.value), '设备已离线')
}

function submitTelemetry() {
  return runSimulation(
    () => simulateTelemetry(selectedDeviceId.value, telemetryPayload.value),
    '遥测已上报',
    telemetryPayload.value,
  )
}

function submitEvent() {
  return runSimulation(
    () => simulateEvent(selectedDeviceId.value, eventPayload.value),
    '事件已上报',
    eventPayload.value,
  )
}

function submitCommandResponse() {
  return runSimulation(
    () => simulateCommandResponse(selectedDeviceId.value, commandResponsePayload.value),
    '命令响应已返回',
    commandResponsePayload.value,
  )
}
</script>

<template>
  <div class="page">
    <!-- Device selector -->
    <div class="toolbar">
      <label class="toolbar-label">选择设备</label>
      <select v-model="selectedDeviceId" class="device-select" :disabled="!devices.length">
        <option v-if="!devices.length" value="" disabled>暂无设备</option>
        <option v-for="d in devices" :key="d.deviceId" :value="d.deviceId">
          {{ d.deviceName }} ({{ d.deviceId }})
        </option>
      </select>
    </div>

    <div v-if="loading" class="loading-hint">加载中…</div>

    <template v-else-if="access">
      <div class="section-grid">
        <!-- Connection Config -->
        <div class="doc-card">
          <h3>MQTT.fx 连接配置</h3>
          <div class="config-list">
            <div class="config-row">
              <span class="config-label">Broker Host</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.host }}</span>
                <button class="copy-btn" title="复制" @click="copyText(access.host)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
            <div class="config-row">
              <span class="config-label">Port</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.port }}</span>
                <button class="copy-btn" title="复制" @click="copyText(String(access.port))"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
            <div class="config-row">
              <span class="config-label">Protocol</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.protocol }}</span>
                <button class="copy-btn" title="复制" @click="copyText(access.protocol)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
            <div class="config-row">
              <span class="config-label">Client ID</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.clientId }}</span>
                <button class="copy-btn" title="复制" @click="copyText(access.clientId)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
            <div class="config-row">
              <span class="config-label">Username</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.username }}</span>
                <button class="copy-btn" title="复制" @click="copyText(access.username)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
            <div class="config-row">
              <span class="config-label">Password</span>
              <div class="config-right">
                <span class="config-val mono">{{ access.password }}</span>
                <button class="copy-btn" title="复制" @click="copyText(access.password)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
              </div>
            </div>
          </div>
        </div>

        <!-- Built-in Simulator -->
        <div class="doc-card simulator-card">
          <div class="sim-head">
            <h3>内置模拟器</h3>
            <div class="sim-actions">
              <button class="sim-btn" :disabled="simulating" @click="markOnline">上线</button>
              <button class="sim-btn ghost" :disabled="simulating" @click="markOffline">离线</button>
            </div>
          </div>
          <div class="sim-form">
            <!-- Telemetry -->
            <div class="payload-section">
              <label>Telemetry Payload</label>
              <textarea v-model="telemetryPayload" rows="5" class="sim-textarea" spellcheck="false" />
              <button class="sim-btn" :disabled="simulating" @click="submitTelemetry">上报遥测</button>
            </div>

            <!-- Event -->
            <div class="payload-section">
              <label>Event Payload</label>
              <textarea v-model="eventPayload" rows="4" class="sim-textarea" spellcheck="false" />
              <button class="sim-btn" :disabled="simulating" @click="submitEvent">上报事件</button>
            </div>

            <!-- Command Response -->
            <div class="payload-section">
              <label>Command Response Payload</label>
              <textarea v-model="commandResponsePayload" rows="5" class="sim-textarea" spellcheck="false" />
              <button class="sim-btn" :disabled="simulating" @click="submitCommandResponse">返回命令响应</button>
            </div>
          </div>
        </div>
      </div>

      <!-- Topics -->
      <div class="section-title">Topic 规范</div>
      <div class="code-card">
        <div class="code-header">
          <span class="code-label">遥测上报 (telemetryTopic)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.telemetryTopic)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ access.telemetryTopic }}</pre>

        <div class="code-header">
          <span class="code-label">事件上报 (eventTopic)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.eventTopic)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ access.eventTopic }}</pre>

        <div class="code-header">
          <span class="code-label">命令订阅 (commandSubscribeTopic)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.commandSubscribeTopic)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ access.commandSubscribeTopic }}</pre>

        <div class="code-header">
          <span class="code-label">命令响应 (commandResponseTopic)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.commandResponseTopic)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ access.commandResponseTopic }}</pre>

        <div class="code-header">
          <span class="code-label">影子 delta (shadowDeltaTopic)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.shadowDeltaTopic)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ access.shadowDeltaTopic }}</pre>
      </div>

      <!-- Payload examples -->
      <div class="section-title">Payload 示例</div>
      <div class="code-card">
        <div class="code-header">
          <span class="code-label">遥测 Payload (telemetryPayloadExample)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.telemetryPayloadExample)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ formatPayload(access.telemetryPayloadExample) }}</pre>

        <div class="code-header">
          <span class="code-label">命令响应 Payload (commandResponsePayloadExample)</span>
          <button class="copy-btn" title="复制" @click="copyText(access.commandResponsePayloadExample)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg></button>
        </div>
        <pre class="code-block">{{ formatPayload(access.commandResponsePayloadExample) }}</pre>
      </div>
    </template>

    <div v-else-if="!loading" class="empty">
      <p>{{ devices.length ? '请选择设备查看 MQTT 接入信息' : '暂无设备，请先注册设备' }}</p>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: none; }

/* Toolbar / Device selector */
.toolbar {
  display: flex; align-items: center; gap: 12px; margin-bottom: 24px;
  background: var(--card); border-radius: 12px; padding: 14px 20px;
  box-shadow: var(--shadow);
}
.toolbar-label {
  font-size: 13px; font-weight: 600; color: var(--text2);
  flex-shrink: 0; white-space: nowrap;
}
.device-select {
  flex: 1; max-width: 420px; height: 38px; padding: 0 14px;
  border: 1.5px solid rgba(0,0,0,0.08); border-radius: 8px;
  background: #fff; font: inherit; font-size: 13px; color: var(--text);
  outline: none; cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.device-select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }

.loading-hint, .empty {
  text-align: center; padding: 60px 20px; color: var(--text2); font-size: 14px;
}

/* Two-column grid */
.section-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 28px; }
.doc-card {
  background: var(--card); border-radius: 14px; padding: 24px;
  box-shadow: var(--shadow);
}
.doc-card h3 {
  font-size: 15px; font-weight: 700; margin-bottom: 18px;
  padding-bottom: 14px; border-bottom: 1px solid var(--line);
}

/* Config rows with zebra striping */
.config-list { display: flex; flex-direction: column; }
.config-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 10px 12px; font-size: 14px; gap: 12px;
  border-radius: 8px; margin: 0 -4px;
  transition: background 0.12s;
}
.config-row:nth-child(even) { background: rgba(0,0,0,0.02); }
.config-row:hover { background: rgba(0,122,255,0.04); }
.config-label {
  color: var(--text2); flex-shrink: 0; font-weight: 500; font-size: 13px;
}
.config-right {
  display: flex; align-items: center; gap: 8px; min-width: 0;
}
.config-val {
  text-align: right; word-break: break-all;
  background: rgba(0,0,0,0.03); padding: 3px 10px; border-radius: 6px;
}
.mono { font-family: var(--mono); font-size: 12.5px; }

/* Copy button (icon) */
.copy-btn {
  width: 30px; height: 30px; border: 1px solid rgba(0,0,0,0.08); border-radius: 7px;
  background: transparent; color: var(--text3); cursor: pointer;
  display: grid; place-items: center;
  transition: all 0.15s; flex-shrink: 0;
}
.copy-btn:hover { background: rgba(0,122,255,0.06); color: var(--accent); border-color: rgba(0,122,255,0.15); }
.copy-btn svg { width: 14px; height: 14px; }

/* Simulator card */
.simulator-card { min-width: 0; display: flex; flex-direction: column; }
.sim-head {
  display: flex; justify-content: space-between; gap: 12px;
  align-items: center; margin-bottom: 14px;
  padding-bottom: 14px; border-bottom: 1px solid var(--line);
}
.sim-head h3 { margin-bottom: 0; padding-bottom: 0; border-bottom: none; }
.sim-actions { display: flex; gap: 8px; }
.sim-form { display: grid; gap: 8px; flex: 1; }
.sim-form label {
  margin-top: 8px; color: var(--text2);
  font-size: 11px; font-weight: 700;
  text-transform: uppercase; letter-spacing: 0.05em;
}

/* Payload sections */
.payload-section { margin-bottom: 12px; }
.payload-section label {
  display: block; margin-bottom: 6px; color: var(--text2);
  font-size: 11px; font-weight: 700;
  text-transform: uppercase; letter-spacing: 0.05em;
}
.sim-textarea {
  width: 100%; resize: vertical; margin-bottom: 8px;
  border: 1.5px solid rgba(0,0,0,0.08); border-radius: 8px;
  padding: 10px 12px;
  font-family: var(--mono); font-size: 12px; line-height: 1.6;
  background: #fafbfc; color: var(--text);
  outline: none; transition: border-color 0.15s;
}
.sim-textarea:focus { border-color: var(--accent); background: #fff; }
.sim-btn {
  justify-self: start; height: 34px; padding: 0 16px;
  border: none; border-radius: 8px;
  background: var(--accent); color: #fff;
  cursor: pointer; font: inherit; font-size: 12px; font-weight: 600;
  transition: background 0.15s, transform 0.1s;
}
.sim-btn:hover { background: var(--accent-h); }
.sim-btn:active { transform: scale(0.97); }
.sim-btn.ghost {
  border: 1px solid var(--line); background: #fff; color: var(--text2);
}
.sim-btn.ghost:hover { border-color: var(--line-strong); background: #f8fbff; color: var(--text); }
.sim-btn:disabled { cursor: not-allowed; opacity: 0.5; }

/* Section titles */
.section-title {
  font-size: 15px; font-weight: 700; margin-bottom: 12px;
  display: flex; align-items: center; gap: 8px;
}
.section-title::before {
  content: ''; width: 3px; height: 16px; border-radius: 2px;
  background: var(--accent); display: inline-block;
}

/* Code card */
.code-card {
  background: var(--card); border-radius: 14px; padding: 8px 20px 20px;
  box-shadow: var(--shadow); margin-bottom: 24px;
}
.code-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 16px; padding-top: 14px;
  border-top: 1px solid rgba(0,0,0,0.04);
}
.code-header:first-child { margin-top: 8px; padding-top: 0; border-top: none; }
.code-label {
  font-size: 11px; font-weight: 700; color: var(--text2);
  text-transform: uppercase; letter-spacing: 0.05em;
}
.code-block {
  font-family: var(--mono); font-size: 13px; line-height: 1.6;
  color: var(--text); background: #f6f8fa; border-radius: 8px;
  padding: 12px 14px; margin: 8px 0 0;
  overflow-x: auto; white-space: pre-wrap; word-break: break-word;
  border: 1px solid rgba(0,0,0,0.04);
}

@media (max-width: 900px) {
  .section-grid { grid-template-columns: 1fr; }
  .config-row { flex-direction: column; align-items: flex-start; gap: 6px; }
  .config-right { width: 100%; justify-content: space-between; }
}
</style>
