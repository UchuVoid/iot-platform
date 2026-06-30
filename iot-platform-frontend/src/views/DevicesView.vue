<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import request from '@/api/request'

const router = useRouter()
const loading = ref(true)
const devices = ref([])

/* Filters */
const nameSearch = ref('')
const idSearch = ref('')
const statusFilter = ref('')
const productFilter = ref('')

/* Create dialog */
const showCreate = ref(false)
const newDevice = ref({ productId: '', nodeId: '', deviceName: '' })
const products = ref([])

/* Mock fallback data */
const mockDevices = [
  { deviceId: 'DVC_TEMP_001', deviceName: '教学楼-温湿度-01', productId: 'P_TEMP_SENSOR', productName: '温湿度传感器', productType: 'sensor', status: 'online', nodeId: 'temp-001', activatedTime: '2026-06-28T09:00:00', lastOnlineTime: '2026-06-30T14:40:00' },
  { deviceId: 'DVC_TEMP_002', deviceName: '实验室-温湿度-02', productId: 'P_TEMP_SENSOR', productName: '温湿度传感器', productType: 'sensor', status: 'online', nodeId: 'temp-002', activatedTime: '2026-06-28T10:15:00', lastOnlineTime: '2026-06-30T14:35:00' },
  { deviceId: 'DVC_LIGHT_001', deviceName: '教学楼-智能灯-01', productId: 'P_SMART_LIGHT', productName: '智能灯', productType: 'actuator', status: 'online', nodeId: 'light-001', activatedTime: '2026-06-29T08:30:00', lastOnlineTime: '2026-06-30T14:28:00' },
  { deviceId: 'DVC_LIGHT_002', deviceName: '实验室-智能灯-02', productId: 'P_SMART_LIGHT', productName: '智能灯', productType: 'actuator', status: 'offline', nodeId: 'light-002', activatedTime: '2026-06-29T09:00:00', lastOnlineTime: '2026-06-29T22:10:00' },
  { deviceId: 'DVC_TEMP_003', deviceName: '机房-温湿度-03', productId: 'P_TEMP_SENSOR', productName: '温湿度传感器', productType: 'sensor', status: 'inactive', nodeId: 'temp-003', activatedTime: null, lastOnlineTime: null },
  { deviceId: 'DVC_TEMP_004', deviceName: '宿舍-温湿度-04', productId: 'P_TEMP_SENSOR', productName: '温湿度传感器', productType: 'sensor', status: 'online', nodeId: 'temp-004', activatedTime: '2026-06-25T11:00:00', lastOnlineTime: '2026-06-30T14:42:00' },
  { deviceId: 'DVC_LIGHT_003', deviceName: '图书馆-智能灯-03', productId: 'P_SMART_LIGHT', productName: '智能灯', productType: 'actuator', status: 'offline', nodeId: 'light-003', activatedTime: '2026-06-20T14:00:00', lastOnlineTime: '2026-06-29T18:30:00' },
  { deviceId: 'DVC_SMOKE_001', deviceName: '机房-烟雾-01', productId: 'P_SMOKE', productName: '烟雾报警器', productType: 'sensor', status: 'online', nodeId: 'smoke-001', activatedTime: '2026-06-15T10:00:00', lastOnlineTime: '2026-06-30T14:38:00' },
]

const statusOptions = [
  { value: '', label: '全部状态' },
  { value: 'online', label: '在线' },
  { value: 'offline', label: '离线' },
  { value: 'inactive', label: '未激活' },
]

const statusMap = { online: '在线', offline: '离线', inactive: '未激活' }
const typeMap = { sensor: '传感器', actuator: '执行器' }
const protocolMap = { sensor: ['MQTT', 'JSON'], actuator: ['MQTT', 'JSON'] }

/* Filtering */
const filtered = computed(() => {
  return devices.value.filter(d => {
    if (nameSearch.value && !d.deviceName.includes(nameSearch.value)) return false
    if (idSearch.value && !d.deviceId.includes(idSearch.value)) return false
    if (statusFilter.value && d.status !== statusFilter.value) return false
    if (productFilter.value && d.productId !== productFilter.value) return false
    return true
  })
})

