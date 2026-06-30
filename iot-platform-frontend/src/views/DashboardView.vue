<script setup>
import { ref, onMounted, computed } from 'vue'
import { getDashboardSummary } from '@/api/auth'

/* ── Data ── */
const loading = ref(true)
const summary = ref({
  deviceTotal: 18, onlineDeviceCount: 12, productTotal: 3,
  todayAlertCount: 6,
  latestTelemetry: [], latestAlerts: [], latestCommands: [],
})

/* Mock data for system metrics (no backend API) */
const cpu = ref({ user: 57.33, system: 2.31, idle: 40.36 })
const memory = ref({ used: 9.08, total: 15.38, percent: 59 })
const disk = ref({ used: 76.6, total: 177.1, percent: 43 })

const mqtt = ref({
  retained: { current: 12, total: 45800 },
  routes: { current: 8, total: 23400 },
  subscriptions: { current: 34, total: 58200 },
  sessions: { current: 12, total: 15600 },
  connections: { current: 12, total: 8900 },
})

const alerts = ref([
  { tag: '告警', text: 'DVC_TEMP_001 温度超过30°C', time: '14:38' },
  { tag: '信息', text: 'DVC_LIGHT_001 命令执行成功', time: '14:30' },
  { tag: '告警', text: 'DVC_TEMP_002 湿度过高 (82%)', time: '14:31' },
])

const regions = ref([
  { name: '教学楼 A 区', status: 'online', count: 5, desc: '温湿度设备' },
  { name: '实验室 B 区', status: 'online', count: 8, desc: '智能灯设备' },
  { name: '机房 C 区', status: 'warn', count: 2, desc: '告警 1 条' },
])

