<script setup>
import { ref, onMounted, onBeforeUnmount, computed, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import { storeToRefs } from 'pinia'
import { getDashboardSummary } from '@/api/dashboard'
import { listDevices } from '@/api/devices'
import { formatDateTime, parseJsonObject } from '@/utils/format'
import { useRealtimeStore } from '@/stores/realtime'
import chinaMap from '@/assets/maps/china.json'

echarts.registerMap('china', chinaMap)

const loading = ref(true)
const summary = ref({
  deviceTotal: 0, onlineDeviceCount: 0, productTotal: 0,
  todayAlertCount: 0,
  latestTelemetry: [], latestAlerts: [], latestCommands: [],
  productTypeStats: [], connectTrends: [],
})
const devices = ref([])

const mapRef = ref(null)
const productChartRef = ref(null)
const trendChartRef = ref(null)
let mapChart = null
let productChart = null
let trendChart = null

const fallbackCoordinates = [
  [115.8582, 28.6829],
  [115.9928, 29.712],
  [114.935, 25.8318],
  [117.9434, 28.4549],
  [114.4168, 27.8156],
]

const locationCoordinates = {
  江西: [115.8582, 28.6829],
  江西省: [115.8582, 28.6829],
  南昌: [115.8582, 28.6829],
  南昌市: [115.8582, 28.6829],
  九江: [115.9928, 29.712],
  赣州: [114.935, 25.8318],
  上饶: [117.9434, 28.4549],
  宜春: [114.4168, 27.8156],
  海军楼: [115.8582, 28.6829],
  教学楼: [115.872, 28.684],
  实验室: [115.846, 28.676],
  实验室B区: [115.846, 28.676],
  机房: [115.865, 28.671],
  图书馆: [115.881, 28.689],
  宿舍区: [115.836, 28.693],
  北京: [116.4074, 39.9042],
  上海: [121.4737, 31.2304],
  广州: [113.2644, 23.1291],
  深圳: [114.0579, 22.5431],
  杭州: [120.1551, 30.2741],
  南京: [118.7969, 32.0603],
  武汉: [114.3054, 30.5931],
  成都: [104.0665, 30.5723],
  重庆: [106.5516, 29.563],
  西安: [108.9398, 34.3416],
  郑州: [113.6254, 34.7466],
  长沙: [112.9388, 28.2282],
  青岛: [120.3826, 36.0671],
  天津: [117.2009, 39.0842],
  教学楼A区: [115.872, 28.684],
  机房C区: [115.865, 28.671],
}

const normalizedLocationCoordinates = Object.fromEntries(
  Object.entries(locationCoordinates).map(([key, value]) => [normalizeLocation(key), value]),
)

const { lastTelemetry, lastAlert, lastCommand, lastDashboard, lastDevice } = storeToRefs(useRealtimeStore())

const locationGroups = computed(() => {
  const groups = new Map()
  devices.value.forEach((device) => {
    const name = device.location?.trim() || '未设置所在地'
    const current = groups.get(name) || {
      name,
      total: 0,
      online: 0,
      offline: 0,
      devices: [],
    }
    current.total += 1
    if (device.status === 'online') current.online += 1
    else current.offline += 1
    current.devices.push(device.deviceName || device.deviceId)
    groups.set(name, current)
  })
  return [...groups.values()].sort((a, b) => b.total - a.total)
})

const primaryLocation = computed(() => {
  return locationGroups.value.find((group) => group.name !== '未设置所在地')?.name || '未设置所在地'
})

const mapPoints = computed(() => {
  return locationGroups.value.map((group, index) => {
    const coordinate = resolveCoordinate(group.name, index)
    return {
      name: group.name,
      value: [...coordinate, group.total],
      total: group.total,
      online: group.online,
      offline: group.offline,
      devices: group.devices,
    }
  })
})

const infoItems = computed(() => {
  const items = []
  summary.value.latestAlerts.slice(0, 5).forEach((a) => {
    items.push({
      tag: '告警',
      text: `${a.deviceId} ${a.alertContent || a.propertyIdentifier || ''}`,
      time: formatDateTime(a.alertTime).slice(11, 16),
    })
  })
  summary.value.latestCommands.slice(0, 3).forEach((c) => {
    items.push({
      tag: '信息',
      text: `${c.deviceId} → ${c.serviceIdentifier} [${c.status}]`,
      time: formatDateTime(c.requestTime).slice(11, 16),
    })
  })
  return items.slice(0, 6)
})

const metrics = computed(() => [
  { label: '设备数量', value: summary.value.deviceTotal, icon: 'M9 3H5a2 2 0 00-2 2v4m6-6h10a2 2 0 012 2v4M9 3v18m0 0h10a2 2 0 002-2V9M9 21H5a2 2 0 01-2-2V9m0 0h18', bg: '#E8F4FD', color: '#3B82F6' },
  { label: '产品数量', value: summary.value.productTotal, icon: 'M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4', bg: '#FDE8F0', color: '#EC4899' },
  { label: '在线设备', value: summary.value.onlineDeviceCount, icon: 'M5 12.55a11 11 0 0114.08 0M1.42 9a16 16 0 0121.14 0M8.53 16.11a6 6 0 016.95 0M12 20h.01', bg: '#E8FDF0', color: '#10B981' },
  { label: '今日告警', value: summary.value.todayAlertCount, icon: 'M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6 6 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9', bg: '#FDE8E8', color: '#EF4444' },
  { label: '指令日志', value: summary.value.latestCommands.length || '—', icon: 'M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z', bg: '#FFF3E8', color: '#F59E0B' },
  { label: '遥测上报', value: summary.value.latestTelemetry.length || '—', icon: 'M13 10V3L4 14h7v7l9-11h-7z', bg: '#F0E8FD', color: '#8B5CF6' },
])

function productTypeLabel(type) {
  return type === 'sensor' ? '温湿度传感器' : type === 'actuator' ? '智能执行器' : (type || '未分类')
}

function telemetryPayloadText(payload) {
  const parsed = parseJsonObject(payload, null)
  if (!parsed) return payload || '—'
  return Object.entries(parsed)
    .slice(0, 4)
    .map(([key, value]) => `${key}: ${value}`)
    .join('，') || '—'
}

function syncDeviceCounts() {
  summary.value.deviceTotal = devices.value.length
  summary.value.onlineDeviceCount = devices.value.filter((device) => device.status === 'online').length
}

async function loadSummary() {
  try {
    const data = await getDashboardSummary()
    if (data) summary.value = data
  } catch { /* interceptor shows error */ }
}

async function loadDevices() {
  try {
    devices.value = await listDevices()
    syncDeviceCounts()
  } catch {
    devices.value = []
  }
}

function resolveCoordinate(location, index) {
  const normalized = normalizeLocation(location)
  if (normalizedLocationCoordinates[normalized]) return normalizedLocationCoordinates[normalized]

  const matchedKey = Object.keys(normalizedLocationCoordinates).find((key) => normalized.includes(key))
  if (matchedKey) return normalizedLocationCoordinates[matchedKey]

  return fallbackCoordinates[index % fallbackCoordinates.length]
}

function normalizeLocation(location) {
  return String(location || '').replace(/\s+/g, '').toUpperCase()
}

async function renderCharts() {
  await nextTick()
  if (mapRef.value) {
    if (!mapChart) mapChart = echarts.init(mapRef.value)
    mapChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: (params) => {
          if (params.seriesType !== 'scatter') return params.name
          const data = params.data
          return [
            `<strong>${data.name}</strong>`,
            `设备：${data.total} 台`,
            `在线：${data.online} 台`,
            `离线/未激活：${data.offline} 台`,
          ].join('<br/>')
        },
      },
      geo: {
        map: 'china',
        roam: true,
        zoom: 1.18,
        center: [104, 35],
        label: { show: false },
        itemStyle: {
          areaColor: '#eef4ff',
          borderColor: '#b8c7dd',
          borderWidth: 0.7,
        },
        emphasis: {
          label: { show: false },
          itemStyle: { areaColor: '#dceaff' },
        },
      },
      series: [
        {
          name: '设备分布',
          type: 'scatter',
          coordinateSystem: 'geo',
          data: mapPoints.value,
          symbolSize: (value) => Math.max(12, Math.min(30, value[2] * 8 + 10)),
          itemStyle: {
            color: '#f59e0b',
            borderColor: '#ffffff',
            borderWidth: 2,
            shadowBlur: 8,
            shadowColor: 'rgba(245, 158, 11, 0.35)',
          },
          emphasis: { scale: true },
        },
        {
          name: '在线设备',
          type: 'effectScatter',
          coordinateSystem: 'geo',
          data: mapPoints.value.filter((point) => point.online > 0),
          symbolSize: (value) => Math.max(14, Math.min(34, value[2] * 8 + 12)),
          showEffectOn: 'render',
          rippleEffect: { brushType: 'stroke', scale: 3.2 },
          itemStyle: { color: '#10b981' },
          zlevel: 2,
        },
      ],
    })
  }
  if (productChartRef.value) {
    if (!productChart) productChart = echarts.init(productChartRef.value)
    const stats = summary.value.productTypeStats || []
    productChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, left: 'center' },
      color: ['#2f6bff', '#7c6df2', '#16b981', '#f59e0b', '#ef4444'],
      series: [
        {
          name: '设备数量',
          type: 'pie',
          radius: ['45%', '70%'],
          center: ['50%', '43%'],
          avoidLabelOverlap: true,
          label: { formatter: '{b}: {c}' },
          data: stats.map((item) => ({
            name: productTypeLabel(item.type),
            value: item.deviceCount,
          })),
        },
      ],
    })
  }
  if (trendChartRef.value) {
    if (!trendChart) trendChart = echarts.init(trendChartRef.value)
    const trends = summary.value.connectTrends || []
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 10 },
      grid: { left: 36, right: 18, top: 44, bottom: 28 },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: trends.map((item) => item.date),
      },
      yAxis: { type: 'value', minInterval: 1 },
      color: ['#16b981', '#ef4444'],
      series: [
        {
          name: '上线',
          type: 'line',
          smooth: true,
          data: trends.map((item) => item.onlineCount),
        },
        {
          name: '下线',
          type: 'line',
          smooth: true,
          data: trends.map((item) => item.offlineCount),
        },
      ],
    })
  }
}

