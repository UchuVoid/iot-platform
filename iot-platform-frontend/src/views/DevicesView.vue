<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const search = ref('')
const statusFilter = ref('all')

const devices = ref([
  { id: 'DVC_TEMP_001', name: '教学楼-温湿度-01', product: '温湿度传感器', status: 'online', secret: 'temp-secret-001', activatedAt: '2026-06-28 09:00', telemetry: { '空气温度': { value: '31.50', unit: '°C' }, '空气湿度': { value: '66', unit: '%' } } },
  { id: 'DVC_TEMP_002', name: '实验室-温湿度-02', product: '温湿度传感器', status: 'online', secret: 'temp-secret-002', activatedAt: '2026-06-28 10:15', telemetry: { '空气温度': { value: '24.20', unit: '°C' }, '空气湿度': { value: '59.1', unit: '%' } } },
  { id: 'DVC_LIGHT_001', name: '教学楼-智能灯-01', product: '智能灯', status: 'online', secret: 'light-secret-001', activatedAt: '2026-06-29 08:30', telemetry: { '开关状态': { value: 'true', unit: '' }, '亮度': { value: '80', unit: '%' } } },
  { id: 'DVC_LIGHT_002', name: '实验室-智能灯-02', product: '智能灯', status: 'offline', secret: 'light-secret-002', activatedAt: '2026-06-29 09:00', telemetry: { '开关状态': { value: 'false', unit: '' }, '亮度': { value: '40', unit: '%' } } },
  { id: 'DVC_TEMP_003', name: '机房-温湿度-03', product: '温湿度传感器', status: 'inactive', secret: 'temp-secret-003', activatedAt: '', telemetry: {} },
])

const statusMap = { online: '在线', offline: '离线', inactive: '未激活' }

const filtered = computed(() => {
  return devices.value.filter(d => {
    if (statusFilter.value !== 'all' && d.status !== statusFilter.value) return false
    if (search.value && !d.name.includes(search.value) && !d.id.includes(search.value)) return false
    return true
  })
})

const stats = computed(() => ({
  total: devices.value.length,
  online: devices.value.filter(d => d.status === 'online').length,
  offline: devices.value.filter(d => d.status === 'offline').length,
}))
</script>

<template>
  <div class="page">
    <!-- Stats -->
    <div class="stats-row">
      <div class="stat-card"><span class="stat-val">{{ stats.total }}</span><span class="stat-label">设备总数</span></div>
      <div class="stat-card c-green"><span class="stat-val">{{ stats.online }}</span><span class="stat-label">在线</span></div>
      <div class="stat-card c-gray"><span class="stat-val">{{ stats.offline }}</span><span class="stat-label">离线</span></div>
    </div>

    <!-- Toolbar -->
    <div class="toolbar">
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="search" placeholder="搜索设备名称或 ID" />
      </div>
      <div class="filter-seg">
        <button :class="{ active: statusFilter === 'all' }" @click="statusFilter = 'all'">全部</button>
        <button :class="{ active: statusFilter === 'online' }" @click="statusFilter = 'online'">在线</button>
        <button :class="{ active: statusFilter === 'offline' }" @click="statusFilter = 'offline'">离线</button>
        <button :class="{ active: statusFilter === 'inactive' }" @click="statusFilter = 'inactive'">未激活</button>
      </div>
    </div>

    <!-- Device Cards Grid -->
    <div class="device-grid">
      <div v-for="d in filtered" :key="d.id" class="device-card" @click="router.push(`/devices/${d.id}`)">
        <div class="card-header">
          <div class="device-name">{{ d.name }}</div>
          <span class="status-dot" :class="d.status"></span>
        </div>
        <div class="card-meta">
          <span class="meta-item">{{ d.id }}</span>
          <span class="meta-item">{{ d.product }}</span>
        </div>
        <div v-if="Object.keys(d.telemetry).length" class="telemetry-grid">
          <div v-for="(val, key) in d.telemetry" :key="key" class="tel-item">
            <span class="tel-label">{{ key }}</span>
            <span class="tel-value">{{ val.value }}<small>{{ val.unit }}</small></span>
          </div>
        </div>
        <div v-else class="no-data">暂无遥测数据</div>
      </div>
    </div>

    <div v-if="filtered.length === 0" class="empty">暂无匹配设备</div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow); display: flex; flex-direction: column; gap: 4px;
}
.stat-val { font-size: 28px; font-weight: 700; color: var(--text); }
.stat-label { font-size: 13px; color: var(--text2); }
.stat-card.c-green .stat-val { color: var(--success); }
.stat-card.c-gray .stat-val { color: var(--text2); }

.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 38px; width: 260px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.search-box:focus-within { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.search-box svg { width: 16px; height: 16px; color: var(--text3); flex-shrink: 0; }
.search-box input { border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%; }
.search-box input::placeholder { color: var(--text3); }

.filter-seg { display: flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; }
.filter-seg button {
  padding: 6px 14px; border: none; border-radius: 6px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.filter-seg button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.device-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 14px; }

.device-card {
  background: var(--card); border-radius: 12px; padding: 18px; box-shadow: var(--shadow);
  cursor: pointer; transition: transform 0.2s, box-shadow 0.2s;
}
.device-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); }

.card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.device-name { font-size: 15px; font-weight: 600; }
.status-dot {
  width: 8px; height: 8px; border-radius: 50%;
}
.status-dot.online { background: var(--success); box-shadow: 0 0 6px rgba(52,199,89,0.4); }
.status-dot.offline { background: var(--text3); }
.status-dot.inactive { background: rgba(0,0,0,0.12); }

.card-meta { display: flex; gap: 12px; margin-bottom: 12px; }
.meta-item { font-size: 12px; color: var(--text3); font-family: var(--mono); }

.telemetry-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.tel-item {
  background: var(--bg); border-radius: 8px; padding: 8px 10px;
}
.tel-label { display: block; font-size: 11px; color: var(--text3); margin-bottom: 2px; }
.tel-value { font-size: 18px; font-weight: 600; color: var(--text); }
.tel-value small { font-size: 12px; font-weight: 400; color: var(--text2); margin-left: 2px; }

.no-data { font-size: 13px; color: var(--text3); text-align: center; padding: 12px 0; }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
