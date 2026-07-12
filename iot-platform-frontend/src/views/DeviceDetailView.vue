<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { storeToRefs } from 'pinia'
import {
  getDevice,
  getLatestTelemetry,
  listTelemetryHistory,
  getDeviceShadow,
  updateDeviceDesired,
  listDeviceConnectLogs,
  listDeviceEvents,
} from '@/api/devices'
import { getThingModel } from '@/api/products'
import { sendCommand, listCommands } from '@/api/commands'
import { confirmAlertRecord, listAlertRecords } from '@/api/alerts'
import { formatDateTime, parseJsonObject, prettyJson, statusText } from '@/utils/format'
import { useRealtimeStore } from '@/stores/realtime'

const route = useRoute()
const router = useRouter()
const deviceId = computed(() => route.params.id)
const activeTab = ref('info')
const loading = ref(true)

const device = ref(null)
const latest = ref(null)
const history = ref([])
const shadow = ref(null)
const thingModel = ref({ properties: [], services: [], events: [] })
const commands = ref([])
const connectLogs = ref([])
const alertRecords = ref([])
const eventLogs = ref([])

const desiredText = ref('{}')
const desiredControls = ref({})
const selectedService = ref('')
const paramsText = ref('{}')
const dataPropertyFilter = ref('')
const dataNameSearch = ref('')
const showDataChart = ref(false)
const chartRef = ref(null)
let chartInstance = null

const { lastTelemetry, lastShadow, lastCommand, lastAlert } = storeToRefs(useRealtimeStore())

const state = computed(() => parseJsonObject(shadow.value?.shadowData).state || {})
const reported = computed(() => state.value.reported || {})
const desired = computed(() => state.value.desired || {})
const delta = computed(() => state.value.delta || {})
const shadowProperties = computed(() => thingModel.value.properties || [])
const latestPayload = computed(() => parseJsonObject(latest.value?.payload))
const dataProperties = computed(() => {
  const keyword = dataNameSearch.value.trim().toLowerCase()
  return shadowProperties.value.filter((property) => {
    if (dataPropertyFilter.value && property.identifier !== dataPropertyFilter.value) return false
    if (!keyword) return true
    return `${property.name || ''} ${property.identifier || ''}`.toLowerCase().includes(keyword)
  })
})
const shadowSummaryGroups = computed(() => [
  {
    key: 'reported',
    title: 'reported',
    label: '设备实际上报',
    source: reported.value,
  },
  {
    key: 'desired',
    title: 'desired',
    label: '平台期望状态',
    source: desired.value,
  },
  {
    key: 'delta',
    title: 'delta',
    label: '待同步差异',
    source: delta.value,
  },
])
const latestConnectLog = computed(() => connectLogs.value[0] || null)
const connectStats = computed(() => {
  const online = connectLogs.value.filter((log) => log.eventType === 'online').length
  const offline = connectLogs.value.filter((log) => log.eventType === 'offline').length
  return {
    total: connectLogs.value.length,
    online,
    offline,
  }
})

const tabs = [
  { key: 'info', label: '基本信息' },
  { key: 'runtime', label: '运行状态' },
  { key: 'data', label: '数据采集' },
  { key: 'stats', label: '监测统计' },
  { key: 'events', label: '事件日志' },
  { key: 'shadow', label: '设备影子' },
  { key: 'commands', label: '命令记录' },
  { key: 'alerts', label: '告警记录' },
  { key: 'connect', label: '上下线记录' },
]

function statusLabel(s) {
  return statusText[s] || s || '—'
}

function statusClass(s) {
  return { online: s === 'online', offline: s === 'offline', inactive: s === 'inactive' }
}

function connectEventLabel(type) {
  if (type === 'online') return '上线'
  if (type === 'offline') return '下线'
  return type || '未知'
}

function connectEventClass(type) {
  return { online: type === 'online', offline: type === 'offline' }
}

function connectReasonText(reason) {
  if (!reason) return '无附加说明'
  if (reason === 'mqtt client connected') return 'MQTT 客户端连接成功'
  if (reason === 'mqtt client disconnected') return 'MQTT 客户端断开连接'
  return reason
}

function buildDesiredControls(value) {
  const next = {}
  const desiredState = value || {}
  shadowProperties.value.forEach((property) => {
    const currentValue = desiredState[property.identifier]
      ?? reported.value[property.identifier]
      ?? defaultPropertyValue(property)
    next[property.identifier] = normalizeControlValue(property, currentValue)
  })
  desiredControls.value = next
}

function defaultPropertyValue(property) {
  if (property.dataType === 'boolean') return false
  if (property.dataType === 'string') return ''
  if (property.minValue !== null && property.minValue !== undefined && property.minValue !== '') {
    return Number(property.minValue)
  }
  return 0
}

function normalizeControlValue(property, value) {
  if (property.dataType === 'boolean') return value === true || value === 'true'
  if (property.dataType === 'int') return Number.parseInt(value ?? 0, 10)
  if (property.dataType === 'double') return Number(value ?? 0)
  return value == null ? '' : String(value)
}

function propertyDisplayValue(property, source) {
  const value = source?.[property.identifier]
  if (value === undefined || value === null || value === '') return '-'
  if (property.dataType === 'boolean') return value ? '开启' : '关闭'
  return `${value}${property.unit || ''}`
}

function shadowSummaryEntries(source) {
  if (shadowProperties.value.length) {
    return shadowProperties.value.map((property) => {
      const rawValue = source?.[property.identifier]
      return {
        key: property.identifier,
        name: controlLabel(property),
        identifier: property.identifier,
        value: propertyDisplayValue(property, source),
        empty: rawValue === undefined || rawValue === null || rawValue === '',
      }
    })
  }
  return Object.entries(source || {}).map(([key, value]) => ({
    key,
    name: key,
    identifier: key,
    value: value === undefined || value === null || value === '' ? '-' : String(value),
    empty: value === undefined || value === null || value === '',
  }))
}