/* Client-side pagination */
const page = ref(1)
const pageSize = 12
const totalPages = computed(() => Math.max(1, Math.ceil(filtered.value.length / pageSize)))
const paged = computed(() => {
  const start = (page.value - 1) * pageSize
  return filtered.value.slice(start, start + pageSize)
})

const productNames = computed(() => {
  const map = new Map()
  devices.value.forEach(d => map.set(d.productId, d.productName))
  return map
})

/* Lifecycle */
onMounted(async () => {
  try {
    const [devs, prods] = await Promise.all([
      request.get('/devices'),
      request.get('/products'),
    ])
    devices.value = devs || mockDevices
    products.value = prods || []
  } catch {
    devices.value = mockDevices
    products.value = [
      { productId: 'P_TEMP_SENSOR', name: '温湿度传感器' },
      { productId: 'P_SMART_LIGHT', name: '智能灯' },
      { productId: 'P_SMOKE', name: '烟雾报警器' },
    ]
  }
  loading.value = false
})

function resetFilters() {
  nameSearch.value = ''
  idSearch.value = ''
  statusFilter.value = ''
  productFilter.value = ''
  page.value = 1
}

async function createDevice() {
  try {
    await request.post('/devices', newDevice.value)
    const dev = { ...newDevice.value, status: 'inactive', activatedTime: null, lastOnlineTime: null, productName: productNames.value.get(newDevice.value.productId) || '' }
    devices.value.push(dev)
  } catch {
    // Mock create
    const prod = products.value.find(p => p.productId === newDevice.value.productId)
    devices.value.push({
      ...newDevice.value, productName: prod?.name || '', productType: 'sensor',
      status: 'inactive', activatedTime: null, lastOnlineTime: null,
    })
  }
  showCreate.value = false
  newDevice.value = { productId: '', nodeId: '', deviceName: '' }
}

async function deleteDevice(id) {
  try {
    await ElMessageBox.confirm('确定要删除该设备吗？删除后不可恢复。', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await request.delete(`/devices/${id}`)
    ElMessage.success('删除成功')
  } catch {
    ElMessage.error('删除失败')
    return
  }
  devices.value = devices.value.filter(d => d.deviceId !== id)
}

function fmtTime(t) {
  if (!t) return '—'
  return t.replace('T', ' ').slice(0, 16)
}
</script>

<template>
  <div class="page">
    <!-- ═══ Toolbar ═══ -->
    <div class="toolbar">
      <div class="filters">
        <div class="filter-input">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <input v-model="nameSearch" placeholder="设备名称" @input="page = 1" />
        </div>
        <div class="filter-input">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
          <input v-model="idSearch" placeholder="设备编号" @input="page = 1" />
        </div>
        <select v-model="statusFilter" @change="page = 1">
          <option v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</option>
        </select>
        <select v-model="productFilter" @change="page = 1">
          <option value="">全部产品</option>
          <option v-for="(name, pid) in productNames" :key="pid" :value="pid">{{ name }}</option>
        </select>
        <button class="btn-accent" @click="page = 1">搜索</button>
        <button class="btn-ghost" @click="resetFilters">重置</button>
      </div>
      <div class="actions">
        <button class="btn-primary" @click="showCreate = true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          新增设备
        </button>
      </div>
    </div>

    <!-- ═══ Device Cards ═══ -->
    <div class="device-grid">
      <div v-for="d in paged" :key="d.deviceId" class="device-card">
        <!-- Header -->
        <div class="card-top">
          <div class="card-left">
            <div class="device-icon" :class="d.productType || 'sensor'">
              <svg v-if="d.productType === 'actuator'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M18 8A6 6 0 006 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 01-3.46 0"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/>
              </svg>
            </div>
            <div>
              <div class="device-name">{{ d.deviceName }}</div>
              <div class="device-sub">{{ d.productId }}</div>
            </div>
          </div>
          <span class="status-badge" :class="d.status">{{ statusMap[d.status] || d.status }}</span>
        </div>

        <!-- Protocol Tags -->
        <div class="proto-tags">
          <span class="proto-tag">MQTT</span>
          <span class="proto-tag">JSON</span>
        </div>

        <!-- Meta -->
        <div class="meta-grid">
          <div class="meta-row"><span class="meta-label">编号</span><span class="meta-val mono">{{ d.deviceId }}</span></div>
          <div class="meta-row"><span class="meta-label">产品</span><span class="meta-val">{{ d.productName || '—' }}</span></div>
          <div class="meta-row"><span class="meta-label">激活时间</span><span class="meta-val">{{ fmtTime(d.activatedTime) }}</span></div>
        </div>

        <!-- Actions -->
        <div class="card-actions">
          <button class="action-link" @click="router.push(`/devices/${d.deviceId}`)">查看详情</button>
          <button class="action-link secondary" @click="router.push('/logs/commands')">运行状态</button>
          <button class="action-link danger" @click="deleteDevice(d.deviceId)">删除</button>
        </div>
      </div>
    </div>

    <div v-if="filtered.length === 0 && !loading" class="empty">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
      <p>暂无匹配设备</p>
    </div>

    <!-- ═══ Pagination ═══ -->
    <div v-if="filtered.length > pageSize" class="pagination">
      <span class="page-info">共 {{ filtered.length }} 条</span>
      <div class="page-btns">
        <button :disabled="page <= 1" @click="page--">‹</button>
        <button v-for="p in totalPages" :key="p" :class="{ active: p === page }" @click="page = p">{{ p }}</button>
        <button :disabled="page >= totalPages" @click="page++">›</button>
      </div>
    </div>

    <!-- ═══ Create Dialog ═══ -->
    <Transition name="fade">
      <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
        <div class="dialog">
          <h3>新增设备</h3>
          <div class="form-group">
            <label>所属产品</label>
            <select v-model="newDevice.productId">
              <option value="" disabled>请选择产品</option>
              <option v-for="p in products" :key="p.productId" :value="p.productId">{{ p.name || p.productName }}</option>
            </select>
          </div>
          <div class="form-group">
            <label>设备名称</label>
            <input v-model="newDevice.deviceName" placeholder="如：教学楼-温湿度-05" />
          </div>
          <div class="form-group">
            <label>节点 ID</label>
            <input v-model="newDevice.nodeId" placeholder="如：temp-005" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button class="btn-primary" @click="createDevice" :disabled="!newDevice.productId || !newDevice.deviceName.trim() || !newDevice.nodeId.trim()">确认</button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: 1280px; }