const recentActivity = computed(() => {
  const items = []
  summary.value.latestAlerts.slice(0, 5).forEach(a => {
    items.push({ type: 'alert', text: `${a.deviceId} ${a.alertContent || a.propertyIdentifier}`, time: a.alertTime })
  })
  summary.value.latestCommands.slice(0, 5).forEach(c => {
    items.push({ type: 'cmd', text: `${c.deviceId} → ${c.serviceIdentifier} [${c.status}]`, time: c.requestTime })
  })
  items.sort((a, b) => (b.time || '').localeCompare(a.time || ''))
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

onMounted(async () => {
  try {
    const data = await getDashboardSummary()
    if (data) summary.value = data
  } catch { /* use mock */ }
  loading.value = false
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

    <!-- ═══ Row 2: Map + Side ═══ -->
    <div class="row-2">
      <!-- Device Distribution -->
      <div class="card map-card">
        <div class="card-head">
          <h3>设备分布</h3>
          <span class="online-badge">在线 {{ summary.onlineDeviceCount }}</span>
        </div>
        <div class="region-grid">
          <div v-for="r in regions" :key="r.name" class="region-card" :class="r.status">
            <div class="region-dot"></div>
            <div class="region-info">
              <div class="region-name">{{ r.name }}</div>
              <div class="region-desc">{{ r.desc }}</div>
            </div>
            <div class="region-count">{{ r.count }}<small> 台</small></div>
          </div>
        </div>
      </div>

      <!-- Right Column -->
      <div class="side-col">
        <!-- Weather -->
        <div class="card weather-card">
          <div class="weather-top">
            <div>
              <div class="weather-loc">新建</div>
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
          <div v-for="a in alerts" :key="a.text" class="info-item">
            <span class="info-tag" :class="a.tag === '告警' ? 'warn' : 'info'">{{ a.tag }}</span>
            <span class="info-text">{{ a.text }}</span>
            <span class="info-time">{{ a.time }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- ═══ Row 3: System Gauges + MQTT ═══ -->
    <div class="row-3">
      <!-- CPU -->
      <div class="card gauge-card">
        <div class="card-head"><h3>CPU 使用率</h3></div>
        <div class="gauges-row">
          <div class="gauge-item">
            <svg viewBox="0 0 100 100" class="gauge-svg">
              <circle cx="50" cy="50" r="40" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
              <circle cx="50" cy="50" r="40" fill="none" stroke="var(--accent)" stroke-width="8"
                :stroke-dasharray="`${cpu.user * 2.51} 251`" stroke-linecap="round" transform="rotate(-90 50 50)"/>
            </svg>
            <div class="gauge-center-text"><span class="g-pct">{{ cpu.user }}%</span></div>
            <span class="gauge-label">用户</span>
          </div>
          <div class="gauge-item">
            <svg viewBox="0 0 100 100" class="gauge-svg">
              <circle cx="50" cy="50" r="40" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
              <circle cx="50" cy="50" r="40" fill="none" stroke="#5AC8FA" stroke-width="8"
                :stroke-dasharray="`${cpu.system * 2.51} 251`" stroke-linecap="round" transform="rotate(-90 50 50)"/>
            </svg>
            <div class="gauge-center-text"><span class="g-pct">{{ cpu.system }}%</span></div>
            <span class="gauge-label">系统</span>
          </div>
          <div class="gauge-item">
            <svg viewBox="0 0 100 100" class="gauge-svg">
              <circle cx="50" cy="50" r="40" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
              <circle cx="50" cy="50" r="40" fill="none" stroke="var(--success)" stroke-width="8"
                :stroke-dasharray="`${cpu.idle * 2.51} 251`" stroke-linecap="round" transform="rotate(-90 50 50)"/>
            </svg>
            <div class="gauge-center-text"><span class="g-pct">{{ cpu.idle }}%</span></div>
            <span class="gauge-label">空闲</span>
          </div>
        </div>
      </div>

      <!-- Memory -->
      <div class="card gauge-card">
        <div class="card-head"><h3>内存使用率</h3></div>
        <div class="single-gauge">
          <svg viewBox="0 0 100 100" class="gauge-svg-lg">
            <circle cx="50" cy="50" r="40" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
            <circle cx="50" cy="50" r="40" fill="none" stroke="var(--purple)" stroke-width="8"
              :stroke-dasharray="`${memory.percent * 2.51} 251`" stroke-linecap="round" transform="rotate(-90 50 50)"/>
          </svg>
          <div class="gauge-center-text"><span class="g-pct-lg">{{ memory.percent }}%</span></div>
        </div>
        <div class="gauge-meta">
          <span>已用: {{ memory.used }}GB</span>
          <span>剩余: {{ (memory.total - memory.used).toFixed(1) }}GB</span>
        </div>
      </div>

      <!-- Disk -->
      <div class="card gauge-card">
        <div class="card-head"><h3>系统盘使用率</h3></div>
        <div class="single-gauge">
          <svg viewBox="0 0 100 100" class="gauge-svg-lg">
            <circle cx="50" cy="50" r="40" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
            <circle cx="50" cy="50" r="40" fill="none" stroke="#EC4899" stroke-width="8"
              :stroke-dasharray="`${disk.percent * 2.51} 251`" stroke-linecap="round" transform="rotate(-90 50 50)"/>
          </svg>
          <div class="gauge-center-text"><span class="g-pct-lg">{{ disk.percent }}%</span></div>
        </div>
        <div class="gauge-meta">
          <span>已用: {{ disk.used }}GB</span>
          <span>剩余: {{ (disk.total - disk.used).toFixed(1) }}GB</span>
        </div>
      </div>

      <!-- MQTT Status -->
      <div class="card mqtt-card">
        <div class="card-head"><h3>MQTT 状态数据</h3></div>
        <div class="mqtt-legend">
          <span class="legend-item"><i class="dot blue"></i>当前数量</span>
          <span class="legend-item"><i class="dot dark"></i>累计总数</span>
        </div>
        <div class="mqtt-bars">
          <div v-for="(val, key) in mqtt" :key="key" class="mqtt-row">
            <span class="mqtt-label">{{ { retained: '保留消息', routes: '路由数量', subscriptions: '订阅数量', sessions: '会话数量', connections: '连接数量' }[key] }}</span>
            <div class="bar-track">
              <div class="bar-fill current" :style="{ width: Math.min((val.current / 100) * 100, 100) + '%' }"></div>
            </div>
            <span class="mqtt-num">{{ val.current }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- ═══ Row 4: Recent Activity ═══ -->
    <div class="row-4" v-if="recentActivity.length">
      <div class="card activity-card">
        <div class="card-head"><h3>最近活动</h3></div>
        <div class="activity-list">
          <div v-for="(a, i) in recentActivity" :key="i" class="activity-item">
            <span class="activity-dot" :class="a.type"></span>
            <span class="activity-text">{{ a.text }}</span>
            <span class="activity-time">{{ a.time }}</span>
          </div>
        </div>
      </div>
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
  display: grid; grid-template-columns: 1fr 320px; gap: 14px; margin-bottom: 16px;
}

/* Map */
.online-badge {
  padding: 4px 12px; border-radius: 20px; font-size: 12px; font-weight: 600;
  background: rgba(52,199,89,0.1); color: var(--success);
}
.region-grid { display: flex; flex-direction: column; gap: 10px; }
.region-card {
  display: flex; align-items: center; gap: 12px;
  padding: 14px 16px; border-radius: 10px;
  background: var(--bg); transition: background 0.15s;
}
.region-card:hover { background: rgba(0,0,0,0.04); }
.region-dot {
  width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0;
}
.region-card.online .region-dot { background: var(--success); box-shadow: 0 0 6px rgba(52,199,89,0.4); }
.region-card.warn .region-dot { background: var(--warn); box-shadow: 0 0 6px rgba(255,159,10,0.4); }
.region-name { font-size: 14px; font-weight: 500; }
.region-desc { font-size: 12px; color: var(--text3); }
.region-info { flex: 1; }
.region-count { font-size: 22px; font-weight: 700; color: var(--text); }
.region-count small { font-size: 12px; font-weight: 400; color: var(--text2); }

/* Side Column */
.side-col { display: flex; flex-direction: column; gap: 14px; }

/* Weather */
.weather-card { padding: 18px; }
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

/* ═══ Row 3: Gauges + MQTT ═══ */
.row-3 {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px;
}

/* CPU Gauges */
.gauges-row {
  display: flex; justify-content: space-around; align-items: center;
}
.gauge-item { text-align: center; position: relative; }
.gauge-svg { width: 72px; height: 72px; }
.gauge-svg-lg { width: 90px; height: 90px; }
.gauge-center-text {
  position: absolute; top: 0; left: 50%; transform: translateX(-50%);
  width: 72px; height: 72px; display: flex; align-items: center; justify-content: center;
}
.g-pct { font-size: 13px; font-weight: 700; }
.g-pct-lg { font-size: 18px; font-weight: 700; }
.single-gauge { text-align: center; position: relative; display: flex; justify-content: center; }
.single-gauge .gauge-center-text {
  position: absolute; top: 0; left: 50%; transform: translateX(-50%);
  width: 90px; height: 90px; display: flex; align-items: center; justify-content: center;
}
.gauge-label { font-size: 12px; color: var(--text2); display: block; margin-top: 4px; }
.gauge-meta {
  display: flex; justify-content: space-between; padding-top: 10px;
  font-size: 12px; color: var(--text2); border-top: 1px solid rgba(0,0,0,0.04); margin-top: 12px;
}

/* MQTT */
.mqtt-legend { display: flex; gap: 16px; margin-bottom: 14px; }
.legend-item { font-size: 12px; color: var(--text2); display: flex; align-items: center; gap: 4px; }
.dot { width: 8px; height: 8px; border-radius: 2px; display: inline-block; }
.dot.blue { background: var(--accent); }
.dot.dark { background: #1D1D1F; }

.mqtt-bars { display: flex; flex-direction: column; gap: 10px; }
.mqtt-row { display: flex; align-items: center; gap: 10px; }
.mqtt-label { font-size: 12px; color: var(--text2); width: 60px; flex-shrink: 0; }
.bar-track { flex: 1; height: 8px; background: rgba(0,0,0,0.04); border-radius: 4px; overflow: hidden; }
.bar-fill {
  height: 100%; border-radius: 4px; transition: width 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}
.bar-fill.current { background: var(--accent); }
.mqtt-num { font-size: 13px; font-weight: 600; width: 30px; text-align: right; }

/* ═══ Row 4: Activity ═══ */
.activity-list { display: flex; flex-direction: column; gap: 0; }
.activity-item {
  display: flex; align-items: center; gap: 10px; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}
.activity-item:last-child { border-bottom: none; }
.activity-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.activity-dot.alert { background: var(--warn); }
.activity-dot.cmd { background: var(--accent); }
.activity-text { flex: 1; font-size: 13px; }
.activity-time { font-size: 12px; color: var(--text3); flex-shrink: 0; }

/* ═══ Responsive ═══ */
@media (max-width: 1000px) {
  .metrics-grid { grid-template-columns: repeat(2, 1fr); }
  .row-2 { grid-template-columns: 1fr; }
  .row-3 { grid-template-columns: repeat(2, 1fr); }
}
</style>
