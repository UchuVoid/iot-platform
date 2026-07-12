<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { listDevices, getLatestTelemetry, listTelemetryHistory, getDeviceShadow } from '@/api/devices'
import { formatDateTime, parseJsonObject } from '@/utils/format'

const loading = ref(true)
const devices = ref([])
const selectedDeviceId = ref('')
const latest = ref(null)
const history = ref([])
const shadow = ref(null)
const activeTab = ref('history')

const shadowState = computed(() => {
  const data = parseJsonObject(shadow.value?.shadowData, {})
  return data.state || { reported: {}, desired: {}, delta: {} }
})

function fmtPayload(p) {
  try {
    return JSON.stringify(JSON.parse(p))
  } catch {
    return p || '—'
  }
}

async function loadDeviceData(deviceId) {
  if (!deviceId) {
    latest.value = null
    history.value = []
    shadow.value = null
    return
  }
  loading.value = true
  try {
    const [latestData, historyData, shadowData] = await Promise.all([
      getLatestTelemetry(deviceId, { silentError: true }).catch(() => null),
      listTelemetryHistory(deviceId, 100).catch(() => []),
      getDeviceShadow(deviceId).catch(() => null),
    ])
    latest.value = latestData
    history.value = historyData || []
    shadow.value = shadowData
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  devices.value = (await listDevices()) || []
  if (devices.value.length > 0) {
    selectedDeviceId.value = devices.value[0].deviceId
  } else {
    loading.value = false
  }
})

watch(selectedDeviceId, loadDeviceData, { immediate: true })
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <div class="device-select">
        <label>选择设备</label>
        <select v-model="selectedDeviceId">
          <option value="" disabled>请选择设备</option>
          <option v-for="d in devices" :key="d.deviceId" :value="d.deviceId">
            {{ d.deviceName || d.deviceId }} ({{ d.deviceId }})
          </option>
        </select>
      </div>
    </div>

    <div v-if="selectedDeviceId" class="stats-row">
      <div class="stat-card">
        <span class="stat-val sm mono">{{ latest ? fmtPayload(latest.payload) : '—' }}</span>
        <span class="stat-label">最新遥测</span>
      </div>
      <div class="stat-card">
        <span class="stat-val">{{ formatDateTime(latest?.reportedTime) }}</span>
        <span class="stat-label">最后上报</span>
      </div>
      <div class="stat-card">
        <span class="stat-val">v{{ shadow?.version ?? '—' }}</span>
        <span class="stat-label">影子版本</span>
      </div>
      <div class="stat-card">
        <span class="stat-val">{{ history.length }}</span>
        <span class="stat-label">历史记录</span>
      </div>
    </div>

    <div class="segmented">
      <button :class="{ active: activeTab === 'history' }" @click="activeTab = 'history'">遥测历史</button>
      <button :class="{ active: activeTab === 'shadow' }" @click="activeTab = 'shadow'">设备影子</button>
    </div>

    <div v-if="activeTab === 'history'" class="table-card">
      <table class="apple-table">
        <thead><tr><th>ID</th><th>设备</th><th>产品</th><th>上报数据</th><th>时间</th></tr></thead>
        <tbody>
          <tr v-for="r in history" :key="r.id">
            <td class="mono">{{ r.id }}</td>
            <td class="mono">{{ r.deviceId }}</td>
            <td>{{ r.productId }}</td>
            <td class="payload-cell mono">{{ fmtPayload(r.payload) }}</td>
            <td class="time">{{ formatDateTime(r.reportedTime) }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="history.length === 0" class="empty">暂无遥测数据</div>
      <div v-if="!loading && history.length" class="table-footer">
        显示 1 至 {{ history.length }} 共 {{ history.length }} 条结果
      </div>
    </div>

    <div v-else class="shadow-grid">
      <div class="json-box">
        <div class="json-header">reported</div>
        <pre class="json-code">{{ JSON.stringify(shadowState.reported || {}, null, 2) }}</pre>
      </div>
      <div class="json-box tint-blue">
        <div class="json-header">desired</div>
        <pre class="json-code">{{ JSON.stringify(shadowState.desired || {}, null, 2) }}</pre>
      </div>
      <div class="json-box tint-amber">
        <div class="json-header">delta</div>
        <pre class="json-code">{{ JSON.stringify(shadowState.delta || {}, null, 2) }}</pre>
      </div>
      <div v-if="!loading && !shadow" class="empty shadow-empty">暂无影子数据</div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.toolbar { margin-bottom: 20px; }
.device-select label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 6px; }
.device-select select {
  width: 320px; height: 40px; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 10px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; background: var(--card); box-shadow: var(--shadow);
}
.device-select select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }

.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow); display: flex; flex-direction: column; gap: 4px; min-width: 0;
}
.stat-val { font-size: 22px; font-weight: 700; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.stat-val.sm { font-size: 14px; font-weight: 500; }
.stat-label { font-size: 13px; color: var(--text2); }

.segmented {
  display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; margin-bottom: 16px;
}
.segmented button {
  padding: 6px 16px; border: none; border-radius: 6px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; }
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th { text-align: left; padding: 12px 16px; font-size: 12px; font-weight: 600; color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em; border-bottom: 1px solid rgba(0,0,0,0.06); }
.apple-table td { padding: 14px 16px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }

.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.payload-cell { max-width: 300px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }

.shadow-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.json-box {
  background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden;
}
.json-box.tint-blue .json-header { background: rgba(0,122,255,0.08); color: var(--accent); }
.json-box.tint-amber .json-header { background: rgba(255,159,10,0.1); color: var(--warn); }
.json-header {
  padding: 10px 14px; font-size: 13px; font-weight: 600;
  background: rgba(0,0,0,0.03); border-bottom: 1px solid rgba(0,0,0,0.06);
}
.json-code {
  margin: 0; padding: 14px; font-family: var(--mono); font-size: 12px;
  line-height: 1.5; color: var(--text2); overflow: auto; max-height: 320px;
}

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
.table-footer {
  padding: 12px 16px; font-size: 13px; color: var(--text2);
  border-top: 1px solid var(--line);
}
.shadow-empty { grid-column: 1 / -1; background: var(--card); border-radius: 12px; box-shadow: var(--shadow); }

@media (max-width: 900px) {
  .shadow-grid { grid-template-columns: 1fr; }
  .stats-row { flex-wrap: wrap; }
  .stat-card { min-width: calc(50% - 6px); }
}
</style>