/* ═══ Toolbar ═══ */
.toolbar {
  display: flex; justify-content: space-between; align-items: flex-start;
  margin-bottom: 20px; gap: 12px; flex-wrap: wrap;
}
.filters {
  display: flex; gap: 8px; align-items: center; flex-wrap: wrap;
}
.filter-input {
  display: flex; align-items: center; gap: 6px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 8px; padding: 0 10px; height: 36px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.filter-input:focus-within { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.filter-input svg { width: 14px; height: 14px; color: var(--text3); flex-shrink: 0; }
.filter-input input {
  border: none; background: none; outline: none; font: inherit; font-size: 13px;
  color: var(--text); width: 120px;
}
.filter-input input::placeholder { color: var(--text3); }

.filters select {
  height: 36px; padding: 0 10px; border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 8px; background: var(--card); font: inherit; font-size: 13px;
  color: var(--text); outline: none; cursor: pointer;
  transition: border-color 0.15s;
}
.filters select:focus { border-color: var(--accent); }

.btn-accent {
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px;
  font-weight: 600; cursor: pointer; transition: background 0.15s;
}
.btn-accent:hover { background: var(--accent-h); }
.btn-ghost {
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: rgba(0,0,0,0.04); color: var(--text2); font: inherit; font-size: 13px;
  font-weight: 500; cursor: pointer; transition: background 0.15s;
}
.btn-ghost:hover { background: rgba(0,0,0,0.08); }

.btn-primary {
  display: flex; align-items: center; gap: 6px;
  height: 36px; padding: 0 16px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px;
  font-weight: 600; cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary svg { width: 14px; height: 14px; }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }

/* ═══ Device Grid ═══ */
.device-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px;
}

.device-card {
  background: var(--card); border-radius: 12px; padding: 18px;
  box-shadow: var(--shadow); transition: transform 0.2s, box-shadow 0.2s;
}
.device-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); }