watch(lastDashboard, (data) => {
  if (data) summary.value = { ...summary.value, ...data }
  loadDevices()
  renderCharts()
})

watch(lastTelemetry, (msg) => {
  if (!msg) return
  summary.value.latestTelemetry = [msg, ...summary.value.latestTelemetry.filter((t) => t.deviceId !== msg.deviceId)].slice(0, 10)
  renderCharts()
})

watch(lastAlert, (msg) => {
  if (!msg) return
  summary.value.latestAlerts = [msg, ...summary.value.latestAlerts].slice(0, 10)
  summary.value.todayAlertCount += 1
})

watch(lastCommand, (msg) => {
  if (!msg) return
  summary.value.latestCommands = [msg, ...summary.value.latestCommands.filter((c) => c.commandId !== msg.commandId)].slice(0, 10)
})

watch(lastDevice, (msg) => {
  if (!msg?.deviceId) return
  devices.value = devices.value.map((device) => (
    device.deviceId === msg.deviceId ? { ...device, ...msg } : device
  ))
  syncDeviceCounts()
  renderCharts()
})

function resizeCharts() {
  mapChart?.resize()
  productChart?.resize()
  trendChart?.resize()
}

onMounted(async () => {
  await Promise.all([loadSummary(), loadDevices()])
  loading.value = false
  await renderCharts()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  mapChart?.dispose()
  productChart?.dispose()
  trendChart?.dispose()
})
</script>