function telemetryDisplayValue(property) {
  return propertyDisplayValue(property, latestPayload.value)
}

function telemetryValueClass(property) {
  const value = latestPayload.value?.[property.identifier]
  return {
    empty: value === undefined || value === null || value === '',
    boolean: property.dataType === 'boolean',
    number: ['int', 'double'].includes(property.dataType),
  }
}

function historyPayloadEntries(payload) {
  return Object.entries(parseJsonObject(payload)).slice(0, 6)
}

function resetDataFilters() {
  dataPropertyFilter.value = ''
  dataNameSearch.value = ''
  showDataChart.value = false
}

function rangeMin(property) {
  const value = Number(property.minValue)
  return Number.isFinite(value) ? value : 0
}

function rangeMax(property) {
  const value = Number(property.maxValue)
  if (Number.isFinite(value) && value > rangeMin(property)) return value
  return property.dataType === 'double' ? 100 : 100
}

function canEditDesired() {
  return true
}

function accessModeLabel(property) {
  return property.accessMode === 'read_write' ? '物模型读写' : '物模型只读'
}

function controlLabel(property) {
  if (property.identifier === 'switch') return '设备开关'
  if (property.identifier === 'brightness') return '灯光亮度'
  return property.name
}

function propertyIcon(property) {
  const text = `${property.identifier || ''} ${property.name || ''}`.toLowerCase()
  if (property.dataType === 'boolean') return '⏻'
  if (text.includes('brightness') || text.includes('亮')) return '☀'
  if (text.includes('temp') || text.includes('温')) return '℃'
  if (text.includes('humidity') || text.includes('湿')) return '%'
  return '•'
}

function syncControlsFromDesired() {
  buildDesiredControls(desired.value)
}

async function loadAll() {
  loading.value = true
  try {
    const id = deviceId.value
    device.value = await getDevice(id)
    const [tel, hist, sh, model, cmds, logs, alerts, events] = await Promise.all([
      getLatestTelemetry(id, { silentError: true }).catch(() => null),
      listTelemetryHistory(id, 100).catch(() => []),
      getDeviceShadow(id).catch(() => null),
      getThingModel(device.value.productId).catch(() => ({ properties: [], services: [], events: [] })),
      listCommands({ deviceId: id, limit: 50 }).catch(() => []),
      listDeviceConnectLogs(id).catch(() => []),
      listAlertRecords({ deviceId: id, limit: 50 }).catch(() => []),
      listDeviceEvents(id, 50).catch(() => []),
    ])
    latest.value = tel
    history.value = hist || []
    shadow.value = sh
    thingModel.value = model || { properties: [], services: [], events: [] }
    commands.value = cmds || []
    connectLogs.value = logs || []
    alertRecords.value = alerts || []
    eventLogs.value = events || []
    desiredText.value = prettyJson(parseJsonObject(sh?.shadowData).state?.desired || {})
    buildDesiredControls(parseJsonObject(sh?.shadowData).state?.desired || {})
    if (thingModel.value.services?.length && !selectedService.value) {
      selectedService.value = thingModel.value.services[0].identifier
    }
  } catch {
    ElMessage.error('加载设备详情失败')
  } finally {
    loading.value = false
    if (activeTab.value === 'stats') {
      await nextTick()
      renderChart()
    }
  }
}

function renderChart() {
  if (!chartRef.value) return
  if (!chartInstance) chartInstance = echarts.init(chartRef.value)
  const temps = []
  const humids = []
  const times = []
  ;[...history.value].reverse().forEach((row) => {
    const p = parseJsonObject(row.payload)
    times.push(formatDateTime(row.reportedTime))
    temps.push(p.temperature ?? null)
    humids.push(p.humidity ?? null)
  })
  const series = []
  if (temps.some((v) => v != null)) {
    series.push({ name: '温度', type: 'line', smooth: true, data: temps })
  }
  if (humids.some((v) => v != null)) {
    series.push({ name: '湿度', type: 'line', smooth: true, data: humids })
  }
  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: series.map((s) => s.name) },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: times },
    yAxis: { type: 'value' },
    series: series.length ? series : [{ name: '无数据', type: 'line', data: [] }],
  })
}

watch(activeTab, async (tab) => {
  if (tab === 'stats' || (tab === 'data' && showDataChart.value)) {
    await nextTick()
    renderChart()
  }
})

watch(showDataChart, async (visible) => {
  if (visible && activeTab.value === 'data') {
    await nextTick()
    renderChart()
  }
})

watch(deviceId, loadAll)

watch(lastTelemetry, (msg) => {
  if (msg?.deviceId === deviceId.value) {
    latest.value = msg
    history.value = [{ ...msg }, ...history.value].slice(0, 100)
    if (activeTab.value === 'stats') renderChart()
  }
})

watch(lastShadow, (msg) => {
  if (msg?.deviceId === deviceId.value) {
    shadow.value = msg
    desiredText.value = prettyJson(parseJsonObject(msg?.shadowData).state?.desired || {})
    buildDesiredControls(parseJsonObject(msg?.shadowData).state?.desired || {})
  }
})

watch(shadowProperties, () => {
  buildDesiredControls(desired.value)
})

watch(lastCommand, (msg) => {
  if (msg?.deviceId === deviceId.value) {
    const idx = commands.value.findIndex((c) => c.commandId === msg.commandId)
    if (idx >= 0) commands.value[idx] = { ...commands.value[idx], ...msg }
    else commands.value = [msg, ...commands.value]
  }
})

watch(lastAlert, (msg) => {
  if (msg?.deviceId === deviceId.value) {
    alertRecords.value = [msg, ...alertRecords.value.filter((item) => item.id !== msg.id)].slice(0, 50)
  }
})

