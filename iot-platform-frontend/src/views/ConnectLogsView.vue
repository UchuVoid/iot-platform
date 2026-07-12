<script setup>
import { ref, computed, onMounted } from 'vue'
import { listConnectLogs } from '@/api/logs'
import { formatDateTime } from '@/utils/format'

const loading = ref(true)
const logs = ref([])

const eventFilter = ref('all')
const deviceFilter = ref('')

const filtered = computed(() => {
  return logs.value.filter(l => {
    if (eventFilter.value !== 'all' && l.eventType !== eventFilter.value) return false
    if (deviceFilter.value.trim() && !l.deviceId.includes(deviceFilter.value.trim())) return false
    return true
  })
})

const eventMap = { online: '上线', offline: '离线', auth_failed: '认证失败' }

const stats = computed(() => ({
  online: logs.value.filter(l => l.eventType === 'online').length,
  todayOnline: logs.value.filter(l => l.eventType === 'online').length,
  todayOffline: logs.value.filter(l => l.eventType === 'offline').length,
  authFailed: logs.value.filter(l => l.eventType === 'auth_failed').length,
}))

onMounted(async () => {
  try {
    logs.value = (await listConnectLogs()) || []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page">
    <div class="stats-row">
      <div class="stat-card c-green"><span class="stat-val">{{ stats.online }}</span><span class="stat-label">上线事件</span></div>
      <div class="stat-card"><span class="stat-val">{{ stats.todayOnline }}</span><span class="stat-label">上线次数</span></div>
      <div class="stat-card c-gray"><span class="stat-val">{{ stats.todayOffline }}</span><span class="stat-label">离线次数</span></div>
      <div class="stat-card c-red"><span class="stat-val">{{ stats.authFailed }}</span><span class="stat-label">认证失败</span></div>
    </div>

    <div class="toolbar">
      <div class="filter-seg">
        <button :class="{ active: eventFilter === 'all' }" @click="eventFilter = 'all'">全部</button>
        <button :class="{ active: eventFilter === 'online' }" @click="eventFilter = 'online'">上线</button>
        <button :class="{ active: eventFilter === 'offline' }" @click="eventFilter = 'offline'">离线</button>
        <button :class="{ active: eventFilter === 'auth_failed' }" @click="eventFilter = 'auth_failed'">认证失败</button>
      </div>
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="deviceFilter" placeholder="筛选设备 ID" />
      </div>
    </div>

    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>设备</th><th>事件</th><th>Client ID</th><th>原因</th><th>发生时间</th></tr></thead>
        <tbody>
          <tr v-for="l in filtered" :key="l.id">
            <td class="mono">{{ l.deviceId }}</td>
            <td><span class="status-dot" :class="l.eventType">{{ eventMap[l.eventType] || l.eventType }}</span></td>
            <td class="mono">{{ l.clientId }}</td>
            <td class="reason">{{ l.reason }}</td>
            <td class="time">{{ formatDateTime(l.eventTime) }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="filtered.length === 0" class="empty">暂无连接日志</div>
      <div v-if="!loading && filtered.length" class="table-footer">
        显示 1 至 {{ filtered.length }} 共 {{ logs.length }} 条结果
      </div>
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

.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; gap: 12px; flex-wrap: wrap; }
.filter-seg { display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; }
.filter-seg button {
  padding: 6px 14px; border: none; border-radius: 6px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.filter-seg button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 40px; width: 220px;
}
.search-box svg { width: 16px; height: 16px; color: var(--text3); flex-shrink: 0; }
.search-box input { border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%; }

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

.table-footer {
  padding: 12px 16px; font-size: 13px; color: var(--text2);
  border-top: 1px solid var(--line);
}

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