<template>
  <div class="page">
    <!-- ═══ Row 1: Metric Cards ═══ -->
    <div class="metrics-grid">
      <div v-for="m in metrics" :key="m.label" class="metric-card" :style="{ '--accent-bg': m.bg, '--accent-c': m.color }">
        <div class="metric-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path :d="m.icon"/></svg>
        </div>
        <div class="metric-info">
          <span class="metric-val">{{ typeof m.value === 'number' ? m.value.toLocaleString() : m.value }}</span>
          <span class="metric-label">{{ m.label }}</span>
        </div>
      </div>
    </div>

    <!-- ═══ Row 2: Charts + Side ═══ -->
    <div class="row-2">
      <div class="card map-card">
        <div class="card-head">
          <div>
            <h3>设备分布（在线数：{{ summary.onlineDeviceCount }}）</h3>
            <p class="map-subtitle">IoT platform device location map</p>
          </div>
          <span class="online-badge">在线 {{ summary.onlineDeviceCount }} / {{ summary.deviceTotal }}</span>
        </div>
        <div ref="mapRef" class="map-box"></div>
        <div class="region-grid">
          <div v-for="group in locationGroups" :key="group.name" class="region-card" :class="{ online: group.online > 0, warn: group.online === 0 }">
            <span class="region-dot"></span>
            <div class="region-info">
              <div class="region-name">{{ group.name }}</div>
              <div class="region-desc">在线 {{ group.online }} 台 · 离线/未激活 {{ group.offline }} 台</div>
            </div>
            <div class="region-count">{{ group.total }}<small>台</small></div>
          </div>
          <div v-if="!locationGroups.length" class="info-empty">暂无设备所在地数据</div>
        </div>
      </div>

      <!-- Right Column -->
      <div class="side-col">
        <!-- Weather -->
        <div class="card weather-card">
          <div class="weather-top">
            <div>
              <div class="weather-loc">{{ primaryLocation }}</div>
              <div class="weather-date">{{ new Date().toLocaleDateString('zh-CN') }}</div>
            </div>
            <svg class="weather-icon" viewBox="0 0 64 64" fill="none">
              <circle cx="28" cy="28" r="10" fill="#FCD34D" opacity="0.6"/>
              <path d="M20 40c-4 0-8 2-8 6h48c0-6-4-10-10-10-1-6-6-10-12-10s-11 4-12 10c-3 0-6 2-6 4z" fill="#93C5FD"/>
              <line x1="26" y1="50" x2="24" y2="58" stroke="#60A5FA" stroke-width="2" stroke-linecap="round"/>
              <line x1="34" y1="50" x2="32" y2="58" stroke="#60A5FA" stroke-width="2" stroke-linecap="round"/>
              <line x1="42" y1="50" x2="40" y2="58" stroke="#60A5FA" stroke-width="2" stroke-linecap="round"/>
            </svg>
          </div>
          <div class="weather-temp">24°<small>C</small></div>
          <div class="weather-detail">小雨 · 西北风 23.4m/s</div>
        </div>

        <!-- Announcements -->
        <div class="card info-card">
          <div class="card-head"><h3>信息栏</h3></div>
          <div v-if="!infoItems.length" class="info-empty">暂无最新记录</div>
          <div v-for="(a, i) in infoItems" :key="i" class="info-item">
            <span class="info-tag" :class="a.tag === '告警' ? 'warn' : 'info'">{{ a.tag }}</span>
            <span class="info-text">{{ a.text }}</span>
            <span class="info-time">{{ a.time }}</span>
          </div>
        </div>

      </div>
    </div>

    <!-- ═══ Row 3: Required Statistics ═══ -->
    <div class="row-3 stats-row">
      <div class="card chart-card">
        <div class="card-head"><h3>按产品类型统计设备数量</h3></div>
        <div ref="productChartRef" class="stat-chart"></div>
      </div>

      <div class="card chart-card wide">
        <div class="card-head"><h3>近 7 天设备上下线趋势</h3></div>
        <div ref="trendChartRef" class="stat-chart"></div>
      </div>
    </div>

    <div class="card telemetry-card">
      <div class="card-head"><h3>最新遥测数据</h3></div>
      <table class="apple-table telemetry-table">
        <thead>
          <tr><th>设备ID</th><th>产品ID</th><th>Payload</th><th>上报时间</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in summary.latestTelemetry" :key="`${row.deviceId}-${row.reportedTime}`">
            <td class="mono">{{ row.deviceId }}</td>
            <td class="mono">{{ row.productId }}</td>
            <td>{{ telemetryPayloadText(row.payload) }}</td>
            <td>{{ formatDateTime(row.reportedTime) }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="!summary.latestTelemetry.length" class="info-empty">暂无最新遥测</div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1280px; }

