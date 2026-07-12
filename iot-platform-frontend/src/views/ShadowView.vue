<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { storeToRefs } from 'pinia'
import {
  listDevices,
  getDevice,
  getDeviceShadow,
  getLatestTelemetry,
  updateDeviceDesired,
} from '@/api/devices'
import { formatDateTime, parseJsonObject, prettyJson, statusText } from '@/utils/format'
import { useRealtimeStore } from '@/stores/realtime'

const devices = ref([])
const selectedDeviceId = ref('')
const device = ref(null)
const shadow = ref(null)
const latest = ref(null)
const loading = ref(false)
const desiredText = ref('')
const saving = ref(false)

const { lastShadow, lastTelemetry, lastDevice } = storeToRefs(useRealtimeStore())

const state = computed(() => parseJsonObject(shadow.value?.shadowData).state || {})
const reported = computed(() => state.value.reported || {})
const desired = computed(() => state.value.desired || {})
const delta = computed(() => state.value.delta || {})

const flowSteps = [
  { step: 1, title: '前端修改 desired', desc: '如 threshold = 30' },
  { step: 2, title: '后端生成 delta', desc: '保存到 device_shadow' },
  { step: 3, title: 'MQTT 下发命令', desc: 'publish 到 shadow/delta topic' },
  { step: 4, title: '设备响应更新', desc: 'delta cleared, version +1' },
]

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

async function loadShadowData(deviceId) {
  if (!deviceId) {
    device.value = null
    shadow.value = null
    latest.value = null
    desiredText.value = '{}'
    return
  }
  loading.value = true
  try {
    const [dev, sh, tel] = await Promise.all([
      getDevice(deviceId),
      getDeviceShadow(deviceId),
      getLatestTelemetry(deviceId, { silentError: true }).catch(() => null),
    ])
    device.value = dev
    shadow.value = sh
    latest.value = tel
    const parsedState = parseJsonObject(sh?.shadowData).state || {}
    desiredText.value = prettyJson(parsedState.desired || {})
  } catch {
    device.value = null
    shadow.value = null
    latest.value = null
    desiredText.value = '{}'
    ElMessage.error('加载影子数据失败')
  } finally {
    loading.value = false
  }
}

watch(selectedDeviceId, (id) => {
  loadShadowData(id)
})

watch(lastShadow, (msg) => {
  if (msg?.deviceId === selectedDeviceId.value) {
    shadow.value = msg
    desiredText.value = prettyJson(parseJsonObject(msg?.shadowData).state?.desired || {})
  }
})

watch(lastTelemetry, (msg) => {
  if (msg?.deviceId === selectedDeviceId.value) {
    latest.value = msg
  }
})

watch(lastDevice, (msg) => {
  if (msg?.deviceId === selectedDeviceId.value && device.value) {
    device.value.status = msg.status
  }
})

onMounted(async () => {
  await loadDevices()
  if (selectedDeviceId.value) {
    await loadShadowData(selectedDeviceId.value)
  }
})

async function submitDesired() {
  let parsed
  try {
    parsed = JSON.parse(desiredText.value)
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('invalid')
    }
  } catch {
    ElMessage.error('desired 必须是合法的 JSON 对象')
    return
  }
  saving.value = true
  try {
    await updateDeviceDesired(selectedDeviceId.value, JSON.stringify(parsed))
    ElMessage.success('desired 已更新')
    await loadShadowData(selectedDeviceId.value)
  } catch {
    /* request interceptor shows error */
  } finally {
    saving.value = false
  }
}

function statusLabel(status) {
  return statusText[status] || status || '—'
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

    <template v-else-if="shadow">
      <!-- Summary -->
      <div class="stats-row">
        <div class="stat-card">
          <span class="stat-val">v{{ shadow.version ?? 0 }}</span>
          <span class="stat-label">影子版本</span>
        </div>
        <div class="stat-card">
          <span class="stat-val">{{ Object.keys(reported).length }}</span>
          <span class="stat-label">reported 属性</span>
        </div>
        <div class="stat-card">
          <span class="stat-val">{{ Object.keys(desired).length }}</span>
          <span class="stat-label">desired 属性</span>
        </div>
        <div class="stat-card c-amber">
          <span class="stat-val">{{ Object.keys(delta).length }}</span>
          <span class="stat-label">待同步 delta</span>
        </div>
      </div>

      <div class="shadow-layout">
        <!-- Left: Flow -->
        <div class="flow-panel">
          <h3>影子同步流程</h3>
          <div class="flow-steps">
            <div v-for="s in flowSteps" :key="s.step" class="flow-step">
              <div class="step-num">{{ s.step }}</div>
              <div class="step-content">
                <div class="step-title">{{ s.title }}</div>
                <div class="step-desc">{{ s.desc }}</div>
              </div>
            </div>
          </div>

          <div v-if="device" class="device-info">
            <div class="info-row"><span class="label">所属产品</span><span>{{ device.productName || '—' }}</span></div>
            <div class="info-row">
              <span class="label">在线状态</span>
              <span class="status-dot" :class="device.status">{{ statusLabel(device.status) }}</span>
            </div>
            <div class="info-row">
              <span class="label">最后上报</span>
              <span>{{ formatDateTime(latest?.reportedTime) }}</span>
            </div>
            <div class="info-row">
              <span class="label">影子更新</span>
              <span>{{ formatDateTime(shadow.updatedTime) }}</span>
            </div>
          </div>
        </div>

        <!-- Right: JSON -->
        <div class="json-panel">
          <div class="json-grid">
            <div class="json-box">
              <div class="json-header">reported</div>
              <pre class="json-code">{{ prettyJson(reported) }}</pre>
            </div>
            <div class="json-box tint-blue">
              <div class="json-header">desired</div>
              <pre class="json-code">{{ prettyJson(desired) }}</pre>
            </div>
            <div class="json-box tint-amber">
              <div class="json-header">delta</div>
              <pre class="json-code">{{ prettyJson(delta) }}</pre>
            </div>
          </div>
        </div>
      </div>

      <!-- Desired editor -->
      <div class="section-title">编辑 desired</div>
      <div class="editor-card">
        <p class="editor-desc">修改下方 JSON 后提交，后端将重新计算 delta 并同步到设备。</p>
        <textarea
          v-model="desiredText"
          class="desired-textarea"
          rows="8"
          spellcheck="false"
          placeholder='{"mode":"eco","threshold":30}'
        />
        <div class="editor-actions">
          <button class="btn-ghost" @click="desiredText = prettyJson(desired)">重置</button>
          <button class="btn-primary" :disabled="saving || !selectedDeviceId" @click="submitDesired">
            {{ saving ? '提交中…' : '提交 desired' }}
          </button>
        </div>
      </div>
    </template>

    <div v-else-if="!loading" class="empty">
      <p>{{ devices.length ? '请选择设备查看影子' : '暂无设备，请先注册设备' }}</p>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.toolbar {
  display: flex; align-items: center; gap: 12px; margin-bottom: 20px;
}
.toolbar-label { font-size: 13px; font-weight: 500; color: var(--text2); }
.device-select {
  min-width: 280px; height: 36px; padding: 0 12px;
  border: 1.5px solid rgba(0,0,0,0.08); border-radius: 8px;
  background: var(--card); font: inherit; font-size: 13px; color: var(--text);
  outline: none; cursor: pointer;
}
.device-select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }

