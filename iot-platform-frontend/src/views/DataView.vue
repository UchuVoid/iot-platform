<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/api/request'

const loading = ref(true)
const records = ref([])

const mockRecords = [
  { id: 1, deviceId: 'DVC_TEMP_001', productId: 'P_TEMP_SENSOR', payload: '{"temperature":24.2,"humidity":59.1}', reportedTime: '2026-06-30 14:30:12' },
  { id: 2, deviceId: 'DVC_TEMP_001', productId: 'P_TEMP_SENSOR', payload: '{"temperature":23.5,"humidity":61.9}', reportedTime: '2026-06-30 12:30:00' },
  { id: 3, deviceId: 'DVC_LIGHT_001', productId: 'P_SMART_LIGHT', payload: '{"switch":true,"brightness":80}', reportedTime: '2026-06-30 14:28:00' },
  { id: 4, deviceId: 'DVC_TEMP_001', productId: 'P_TEMP_SENSOR', payload: '{"temperature":22.8,"humidity":63.7}', reportedTime: '2026-06-30 10:30:00' },
]

const search = ref('')
const filtered = computed(() => {
  if (!search.value) return records.value
  return records.value.filter(r => r.deviceId.includes(search.value))
})

onMounted(async () => {
  try {
    const data = await request.get('/telemetry/records')
    records.value = data || mockRecords
  } catch {
    records.value = mockRecords
  }
  loading.value = false
})

function fmtPayload(p) {
  try { return JSON.stringify(JSON.parse(p)) } catch { return p }
}
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="search" placeholder="搜索设备 ID" />
      </div>
    </div>

    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>ID</th><th>设备</th><th>产品</th><th>上报数据</th><th>时间</th></tr></thead>
        <tbody>
          <tr v-for="r in filtered" :key="r.id">
            <td class="mono">{{ r.id }}</td>
            <td class="mono">{{ r.deviceId }}</td>
            <td>{{ r.productId }}</td>
            <td class="payload-cell mono">{{ fmtPayload(r.payload) }}</td>
            <td class="time">{{ r.reportedTime }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="filtered.length === 0 && !loading" class="empty">暂无遥测数据</div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }
.toolbar { margin-bottom: 20px; }
.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 40px; width: 280px;
}
.search-box svg { width: 16px; height: 16px; color: var(--text3); }
.search-box input { border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%; }
.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; }
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th { text-align: left; padding: 12px 16px; font-size: 12px; font-weight: 600; color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em; border-bottom: 1px solid rgba(0,0,0,0.06); }
.apple-table td { padding: 14px 16px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }
.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.payload-cell { max-width: 300px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }
.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