/* ═══ Card Base ═══ */
.card {
  background: var(--card); border-radius: 14px; padding: 20px; box-shadow: var(--shadow);
}
.card-head {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;
}
.card-head h3 { font-size: 15px; font-weight: 600; }

/* ═══ Row 1: Metrics ═══ */
.metrics-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; margin-bottom: 16px;
}
.metric-card {
  border-radius: 14px; padding: 18px 20px;
  display: flex; align-items: center; gap: 16px;
  box-shadow: var(--shadow);
  background: var(--accent-bg);
  transition: transform 0.2s, box-shadow 0.2s;
}
.metric-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); }
.metric-icon {
  width: 44px; height: 44px; border-radius: 12px; background: #fff;
  display: grid; place-items: center; flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.metric-icon svg { width: 20px; height: 20px; color: var(--accent-c); }
.metric-val { display: block; font-size: 26px; font-weight: 700; color: var(--text); line-height: 1.2; }
.metric-label { font-size: 13px; color: var(--text2); }

/* ═══ Row 2: Map + Side ═══ */
.row-2 {
  display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 14px; margin-bottom: 16px;
}

/* Map */
.map-card { min-height: 520px; }
.map-subtitle { font-size: 12px; color: var(--text3); margin-top: 3px; }
.map-box {
  height: 360px; width: 100%; border-radius: 10px;
  background: #f8fbff; overflow: hidden; margin-bottom: 12px;
}
.online-badge {
  padding: 4px 12px; border-radius: 20px; font-size: 12px; font-weight: 600;
  background: rgba(52,199,89,0.1); color: var(--success);
}
.region-grid {
  display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px;
}
.region-card {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px; border-radius: 8px;
  background: var(--bg); transition: background 0.15s;
  min-width: 0;
}
.region-card:hover { background: rgba(0,0,0,0.04); }
.region-dot {
  width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0;
}
.region-card.online .region-dot { background: var(--success); box-shadow: 0 0 6px rgba(52,199,89,0.4); }
.region-card.warn .region-dot { background: var(--warn); box-shadow: 0 0 6px rgba(255,159,10,0.4); }
.region-name { font-size: 13px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.region-desc { font-size: 11px; color: var(--text3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.region-info { flex: 1; min-width: 0; }
.region-count { font-size: 20px; font-weight: 700; color: var(--text); }
.region-count small { font-size: 12px; font-weight: 400; color: var(--text2); }

/* Side Column */
.side-col { display: flex; flex-direction: column; gap: 14px; }
.side-col > .info-card { flex: 1; }

/* Weather */
.weather-card { padding: 22px; min-height: 164px; background: #eaf1ff; box-shadow: none; }
.weather-top { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.weather-loc { font-size: 15px; font-weight: 600; }
.weather-date { font-size: 12px; color: var(--text2); }
.weather-icon { width: 48px; height: 48px; }
.weather-temp { font-size: 42px; font-weight: 200; letter-spacing: -0.02em; color: var(--text); }
.weather-temp small { font-size: 18px; color: var(--text2); }
.weather-detail { font-size: 13px; color: var(--text2); }

/* Info */
.info-item {
  display: flex; align-items: center; gap: 8px; padding: 8px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}

.info-item:last-child { border-bottom: none; }
.info-tag {
  padding: 2px 8px; border-radius: 4px; font-size: 11px; font-weight: 600; flex-shrink: 0;
}
.info-tag.warn { background: rgba(255,159,10,0.1); color: var(--warn); }
.info-tag.info { background: rgba(0,122,255,0.1); color: var(--accent); }
.info-text { flex: 1; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.info-time { font-size: 12px; color: var(--text3); flex-shrink: 0; }

/* ═══ Row 3: Required Statistics ═══ */
.row-3 {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}
.chart-card { min-height: 320px; }
.stat-chart {
  width: 100%;
  height: 260px;
}
.telemetry-card { margin-bottom: 16px; }
.apple-table {
  width: 100%;
  border-collapse: collapse;
}
.apple-table th,
.apple-table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--line);
  text-align: left;
  font-size: 13px;
}
.apple-table th {
  color: var(--text2);
  font-size: 12px;
  font-weight: 600;
}
.telemetry-table td:nth-child(3) {
  max-width: 480px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mono { font-family: var(--mono); font-size: 12px; }
.info-empty { font-size: 13px; color: var(--text3); padding: 8px 0; }

/* ═══ Responsive ═══ */
@media (max-width: 1000px) {
  .metrics-grid { grid-template-columns: repeat(2, 1fr); }
  .row-2 { grid-template-columns: 1fr; }
  .row-3 { grid-template-columns: 1fr; }
  .telemetry-card { overflow-x: auto; }
  .telemetry-table { min-width: 720px; }
}
</style>