async function submitDesired() {
  let parsed
  try {
    parsed = JSON.parse(desiredText.value)
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) throw new Error()
  } catch {
    ElMessage.error('desired 必须是合法的 JSON 对象')
    return
  }
  await updateDeviceDesired(deviceId.value, JSON.stringify(parsed))
  ElMessage.success('desired 已更新')
  shadow.value = await getDeviceShadow(deviceId.value)
}

async function submitDesiredControls() {
  const payload = {}
  shadowProperties.value.forEach((property) => {
    payload[property.identifier] = normalizeControlValue(property, desiredControls.value[property.identifier])
  })
  await updateDeviceDesired(deviceId.value, JSON.stringify(payload))
  ElMessage.success('desired 已更新')
  shadow.value = await getDeviceShadow(deviceId.value)
  desiredText.value = prettyJson(parseJsonObject(shadow.value?.shadowData).state?.desired || {})
  buildDesiredControls(parseJsonObject(shadow.value?.shadowData).state?.desired || {})
}

async function submitCommand() {
  let parsed
  try {
    parsed = JSON.parse(paramsText.value)
  } catch {
    ElMessage.error('命令参数必须是合法 JSON')
    return
  }
  await sendCommand(deviceId.value, {
    serviceIdentifier: selectedService.value,
    params: JSON.stringify(parsed),
  })
  ElMessage.success('命令已下发')
  commands.value = await listCommands({ deviceId: deviceId.value, limit: 50 })
}

async function confirmAlert(id) {
  await confirmAlertRecord(id)
  ElMessage.success('告警已确认')
  alertRecords.value = await listAlertRecords({ deviceId: deviceId.value, limit: 50 })
}

onMounted(loadAll)

onBeforeUnmount(() => {
  chartInstance?.dispose()
  chartInstance = null
})
</script>

