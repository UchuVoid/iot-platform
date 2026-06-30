<script setup>
import { ref, computed } from 'vue'

const records = ref([
  { id: 'ALM_1001', device: 'DVC_TEMP_001', product: '温湿度传感器', content: '温度超过30°C', value: '31.5', status: 'pending', time: '2026-06-30 14:38:21' },
  { id: 'ALM_1000', device: 'DVC_TEMP_002', product: '温湿度传感器', content: '湿度过高', value: '82', status: 'confirmed', time: '2026-06-30 14:31:02' },
  { id: 'ALM_0999', device: 'DVC_TEMP_001', product: '温湿度传感器', content: '温度超过30°C', value: '32.1', status: 'confirmed', time: '2026-06-30 13:15:44' },
  { id: 'ALM_0998', device: 'DVC_LIGHT_002', product: '智能灯', content: '设备离线', value: 'offline', status: 'pending', time: '2026-06-30 12:08:33' },
  { id: 'ALM_0997', device: 'DVC_TEMP_003', product: '温湿度传感器', content: '温度超过30°C', value: '35.0', status: 'pending', time: '2026-06-30 11:22:10' },
])

const statusFilter = ref('all')
const filtered = computed(() => {
  if (statusFilter.value === 'all') return records.value
  return records.value.filter(r => r.status === statusFilter.value)
})

const stats = computed(() => ({
  today: records.value.length,
  pending: records.value.filter(r => r.status === 'pending').length,
  confirmed: records.value.filter(r => r.status === 'confirmed').length,
}))

function confirmAlert(id) {
  const r = records.value.find(r => r.id === id)
  if (r) r.status = 'confirmed'
}
</script>

<template>
  <div class="page">
    <!-- Stats -->
    <div class="stats-row">
      <div class="stat-card"><span class="stat-val">{{ stats.today }}</span><span class="stat-label">今日告警</span></div>
      <div class="stat-card c-amber"><span class="stat-val">{{ stats.pending }}</span><span class="stat-label">待处理</span></div>
      <div class="stat-card c-green"><span class="stat-val">{{ stats.confirmed }}</span><span class="stat-label">已确认</span></div>
    </div>

    <!-- Filter -->
    <div class="toolbar">
      <div class="filter-seg">
        <button :class="{ active: statusFilter === 'all' }" @click="statusFilter = 'all'">全部</button>
        <button :class="{ active: statusFilter === 'pending' }" @click="statusFilter = 'pending'">待处理</button>
        <button :class="{ active: statusFilter === 'confirmed' }" @click="statusFilter = 'confirmed'">已确认</button>
      </div>
    </div>

    <!-- Table -->
    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>告警 ID</th><th>设备</th><th>产品</th><th>告警内容</th><th>实际值</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="r in filtered" :key="r.id">
            <td class="mono">{{ r.id }}</td>
            <td class="mono">{{ r.device }}</td>
            <td>{{ r.product }}</td>
            <td class="fw5">{{ r.content }}</td>
            <td class="mono">{{ r.value }}</td>
            <td>
              <span class="status-tag" :class="r.status">
                {{ r.status === 'pending' ? '待处理' : '已确认' }}
              </span>
            </td>
            <td class="time">{{ r.time }}</td>
            <td>
              <button v-if="r.status === 'pending'" class="link-btn" @click="confirmAlert(r.id)">确认</button>
              <span v-else class="done-text">已处理</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="filtered.length === 0" class="empty">暂无告警记录</div>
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
.stat-card.c-amber .stat-val { color: var(--warn); }
.stat-card.c-green .stat-val { color: var(--success); }

.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filter-seg { display: flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; }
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
.fw5 { font-weight: 500; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }

.status-tag { display: inline-block; padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.status-tag.pending { background: rgba(255,159,10,0.1); color: var(--warn); }
.status-tag.confirmed { background: rgba(52,199,89,0.1); color: var(--success); }

.link-btn {
  background: none; border: none; color: var(--accent); font: inherit; font-size: 13px;
  font-weight: 500; cursor: pointer;
}
.link-btn:hover { color: var(--accent-h); }
.done-text { font-size: 12px; color: var(--text3); }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
