<script setup>
import { ref, computed } from 'vue'

const logs = ref([
  { device: 'DVC_TEMP_001', event: 'online', clientId: 'DVC_TEMP_001', ip: '192.168.1.101', reason: 'mqtt connect accepted', time: '2026-06-30 14:40:02' },
  { device: 'DVC_LIGHT_002', event: 'offline', clientId: 'DVC_LIGHT_002', ip: '192.168.1.104', reason: 'client disconnect', time: '2026-06-30 14:35:18' },
  { device: 'DVC_TEMP_002', event: 'online', clientId: 'DVC_TEMP_002', ip: '192.168.1.102', reason: 'mqtt connect accepted', time: '2026-06-30 14:30:55' },
  { device: 'DVC_LIGHT_001', event: 'online', clientId: 'DVC_LIGHT_001', ip: '192.168.1.103', reason: 'mqtt connect accepted', time: '2026-06-30 14:28:12' },
  { device: 'DVC_TEMP_003', event: 'auth_failed', clientId: 'DVC_TEMP_003', ip: '192.168.1.105', reason: 'secret invalid', time: '2026-06-30 13:50:00' },
  { device: 'DVC_LIGHT_002', event: 'offline', clientId: 'DVC_LIGHT_002', ip: '192.168.1.104', reason: 'keepalive timeout', time: '2026-06-30 12:10:33' },
])

const eventFilter = ref('all')
const filtered = computed(() => {
  if (eventFilter.value === 'all') return logs.value
  return logs.value.filter(l => l.event === eventFilter.value)
})

const eventMap = { online: '上线', offline: '离线', auth_failed: '认证失败' }
const stats = computed(() => ({
  online: logs.value.filter(l => l.event === 'online').length,
  todayOnline: logs.value.filter(l => l.event === 'online').length,
  todayOffline: logs.value.filter(l => l.event === 'offline').length,
  authFailed: logs.value.filter(l => l.event === 'auth_failed').length,
}))
</script>

<template>
  <div class="page">
    <!-- Stats -->
    <div class="stats-row">
      <div class="stat-card c-green"><span class="stat-val">{{ stats.online }}</span><span class="stat-label">当前在线</span></div>
      <div class="stat-card"><span class="stat-val">{{ stats.todayOnline }}</span><span class="stat-label">今日上线</span></div>
      <div class="stat-card c-gray"><span class="stat-val">{{ stats.todayOffline }}</span><span class="stat-label">今日离线</span></div>
      <div class="stat-card c-red"><span class="stat-val">{{ stats.authFailed }}</span><span class="stat-label">认证失败</span></div>
    </div>

    <!-- Filter -->
    <div class="toolbar">
      <div class="filter-seg">
        <button :class="{ active: eventFilter === 'all' }" @click="eventFilter = 'all'">全部</button>
        <button :class="{ active: eventFilter === 'online' }" @click="eventFilter = 'online'">上线</button>
        <button :class="{ active: eventFilter === 'offline' }" @click="eventFilter = 'offline'">离线</button>
        <button :class="{ active: eventFilter === 'auth_failed' }" @click="eventFilter = 'auth_failed'">认证失败</button>
      </div>
    </div>

    <!-- Table -->
    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>设备</th><th>事件</th><th>Client ID</th><th>IP 地址</th><th>原因</th><th>发生时间</th></tr></thead>
        <tbody>
          <tr v-for="(l, i) in filtered" :key="i">
            <td class="mono">{{ l.device }}</td>
            <td><span class="event-tag" :class="l.event">{{ eventMap[l.event] }}</span></td>
            <td class="mono">{{ l.clientId }}</td>
            <td class="mono">{{ l.ip }}</td>
            <td class="reason">{{ l.reason }}</td>
            <td class="time">{{ l.time }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="filtered.length === 0" class="empty">暂无连接日志</div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow); display: flex; flex-direction: column; gap: 4px;
}
.stat-val { font-size: 28px; font-weight: 700; }
.stat-label { font-size: 13px; color: var(--text2); }
.stat-card.c-green .stat-val { color: var(--success); }
.stat-card.c-gray .stat-val { color: var(--text2); }
.stat-card.c-red .stat-val { color: var(--danger); }

.toolbar { margin-bottom: 16px; }
.filter-seg { display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; }
.filter-seg button {
  padding: 6px 14px; border: none; border-radius: 6px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.filter-seg button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; }
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th {
  text-align: left; padding: 12px 14px; font-size: 12px; font-weight: 600;
  color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}
.apple-table td { padding: 12px 14px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }

.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }
.reason { font-size: 13px; color: var(--text2); }

.event-tag { display: inline-block; padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.event-tag.online { background: rgba(52,199,89,0.1); color: var(--success); }
.event-tag.offline { background: rgba(0,0,0,0.05); color: var(--text2); }
.event-tag.auth_failed { background: rgba(255,59,48,0.1); color: var(--danger); }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