.card-top {
  display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 10px;
}
.card-left { display: flex; gap: 10px; align-items: center; }
.device-icon {
  width: 40px; height: 40px; border-radius: 10px;
  display: grid; place-items: center; flex-shrink: 0;
}
.device-icon.sensor { background: rgba(0,122,255,0.1); color: var(--accent); }
.device-icon.actuator { background: rgba(175,82,222,0.1); color: var(--purple); }
.device-icon svg { width: 20px; height: 20px; }

.device-name { font-size: 14px; font-weight: 600; line-height: 1.3; }
.device-sub { font-size: 12px; color: var(--text3); font-family: var(--mono); }

.status-badge {
  padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500;
  flex-shrink: 0; white-space: nowrap;
}
.status-badge.online { background: rgba(52,199,89,0.12); color: var(--success); }
.status-badge.offline { background: rgba(0,0,0,0.05); color: var(--text2); }
.status-badge.inactive { background: rgba(0,0,0,0.03); color: var(--text3); }

/* Protocol Tags */
.proto-tags { display: flex; gap: 6px; margin-bottom: 12px; }
.proto-tag {
  padding: 2px 8px; border-radius: 4px; font-size: 11px; font-weight: 600;
  background: rgba(0,122,255,0.06); color: var(--accent); letter-spacing: 0.02em;
}

/* Meta */
.meta-grid { margin-bottom: 12px; }
.meta-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 5px 0; border-bottom: 1px solid rgba(0,0,0,0.03); font-size: 13px;
}
.meta-row:last-child { border-bottom: none; }
.meta-label { color: var(--text2); flex-shrink: 0; }
.meta-val { color: var(--text); text-align: right; }
.mono { font-family: var(--mono); font-size: 12px; }

/* Actions */
.card-actions {
  display: flex; gap: 4px; padding-top: 10px; border-top: 1px solid rgba(0,0,0,0.06);
}
.action-link {
  flex: 1; border: none; background: transparent; color: var(--accent);
  font: inherit; font-size: 12px; font-weight: 500; cursor: pointer;
  padding: 6px 0; border-radius: 6px; transition: background 0.15s, color 0.15s;
}
.action-link:hover { background: rgba(0,122,255,0.06); }
.action-link.secondary { color: var(--text2); }
.action-link.secondary:hover { background: rgba(0,0,0,0.04); color: var(--text); }
.action-link.danger { color: var(--danger); }
.action-link.danger:hover { background: rgba(255,59,48,0.06); }

/* Empty */
.empty {
  text-align: center; padding: 60px 20px; color: var(--text3);
}
.empty svg { width: 48px; height: 48px; margin-bottom: 12px; opacity: 0.4; }
.empty p { font-size: 14px; }

/* ═══ Pagination ═══ */
.pagination {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 20px; padding: 12px 0;
}
.page-info { font-size: 13px; color: var(--text2); }
.page-btns { display: flex; gap: 4px; }
.page-btns button {
  min-width: 32px; height: 32px; border: 1px solid rgba(0,0,0,0.08);
  border-radius: 8px; background: var(--card); color: var(--text2);
  font: inherit; font-size: 13px; cursor: pointer; transition: all 0.15s;
  display: grid; place-items: center;
}
.page-btns button:hover:not(:disabled) { border-color: var(--accent); color: var(--accent); }
.page-btns button.active {
  background: var(--accent); color: #fff; border-color: var(--accent);
}
.page-btns button:disabled { opacity: 0.3; cursor: not-allowed; }

/* ═══ Dialog ═══ */
.overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.3); backdrop-filter: blur(4px);
  display: grid; place-items: center; z-index: 50;
}
.dialog {
  background: var(--card); border-radius: 16px; padding: 28px; width: 420px;
  box-shadow: var(--shadow-lg);
}
.dialog h3 { font-size: 18px; font-weight: 700; margin-bottom: 20px; }
.form-group { margin-bottom: 16px; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 6px; }
.form-group input, .form-group select {
  width: 100%; height: 40px; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s; background: #fff;
}
.form-group input:focus, .form-group select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 24px; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* Responsive */
@media (max-width: 900px) {
  .device-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 600px) {
  .device-grid { grid-template-columns: 1fr; }
  .filters { flex-direction: column; align-items: stretch; }
  .filter-input input { width: 100%; }
}
</style>