.loading-hint, .empty {
  text-align: center; padding: 48px 20px; color: var(--text2); font-size: 14px;
}

.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow); display: flex; flex-direction: column; gap: 4px;
}
.stat-val { font-size: 28px; font-weight: 700; }
.stat-label { font-size: 13px; color: var(--text2); }
.stat-card.c-amber .stat-val { color: var(--warn); }

.shadow-layout { display: flex; gap: 16px; margin-bottom: 24px; }

.flow-panel {
  width: 320px; flex-shrink: 0;
  background: var(--card); border-radius: 12px; padding: 24px; box-shadow: var(--shadow);
}
.flow-panel h3 { font-size: 16px; font-weight: 600; margin-bottom: 16px; }

.flow-steps { margin-bottom: 20px; }
.flow-step {
  display: flex; gap: 12px; align-items: flex-start; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}
.flow-step:last-child { border-bottom: none; }
.step-num {
  width: 28px; height: 28px; border-radius: 50%; flex-shrink: 0;
  background: var(--accent); color: #fff;
  display: grid; place-items: center; font-size: 13px; font-weight: 600;
}
.step-title { font-size: 14px; font-weight: 500; }
.step-desc { font-size: 12px; color: var(--text2); margin-top: 2px; }

.device-info { border-top: 1px solid rgba(0,0,0,0.06); padding-top: 16px; }
.info-row {
  display: flex; justify-content: space-between; padding: 8px 0;
  font-size: 13px; border-bottom: 1px solid rgba(0,0,0,0.04);
}
.info-row:last-child { border-bottom: none; }
.info-row .label { color: var(--text2); }
.status-dot { font-weight: 500; }
.status-dot.online { color: var(--success); }
.status-dot.offline { color: var(--text2); }
.status-dot.inactive { color: var(--warn); }

.json-panel { flex: 1; min-width: 0; }
.json-grid { display: flex; flex-direction: column; gap: 12px; }
.json-box {
  background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow);
}
.json-box.tint-blue { background: rgba(0,122,255,0.03); }
.json-box.tint-amber { background: rgba(255,159,10,0.03); }
.json-header {
  font-size: 12px; font-weight: 600; text-transform: uppercase;
  letter-spacing: 0.04em; color: var(--text2); margin-bottom: 8px;
}
.json-code {
  font-family: var(--mono); font-size: 13px; line-height: 1.6;
  color: var(--text); background: rgba(0,0,0,0.02); border-radius: 8px;
  padding: 12px; margin: 0; overflow-x: auto; white-space: pre-wrap; word-break: break-word;
}

.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

.editor-card {
  background: var(--card); border-radius: 12px; padding: 20px 24px;
  box-shadow: var(--shadow);
}
.editor-desc { font-size: 13px; color: var(--text2); margin: 0 0 12px; line-height: 1.5; }
.desired-textarea {
  width: 100%; padding: 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font-family: var(--mono); font-size: 13px; line-height: 1.6;
  color: var(--text); background: rgba(0,0,0,0.02); resize: vertical;
  outline: none; box-sizing: border-box;
}
.desired-textarea:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.editor-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 12px; }

.btn-primary {
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px;
  font-weight: 600; cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }
.btn-ghost {
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: rgba(0,0,0,0.04); color: var(--text2); font: inherit; font-size: 13px;
  font-weight: 500; cursor: pointer; transition: background 0.15s;
}
.btn-ghost:hover { background: rgba(0,0,0,0.08); }

@media (max-width: 900px) {
  .shadow-layout { flex-direction: column; }
  .flow-panel { width: 100%; }
}
</style>