<template>
  <div class="page">
    <button class="back-btn" @click="router.push('/devices')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="15 18 9 12 15 6"/></svg>
      返回设备列表
    </button>

    <div v-if="loading" class="loading">加载中…</div>

    <template v-else-if="device">
      <div class="detail-header">
        <div>
          <h2>{{ device.deviceName }}</h2>
          <p class="sub mono">{{ device.deviceId }}</p>
        </div>
        <span class="status-tag" :class="statusClass(device.status)">{{ statusLabel(device.status) }}</span>
      </div>

      <div class="segmented">
        <button
          v-for="t in tabs"
          :key="t.key"
          :class="{ active: activeTab === t.key }"
          @click="activeTab = t.key"
        >{{ t.label }}</button>
      </div>

      <div class="tab-panel">
        <!-- 基本信息 -->
        <div v-if="activeTab === 'info'" class="info-grid">
          <div class="info-row"><span>设备 ID</span><span class="mono">{{ device.deviceId }}</span></div>
          <div class="info-row"><span>节点 ID</span><span class="mono">{{ device.nodeId || '—' }}</span></div>
          <div class="info-row"><span>设备名称</span><span>{{ device.deviceName }}</span></div>
          <div class="info-row"><span>所在地</span><span>{{ device.location || '未设置所在地' }}</span></div>
          <div class="info-row"><span>产品</span><span>{{ device.productName }} ({{ device.productId }})</span></div>
          <div class="info-row"><span>产品类型</span><span>{{ device.productType }}</span></div>
          <div class="info-row"><span>密钥</span><span class="mono">{{ device.secret }}</span></div>
          <div class="info-row"><span>状态</span><span>{{ statusLabel(device.status) }}</span></div>
          <div class="info-row"><span>最后在线</span><span>{{ formatDateTime(device.lastOnlineTime) }}</span></div>
          <div class="info-row"><span>激活时间</span><span>{{ formatDateTime(device.activatedTime) }}</span></div>
          <div class="info-row"><span>创建时间</span><span>{{ formatDateTime(device.createdTime) }}</span></div>
        </div>

        <!-- 运行状态 -->
        <div v-else-if="activeTab === 'runtime'" class="info-block">
          <p>协议：MQTT 3.1.1</p>
          <p>数据格式：JSON</p>
          <p>影子版本：v{{ shadow?.version ?? 0 }}</p>
          <p>最后遥测：{{ formatDateTime(latest?.reportedTime) }}</p>
          <p class="demo-note">OTA 升级：课程演示占位（后端未接入 OTA 模块）</p>
        </div>

        <!-- 数据采集 -->
        <div v-else-if="activeTab === 'data'">
          <div class="data-toolbar">
            <select v-model="dataPropertyFilter">
              <option value="">请选择变量</option>
              <option v-for="property in shadowProperties" :key="property.id" :value="property.identifier">
                {{ property.name }} ({{ property.identifier }})
              </option>
            </select>
            <input v-model="dataNameSearch" placeholder="请输入变量名称" />
            <button class="table-action search-action">搜索</button>
            <button class="table-action muted-action" @click="resetDataFilters">重置</button>
            <label class="chart-toggle">
              <input v-model="showDataChart" type="checkbox" />
              <span>图表展示</span>
            </label>
          </div>

          <div class="telemetry-card-grid">
            <div v-for="property in dataProperties" :key="property.id" class="telemetry-card">
              <div class="telemetry-card-head">
                <strong>{{ property.name }}</strong>
                <div class="telemetry-card-actions">
                  <button type="button" class="telemetry-icon-btn" title="MQTT 上报">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M12 19V5"/>
                      <path d="M6 11l6-6 6 6"/>
                      <path d="M5 19h14"/>
                    </svg>
                  </button>
                  <button type="button" class="telemetry-icon-btn" title="趋势图">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M4 19V5"/>
                      <path d="M4 19h16"/>
                      <path d="M7 15l4-4 3 3 5-7"/>
                    </svg>
                  </button>
                  <span class="property-chip">属性</span>
                </div>
              </div>
              <div class="telemetry-value" :class="telemetryValueClass(property)">
                {{ telemetryDisplayValue(property) }}
              </div>
              <div class="telemetry-meta">
                <span>{{ property.identifier }}</span>
                <span>{{ property.dataType }}</span>
                <span v-if="property.unit">{{ property.unit }}</span>
              </div>
            </div>
          </div>
          <div v-if="!dataProperties.length" class="empty">暂无可展示的物模型属性</div>

          <div v-if="showDataChart" class="data-chart-inline">
            <div ref="chartRef" class="chart-box"></div>
          </div>

          <h4>历史上报</h4>
          <table class="apple-table">
            <thead><tr><th>时间</th><th>属性值</th></tr></thead>
            <tbody>
              <tr v-for="row in history" :key="row.id || row.reportedTime">
                <td>{{ formatDateTime(row.reportedTime) }}</td>
                <td>
                  <div class="history-chip-list">
                    <span v-for="[key, value] in historyPayloadEntries(row.payload)" :key="key">
                      {{ key }}: {{ value }}
                    </span>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
          <div v-if="!history.length" class="empty">暂无历史上报</div>
        </div>

        <!-- 监测统计 -->
        <div v-else-if="activeTab === 'stats'">
          <div ref="chartRef" class="chart-box"></div>
          <p v-if="!history.length" class="empty">暂无历史数据，请通过 MQTT.fx 上报遥测</p>
        </div>

        <!-- 事件日志 -->
        <div v-else-if="activeTab === 'events'">
          <table class="apple-table">
            <thead><tr><th>事件标识</th><th>类型</th><th>Payload</th><th>时间</th></tr></thead>
            <tbody>
              <tr v-for="event in eventLogs" :key="event.id">
                <td class="mono sm">{{ event.eventIdentifier }}</td>
                <td><span class="event-pill">{{ event.eventType || 'info' }}</span></td>
                <td class="mono sm payload-cell">{{ prettyJson(event.payload) }}</td>
                <td>{{ formatDateTime(event.eventTime) }}</td>
              </tr>
            </tbody>
          </table>
          <div v-if="!eventLogs.length" class="empty">暂无事件日志</div>
        </div>

        <!-- 设备影子 -->
        <div v-else-if="activeTab === 'shadow'">
          <div class="shadow-layout">
            <div class="shadow-control-card">
              <div class="shadow-card-head">
                <div>
                  <h4>影子状态控制</h4>
                  <p>按物模型属性直接配置 desired</p>
                </div>
                <button class="table-action" @click="syncControlsFromDesired">同步当前 desired</button>
              </div>

              <div v-if="shadowProperties.length" class="shadow-control-list">
                <div
                  v-for="property in shadowProperties"
                  :key="property.id"
                  class="shadow-control-row"
                >
                  <div class="shadow-control-label">
                    <span class="shadow-control-icon">{{ propertyIcon(property) }}</span>
                    <div>
                      <strong>{{ controlLabel(property) }}</strong>
                      <span>{{ property.identifier }} · {{ property.dataType }} · {{ accessModeLabel(property) }}</span>
                    </div>
                  </div>

                  <div class="shadow-control-main">
                    <template v-if="canEditDesired(property)">
                      <label v-if="property.dataType === 'boolean'" class="switch-control">
                        <input v-model="desiredControls[property.identifier]" type="checkbox" />
                        <span></span>
                        <em>{{ desiredControls[property.identifier] ? '开启' : '关闭' }}</em>
                      </label>

                      <div v-else-if="['int', 'double'].includes(property.dataType)" class="range-control">
                        <input
                          v-model.number="desiredControls[property.identifier]"
                          type="range"
                          :min="rangeMin(property)"
                          :max="rangeMax(property)"
                          :step="property.dataType === 'int' ? 1 : 0.1"
                        />
                        <input
                          v-model.number="desiredControls[property.identifier]"
                          class="number-input"
                          type="number"
                          :min="rangeMin(property)"
                          :max="rangeMax(property)"
                          :step="property.dataType === 'int' ? 1 : 0.1"
                        />
                        <span class="unit-label">{{ property.unit || '' }}</span>
                      </div>

                      <input
                        v-else
                        v-model="desiredControls[property.identifier]"
                        class="text-control"
                        placeholder="请输入期望值"
                      />
                    </template>
                  </div>

                  <div class="shadow-state-mini">
                    <span>reported: {{ propertyDisplayValue(property, reported) }}</span>
                    <span>desired: {{ propertyDisplayValue(property, desired) }}</span>
                    <span>delta: {{ propertyDisplayValue(property, delta) }}</span>
                  </div>
                </div>
              </div>
              <div v-else class="empty">该产品暂无物模型属性</div>

              <button class="btn-primary shadow-submit" @click="submitDesiredControls">提交 desired</button>
            </div>

            <div class="shadow-summary-card">
              <div class="shadow-summary-head">
                <div>
                  <h4>影子三态</h4>
                  <p>实时对比设备状态、平台期望和待同步差异</p>
                </div>
                <span>v{{ shadow?.version ?? 0 }}</span>
              </div>

              <div class="shadow-state-stack">
                <section
                  v-for="group in shadowSummaryGroups"
                  :key="group.key"
                  class="shadow-state-panel"
                  :class="group.key"
                >
                  <div class="state-panel-head">
                    <span class="state-dot"></span>
                    <div>
                      <strong>{{ group.title }}</strong>
                      <small>{{ group.label }}</small>
                    </div>
                  </div>
                  <div class="state-kv-list">
                    <div
                      v-for="entry in shadowSummaryEntries(group.source)"
                      :key="entry.key"
                      class="state-kv"
                      :class="{ empty: entry.empty }"
                    >
                      <div>
                        <span>{{ entry.name }}</span>
                        <small>{{ entry.identifier }}</small>
                      </div>
                      <strong>{{ entry.value }}</strong>
                    </div>
                    <div v-if="!shadowSummaryEntries(group.source).length" class="state-empty">暂无数据</div>
                  </div>
                </section>
              </div>
            </div>
          </div>
        </div>

        <!-- 命令记录 -->
        <div v-else-if="activeTab === 'commands'">
          <div class="cmd-form">
            <label>服务</label>
            <select v-model="selectedService">
              <option v-for="s in thingModel.services" :key="s.id" :value="s.identifier">{{ s.name }} ({{ s.identifier }})</option>
            </select>
            <label>参数 JSON</label>
            <textarea v-model="paramsText" class="json-textarea" rows="3" />
            <button class="btn-primary" @click="submitCommand">下发命令</button>
          </div>
          <table class="apple-table">
            <thead><tr><th>命令 ID</th><th>服务</th><th>状态</th><th>请求时间</th><th>响应时间</th></tr></thead>
            <tbody>
              <tr v-for="c in commands" :key="c.commandId">
                <td class="mono sm">{{ c.commandId }}</td>
                <td>{{ c.serviceIdentifier }}</td>
                <td><span class="status-tag" :class="c.status">{{ c.status }}</span></td>
                <td>{{ formatDateTime(c.requestTime) }}</td>
                <td>{{ formatDateTime(c.responseTime) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- 告警记录 -->
        <div v-else-if="activeTab === 'alerts'">
          <table class="apple-table">
            <thead><tr><th>告警ID</th><th>属性</th><th>实际值</th><th>内容</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="alert in alertRecords" :key="alert.id">
                <td class="mono sm">{{ alert.id }}</td>
                <td class="mono sm">{{ alert.propertyIdentifier }}</td>
                <td class="mono sm">{{ alert.actualValue }}</td>
                <td>{{ alert.alertContent }}</td>
                <td><span class="status-tag" :class="alert.status">{{ statusLabel(alert.status) }}</span></td>
                <td>{{ formatDateTime(alert.alertTime) }}</td>
                <td>
                  <button
                    v-if="alert.status === 'pending'"
                    class="table-action"
                    @click="confirmAlert(alert.id)"
                  >确认</button>
                  <span v-else class="muted">{{ formatDateTime(alert.confirmedTime) }}</span>
                </td>
              </tr>
            </tbody>
          </table>
          <div v-if="!alertRecords.length" class="empty">暂无告警记录</div>
        </div>

        <!-- 上下线记录 -->
        <div v-else-if="activeTab === 'connect'" class="connect-view">
          <div class="connect-hero">
            <div>
              <span class="connect-eyebrow">MQTT SESSION</span>
              <h4>设备连接轨迹</h4>
              <p>记录 MQTT.fx 与平台 Broker 的上线、下线和连接原因</p>
            </div>
            <span class="connect-current" :class="statusClass(device.status)">
              <span></span>{{ statusLabel(device.status) }}
            </span>
          </div>

          <div class="connect-stats">
            <div class="connect-stat">
              <span>记录总数</span>
              <strong>{{ connectStats.total }}</strong>
            </div>
            <div class="connect-stat online">
              <span>上线次数</span>
              <strong>{{ connectStats.online }}</strong>
            </div>
            <div class="connect-stat offline">
              <span>下线次数</span>
              <strong>{{ connectStats.offline }}</strong>
            </div>
            <div class="connect-stat">
              <span>最近事件</span>
              <strong>{{ latestConnectLog ? connectEventLabel(latestConnectLog.eventType) : '—' }}</strong>
            </div>
          </div>

          <div v-if="connectLogs.length" class="connect-layout">
            <div class="connect-timeline">
              <div
                v-for="(log, i) in connectLogs"
                :key="`${log.eventTime || 'connect'}-${i}`"
                class="timeline-item"
                :class="connectEventClass(log.eventType)"
              >
                <div class="timeline-dot"></div>
                <div class="timeline-card">
                  <div class="timeline-head">
                    <span class="connect-badge" :class="connectEventClass(log.eventType)">
                      {{ connectEventLabel(log.eventType) }}
                    </span>
                    <span class="timeline-time">{{ formatDateTime(log.eventTime) }}</span>
                  </div>
                  <div class="timeline-client mono">{{ log.clientId }}</div>
                  <p>{{ connectReasonText(log.reason) }}</p>
                </div>
              </div>
            </div>

            <div class="connect-table-card">
              <table class="apple-table">
                <thead><tr><th>事件</th><th>Client ID</th><th>原因</th><th>时间</th></tr></thead>
                <tbody>
                  <tr v-for="(log, i) in connectLogs" :key="`row-${log.eventTime || i}`">
                    <td>
                      <span class="connect-badge" :class="connectEventClass(log.eventType)">
                        {{ connectEventLabel(log.eventType) }}
                      </span>
                    </td>
                    <td class="mono sm">{{ log.clientId }}</td>
                    <td>{{ connectReasonText(log.reason) }}</td>
                    <td>{{ formatDateTime(log.eventTime) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
          <div v-else class="empty">暂无连接日志</div>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }
.back-btn {
  display: inline-flex; align-items: center; gap: 4px; border: none; background: none;
  color: var(--accent); font: inherit; font-size: 14px; font-weight: 500; cursor: pointer; margin-bottom: 16px;
}
.back-btn svg { width: 16px; height: 16px; }
.loading, .empty, .empty-block { padding: 32px; color: var(--text2); font-size: 14px; text-align: center; }
.detail-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 16px; }
.detail-header h2 { font-size: 22px; font-weight: 700; }
.sub { font-size: 13px; color: var(--text2); margin-top: 4px; }
.status-tag {
  padding: 4px 12px; border-radius: 20px; font-size: 12px; font-weight: 600;
}
.status-tag.online { background: rgba(52,199,89,0.12); color: var(--success); }
.status-tag.offline { background: rgba(0,0,0,0.06); color: var(--text2); }
.status-tag.inactive { background: rgba(255,159,10,0.12); color: var(--warn); }
.status-tag.pending { background: rgba(255,159,10,0.12); color: var(--warn); }
.status-tag.confirmed,
.status-tag.success { background: rgba(52,199,89,0.12); color: var(--success); }
.status-tag.failed { background: rgba(255,59,48,0.1); color: var(--danger); }
.segmented {
  display: flex; flex-wrap: wrap; gap: 4px; background: rgba(0,0,0,0.04);
  border-radius: 10px; padding: 4px; margin-bottom: 16px;
}
.segmented button {
  padding: 8px 14px; border: none; border-radius: 8px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }
.tab-panel {
  background: var(--card); border-radius: 12px; padding: 20px; box-shadow: var(--shadow);
}
.info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 24px; }
.info-row {
  display: flex; justify-content: space-between; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04); font-size: 14px;
}
.info-row span:first-child { color: var(--text2); }
.mono { font-family: var(--mono); }
.sm { font-size: 12px; }
.info-block p { margin: 8px 0; font-size: 14px; }
.demo-note { color: var(--text2); font-size: 13px; }
.json-block {
  font-family: var(--mono); font-size: 12px; background: rgba(0,0,0,0.03);
  padding: 12px; border-radius: 8px; overflow-x: auto; white-space: pre-wrap;
}
.json-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin-bottom: 16px; }
.json-textarea {
  width: 100%; font-family: var(--mono); font-size: 13px; padding: 10px;
  border: 1px solid rgba(0,0,0,0.1); border-radius: 8px; margin: 8px 0 12px; box-sizing: border-box;
}
.data-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--line);
}
.data-toolbar select,
.data-toolbar input {
  height: 36px;
  border: 1px solid var(--line);
  border-radius: 6px;
  background: #fff;
  padding: 0 12px;
  color: var(--text);
  font: inherit;
  font-size: 13px;
  outline: none;
}
.data-toolbar select {
  min-width: 170px;
}
.data-toolbar input {
  min-width: 190px;
}
.search-action {
  background: var(--accent);
  color: #fff;
}
.search-action:hover {
  background: var(--accent-h);
}
.muted-action {
  background: #fff;
  color: var(--text2);
  border: 1px solid var(--line);
}
.chart-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--text2);
  font-size: 13px;
  cursor: pointer;
}
.chart-toggle input {
  width: 14px;
  height: 14px;
  accent-color: var(--accent);
}
.telemetry-card-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(180px, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}
.telemetry-card {
  min-height: 112px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.telemetry-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.telemetry-card-head strong {
  font-size: 14px;
}
.telemetry-card-actions {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--accent);
}
.telemetry-icon-btn {
  width: 26px;
  height: 26px;
  border: 1px solid rgba(47,107,255,0.14);
  border-radius: 50%;
  display: inline-grid;
  place-items: center;
  background: #f6f9ff;
  color: var(--accent);
  cursor: pointer;
  padding: 0;
  transition: background 0.15s, border-color 0.15s, transform 0.12s;
}
.telemetry-icon-btn svg {
  width: 14px;
  height: 14px;
}
.telemetry-icon-btn:hover {
  background: rgba(47,107,255,0.1);
  border-color: rgba(47,107,255,0.26);
  transform: translateY(-1px);
}
.property-chip {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 999px;
  background: rgba(47,107,255,0.1);
  color: var(--accent);
  font-size: 11px;
  font-weight: 700;
}
.telemetry-value {
  min-height: 34px;
  display: flex;
  align-items: center;
  color: var(--text);
  font-size: 20px;
  font-weight: 700;
}
.telemetry-value.empty {
  padding: 0;
  color: var(--text2);
  font-size: 20px;
}
.telemetry-value.boolean {
  font-size: 18px;
}
.telemetry-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  color: var(--text3);
  font-family: var(--mono);
  font-size: 11px;
}
.telemetry-meta span {
  padding: 2px 6px;
  border-radius: 4px;
  background: #f5f7fb;
}
.data-chart-inline {
  margin: 10px 0 20px;
  border: 1px solid var(--line);
  border-radius: 8px;
  padding: 12px;
}
.history-chip-list {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.history-chip-list span {
  padding: 4px 8px;
  border-radius: 5px;
  background: #f5f7fb;
  color: var(--text2);
  font-family: var(--mono);
  font-size: 12px;
}
.shadow-layout {
  display: grid;
  grid-template-columns: minmax(560px, 1.35fr) minmax(360px, 0.65fr);
  gap: 20px;
  align-items: start;
}
.shadow-control-card,
.shadow-summary-card {
  border: 1px solid rgba(112, 144, 176, 0.22);
  border-radius: 14px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
  box-shadow: 0 14px 36px rgba(37, 63, 103, 0.08);
  overflow: hidden;
}
.shadow-control-card {
  padding-bottom: 18px;
}
.shadow-card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 20px 22px;
  border-bottom: 1px solid rgba(112, 144, 176, 0.18);
  background:
    radial-gradient(circle at 12% 20%, rgba(47, 107, 255, 0.12), transparent 28%),
    linear-gradient(135deg, #f8fbff 0%, #eef5ff 100%);
}
.shadow-card-head h4,
.shadow-summary-card h4 {
  margin: 0;
  color: var(--text);
  font-size: 17px;
  letter-spacing: 0;
}
.shadow-card-head p {
  margin: 6px 0 0;
  color: var(--text2);
  font-size: 13px;
}
.shadow-control-list {
  display: grid;
  gap: 12px;
  padding: 16px 18px 0;
}
.shadow-control-row {
  display: grid;
  grid-template-columns: 230px minmax(280px, 1fr);
  gap: 0;
  min-height: 74px;
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 8px 20px rgba(37, 63, 103, 0.05);
  overflow: hidden;
}
.shadow-control-label {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  background: linear-gradient(135deg, #2f6bff 0%, #4f7dff 100%);
  color: #fff;
}
.shadow-control-row.readonly .shadow-control-label {
  background: linear-gradient(135deg, #64748b 0%, #8292aa 100%);
}
.shadow-control-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: rgba(255,255,255,0.18);
  box-shadow: inset 0 0 0 1px rgba(255,255,255,0.16);
  font-size: 15px;
  font-weight: 800;
  flex-shrink: 0;
}
.shadow-control-label strong {
  display: block;
  font-size: 15px;
  font-weight: 700;
}
.shadow-control-label span:last-child {
  display: block;
  margin-top: 5px;
  font-size: 12px;
  color: rgba(255,255,255,0.78);
}
.shadow-control-main {
  display: flex;
  align-items: center;
  min-width: 0;
  padding: 16px 16px 10px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
}
.range-control {
  display: grid;
  grid-template-columns: minmax(160px, 1fr) 76px auto;
  gap: 10px;
  align-items: center;
  width: 100%;
}
.range-control input[type="range"] {
  width: 100%;
  accent-color: var(--accent);
}
.number-input,
.text-control {
  height: 38px;
  border: 1px solid rgba(112, 144, 176, 0.28);
  border-radius: 8px;
  padding: 0 11px;
  font: inherit;
  font-size: 13px;
  outline: none;
  background: #fff;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.number-input:focus,
.text-control:focus {
  border-color: rgba(47, 107, 255, 0.45);
  box-shadow: 0 0 0 3px rgba(47, 107, 255, 0.1);
}
.number-input {
  width: 76px;
}
.text-control {
  width: 100%;
}
.unit-label {
  color: var(--text2);
  font-size: 12px;
}
.switch-control {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}
.switch-control input {
  display: none;
}
.switch-control span {
  width: 52px;
  height: 30px;
  border-radius: 999px;
  background: #d8dde8;
  position: relative;
  transition: background 0.15s;
}
.switch-control span::after {
  content: '';
  position: absolute;
  width: 26px;
  height: 26px;
  left: 2px;
  top: 2px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 1px 3px rgba(0,0,0,0.18);
  transition: transform 0.15s;
}
.switch-control input:checked + span {
  background: var(--accent);
}
.switch-control input:checked + span::after {
  transform: translateX(22px);
}
.switch-control em {
  color: var(--text2);
  font-style: normal;
  font-size: 14px;
  font-weight: 600;
}
.readonly-value {
  display: inline-flex;
  align-items: center;
  min-height: 34px;
  padding: 0 12px;
  border-radius: 8px;
  background: rgba(47, 107, 255, 0.07);
  color: var(--text2);
  font-size: 13px;
  font-weight: 600;
}
.shadow-state-mini {
  grid-column: 2;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 16px 16px;
  background: #f8fbff;
}
.shadow-state-mini span {
  padding: 5px 9px;
  border-radius: 7px;
  background: #eef4ff;
  color: var(--text2);
  font-size: 11px;
  font-family: var(--mono);
}
.shadow-submit {
  height: 44px;
  margin: 18px 18px 0;
  padding: 0 22px;
  border-radius: 10px;
  box-shadow: 0 10px 22px rgba(47, 107, 255, 0.22);
}
.shadow-summary-card {
  padding: 0;
}
.shadow-summary-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  padding: 20px 20px 16px;
  border-bottom: 1px solid rgba(112, 144, 176, 0.18);
  background: linear-gradient(135deg, #fbfdff 0%, #f4f8ff 100%);
}
.shadow-summary-head p {
  margin: 6px 0 0;
  color: var(--text2);
  font-size: 12px;
  line-height: 1.5;
}
.shadow-summary-head > span {
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(47, 107, 255, 0.1);
  color: var(--accent);
  font-family: var(--mono);
  font-size: 12px;
  font-weight: 700;
}
.shadow-state-stack {
  display: grid;
  gap: 12px;
  padding: 16px;
}
.shadow-state-panel {
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 12px;
  background: #fff;
  overflow: hidden;
}
.state-panel-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  background: #f8fbff;
}
.state-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: #8aa0bd;
  box-shadow: 0 0 0 4px rgba(138, 160, 189, 0.14);
}
.shadow-state-panel.reported .state-dot {
  background: #14b8a6;
  box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.14);
}
.shadow-state-panel.desired .state-dot {
  background: #2f6bff;
  box-shadow: 0 0 0 4px rgba(47, 107, 255, 0.14);
}
.shadow-state-panel.delta .state-dot {
  background: #f59e0b;
  box-shadow: 0 0 0 4px rgba(245, 158, 11, 0.16);
}
.state-panel-head strong {
  display: block;
  color: var(--text);
  font-family: var(--mono);
  font-size: 13px;
}
.state-panel-head small {
  display: block;
  margin-top: 2px;
  color: var(--text2);
  font-size: 12px;
}
.state-kv-list {
  display: grid;
  gap: 1px;
  background: rgba(112, 144, 176, 0.12);
}
.state-kv {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  background: #fff;
}
.state-kv span {
  display: block;
  color: var(--text);
  font-size: 12px;
  font-weight: 700;
}
.state-kv small {
  display: block;
  margin-top: 3px;
  color: var(--text3);
  font-family: var(--mono);
  font-size: 11px;
}
.state-kv strong {
  max-width: 45%;
  padding: 5px 9px;
  border-radius: 8px;
  background: #f3f7ff;
  color: var(--text);
  font-family: var(--mono);
  font-size: 12px;
  text-align: right;
  word-break: break-word;
}
.state-kv.empty strong {
  color: var(--text3);
  background: #f7f8fb;
}
.state-empty {
  padding: 14px;
  background: #fff;
  color: var(--text3);
  font-size: 12px;
}
.chart-box { height: 320px; width: 100%; }
.connect-view {
  display: grid;
  gap: 16px;
}
.connect-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 14px;
  background:
    linear-gradient(135deg, rgba(239, 246, 255, 0.96), rgba(248, 251, 255, 0.96)),
    radial-gradient(circle at 16% 28%, rgba(47, 107, 255, 0.16), transparent 34%);
}
.connect-eyebrow {
  color: var(--accent);
  font-family: var(--mono);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0;
}
.connect-hero h4 {
  margin: 6px 0 4px;
  color: var(--text);
  font-size: 18px;
}
.connect-hero p {
  margin: 0;
  color: var(--text2);
  font-size: 13px;
}
.connect-current {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  flex: 0 0 auto;
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(100, 116, 139, 0.1);
  color: #64748b;
  font-size: 13px;
  font-weight: 800;
}
.connect-current span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
}
.connect-current.online {
  background: rgba(16, 185, 129, 0.1);
  color: var(--success);
}
.connect-current.inactive {
  background: rgba(245, 158, 11, 0.12);
  color: var(--warn);
}
.connect-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}
.connect-stat {
  padding: 14px 16px;
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(37, 63, 103, 0.05);
}
.connect-stat span {
  color: var(--text2);
  font-size: 12px;
}
.connect-stat strong {
  display: block;
  margin-top: 6px;
  color: var(--text);
  font-size: 22px;
  line-height: 1;
}
.connect-stat.online strong { color: var(--success); }
.connect-stat.offline strong { color: #64748b; }
.connect-layout {
  display: grid;
  grid-template-columns: minmax(280px, 0.85fr) minmax(420px, 1.15fr);
  gap: 16px;
  align-items: start;
}
.connect-timeline {
  position: relative;
  display: grid;
  gap: 12px;
  padding-left: 20px;
}
.connect-timeline::before {
  content: '';
  position: absolute;
  top: 8px;
  bottom: 8px;
  left: 6px;
  width: 2px;
  border-radius: 2px;
  background: #dbe7f5;
}
.timeline-item {
  position: relative;
}
.timeline-dot {
  position: absolute;
  top: 18px;
  left: -19px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #94a3b8;
  box-shadow: 0 0 0 4px rgba(148, 163, 184, 0.14);
}
.timeline-item.online .timeline-dot {
  background: var(--success);
  box-shadow: 0 0 0 4px rgba(16, 185, 129, 0.14);
}
.timeline-item.offline .timeline-dot {
  background: #64748b;
  box-shadow: 0 0 0 4px rgba(100, 116, 139, 0.14);
}
.timeline-card {
  padding: 14px;
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(37, 63, 103, 0.05);
}
.timeline-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.connect-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  padding: 5px 9px;
  border-radius: 999px;
  background: rgba(100, 116, 139, 0.1);
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}
.connect-badge.online {
  background: rgba(16, 185, 129, 0.1);
  color: var(--success);
}
.connect-badge.offline {
  background: rgba(100, 116, 139, 0.12);
  color: #64748b;
}
.timeline-time {
  color: var(--text2);
  font-size: 12px;
  white-space: nowrap;
}
.timeline-client {
  margin-top: 10px;
  color: var(--text);
  font-size: 12px;
}
.timeline-card p {
  margin: 6px 0 0;
  color: var(--text2);
  font-size: 12px;
}
.connect-table-card {
  overflow: auto;
  padding: 4px 14px 14px;
  border: 1px solid rgba(112, 144, 176, 0.18);
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(37, 63, 103, 0.05);
}
.connect-table-card .apple-table {
  margin-top: 0;
}
.apple-table { width: 100%; border-collapse: collapse; margin-top: 12px; }
.apple-table th, .apple-table td { padding: 10px 12px; text-align: left; font-size: 13px; border-bottom: 1px solid rgba(0,0,0,0.05); }
.apple-table th { color: var(--text2); font-weight: 600; font-size: 12px; }
.payload-cell {
  max-width: 360px;
  white-space: pre-wrap;
  word-break: break-word;
}
.event-pill {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 6px;
  background: rgba(0,122,255,0.08);
  color: var(--accent);
  font-size: 12px;
  font-weight: 600;
}
.table-action {
  border: none;
  border-radius: 6px;
  background: rgba(0,122,255,0.08);
  color: var(--accent);
  cursor: pointer;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  padding: 5px 10px;
}
.table-action:hover { background: rgba(0,122,255,0.14); }
.muted { color: var(--text3); font-size: 12px; }
.cmd-form { margin-bottom: 16px; display: flex; flex-direction: column; gap: 6px; max-width: 480px; }
.cmd-form select { height: 36px; border-radius: 8px; border: 1px solid rgba(0,0,0,0.1); padding: 0 10px; }
.btn-primary {
  align-self: flex-start; height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
}
h4 { font-size: 14px; font-weight: 600; margin: 12px 0 8px; }
@media (max-width: 768px) {
  .info-grid, .json-grid, .shadow-layout { grid-template-columns: 1fr; }
  .telemetry-card-grid { grid-template-columns: 1fr; }
  .shadow-control-row { grid-template-columns: 1fr; }
  .shadow-state-mini { grid-column: 1; }
  .range-control { grid-template-columns: 1fr 72px auto; }
  .connect-hero { align-items: flex-start; flex-direction: column; }
  .connect-stats, .connect-layout { grid-template-columns: 1fr; }
}
</style>
