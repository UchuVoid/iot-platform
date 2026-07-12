<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { listAlertRecords, confirmAlertRecord } from '@/api/alerts'
import { listProducts } from '@/api/products'
import { formatDateTime } from '@/utils/format'

const loading = ref(true)
const records = ref([])
const products = ref([])

const statusFilter = ref('all')
const deviceFilter = ref('')

const productMap = computed(() => {
  const map = new Map()
  products.value.forEach(p => map.set(p.id, p.name))
  return map
})

const stats = computed(() => ({
  total: records.value.length,
  pending: records.value.filter(r => r.status === 'pending').length,
  confirmed: records.value.filter(r => r.status === 'confirmed').length,
}))

async function loadRecords() {
  loading.value = true
  try {
    const params = { limit: 100 }
    if (statusFilter.value !== 'all') params.status = statusFilter.value
    if (deviceFilter.value.trim()) params.deviceId = deviceFilter.value.trim()
    records.value = (await listAlertRecords(params)) || []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  products.value = (await listProducts()) || []
  await loadRecords()
})

watch([statusFilter, deviceFilter], loadRecords)

async function confirmAlert(record) {
  let remark = ''
  try {
    const { value } = await ElMessageBox.prompt('请输入处理备注（可选）', '确认告警', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      inputPlaceholder: '已处理',
    })
    remark = value || ''
  } catch {
    return
  }
  await confirmAlertRecord(record.id, remark)
  record.status = 'confirmed'
  ElMessage.success('告警已确认')
  await loadRecords()
}
</script>

<template>
  <div class="page">
    <div class="stats-row">
      <div class="stat-card"><span class="stat-val">{{ stats.total }}</span><span class="stat-label">告警总数</span></div>
      <div class="stat-card c-amber"><span class="stat-val">{{ stats.pending }}</span><span class="stat-label">待处理</span></div>
      <div class="stat-card c-green"><span class="stat-val">{{ stats.confirmed }}</span><span class="stat-label">已确认</span></div>
    </div>

    <div class="toolbar">
      <div class="filter-seg">
        <button :class="{ active: statusFilter === 'all' }" @click="statusFilter = 'all'">全部</button>
        <button :class="{ active: statusFilter === 'pending' }" @click="statusFilter = 'pending'">待处理</button>
        <button :class="{ active: statusFilter === 'confirmed' }" @click="statusFilter = 'confirmed'">已确认</button>
      </div>
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="deviceFilter" placeholder="筛选设备 ID" />
      </div>
    </div>

    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>告警 ID</th><th>设备</th><th>产品</th><th>告警内容</th><th>实际值</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="r in records" :key="r.id">
            <td class="mono">{{ r.id }}</td>
            <td class="mono">{{ r.deviceId }}</td>
            <td>{{ productMap.get(r.productId) || r.productId }}</td>
            <td class="fw5">{{ r.alertContent }}</td>
            <td class="mono">{{ r.actualValue }}</td>
            <td>
              <span class="status-dot" :class="r.status">
                {{ r.status === 'pending' ? '待处理' : '已确认' }}
              </span>
            </td>
            <td class="time">{{ formatDateTime(r.alertTime) }}</td>
            <td>
              <button v-if="r.status === 'pending'" class="icon-btn confirm" title="确认告警" @click="confirmAlert(r)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
              </button>
              <span v-else class="done-text">已处理</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="records.length === 0" class="empty">暂无告警记录</div>
      <div v-if="!loading && records.length" class="table-footer">
        显示 1 至 {{ records.length }} 共 {{ records.length }} 条结果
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
.stat-card.c-amber .stat-val { color: var(--warn); }
.stat-card.c-green .stat-val { color: var(--success); }

.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; gap: 12px; flex-wrap: wrap; }
.filter-seg { display: flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px; }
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
.fw5 { font-weight: 500; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }

.icon-btn {
  width: 30px; height: 30px; border: none; background: transparent; cursor: pointer;
  color: var(--text3); border-radius: 6px; display: grid; place-items: center;
  transition: all 0.15s;
}
.icon-btn.confirm:hover { background: rgba(52,199,89,0.1); color: var(--success); }
.icon-btn svg { width: 15px; height: 15px; }

.table-footer {
  padding: 12px 16px; font-size: 13px; color: var(--text2);
  border-top: 1px solid var(--line);
}

.done-text { font-size: 12px; color: var(--text3); }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
