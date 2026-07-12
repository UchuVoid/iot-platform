<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import {
  listDevices,
  createDevice,
  updateDevice,
  deleteDevice as deleteDeviceApi,
  getLatestTelemetry,
} from '@/api/devices'
import { listProducts } from '@/api/products'
import { formatDateTime, statusText, parseJsonObject } from '@/utils/format'
import { storeToRefs } from 'pinia'
import { useRealtimeStore } from '@/stores/realtime'

const router = useRouter()
const loading = ref(true)
const devices = ref([])
const products = ref([])

/* Filters */
const nameSearch = ref('')
const idSearch = ref('')
const statusFilter = ref('')
const productFilter = ref('')

/* Create dialog */
const showCreate = ref(false)
const creating = ref(false)
const newDevice = ref({ productId: '', nodeId: '', deviceName: '', location: '' })

/* Credential dialog */
const showCredential = ref(false)
const credentialDevice = ref(null)

/* Edit dialog */
const showEdit = ref(false)
const editDevice = ref(null)
const editName = ref('')
const editLocation = ref('')
const saving = ref(false)

/* Latest telemetry by deviceId */
const telemetryMap = ref(new Map())

const statusOptions = [
  { value: '', label: '全部状态' },
  { value: 'online', label: '在线' },
  { value: 'offline', label: '离线' },
  { value: 'inactive', label: '未激活' },
]

/* Filtering */
const filtered = computed(() => {
  return devices.value.filter((d) => {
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

async function loadPageTelemetry() {
  if (!paged.value.length) return
  const results = await Promise.allSettled(
    paged.value.map((d) => getLatestTelemetry(d.deviceId, { silentError: true })),
  )
  const next = new Map(telemetryMap.value)
  paged.value.forEach((d, i) => {
    const result = results[i]
    if (result.status === 'fulfilled' && result.value) {
      next.set(d.deviceId, result.value)
    }
  })
  telemetryMap.value = next
}

function telemetryEntries(deviceId) {
  const latest = telemetryMap.value.get(deviceId)
  if (!latest?.payload) return []
  return Object.entries(parseJsonObject(latest.payload))
}

function telemetrySummary(deviceId) {
  return telemetryEntries(deviceId)
    .slice(0, 3)
    .map(([key, value]) => `${key}: ${value}`)
    .join('，')
}

const statusCounts = computed(() => {
  return devices.value.reduce((acc, device) => {
    if (device.status === 'online') acc.online += 1
    else if (device.status === 'inactive') acc.inactive += 1
    else acc.offline += 1
    return acc
  }, { online: 0, offline: 0, inactive: 0 })
})

async function loadDevices() {
  loading.value = true
  try {
    devices.value = await listDevices()
  } catch {
    devices.value = []
    ElMessage.error('加载设备列表失败')
  } finally {
    loading.value = false
    await loadPageTelemetry()
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const [devs, prods] = await Promise.all([listDevices(), listProducts()])
    devices.value = devs || []
    products.value = prods || []
  } catch {
    devices.value = []
    products.value = []
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
    await loadPageTelemetry()
  }
})

watch(paged, () => {
  loadPageTelemetry()
})

const { connected, lastTelemetry, lastDevice } = storeToRefs(useRealtimeStore())
watch(lastTelemetry, (msg) => {
  if (msg?.deviceId) {
    const next = new Map(telemetryMap.value)
    next.set(msg.deviceId, msg)
    telemetryMap.value = next
  }
})

watch(lastDevice, (msg) => {
  if (!msg?.deviceId) return
  devices.value = devices.value.map((device) => (
    device.deviceId === msg.deviceId ? { ...device, ...msg } : device
  ))
})

function resetFilters() {
  nameSearch.value = ''
  idSearch.value = ''
  statusFilter.value = ''
  productFilter.value = ''
  page.value = 1
}

async function handleCreate() {
  if (!newDevice.value.productId || !newDevice.value.deviceName.trim() || !newDevice.value.nodeId.trim()) {
    return
  }
  creating.value = true
  try {
    const created = await createDevice({
      productId: newDevice.value.productId,
      nodeId: newDevice.value.nodeId.trim(),
      deviceName: newDevice.value.deviceName.trim(),
      location: newDevice.value.location.trim() || null,
    })
    credentialDevice.value = created
    showCredential.value = true
    showCreate.value = false
    newDevice.value = { productId: '', nodeId: '', deviceName: '', location: '' }
    await loadDevices()
    ElMessage.success('设备注册成功')
  } catch {
    /* request interceptor shows error */
  } finally {
    creating.value = false
  }
}

function openEdit(device) {
  editDevice.value = device
  editName.value = device.deviceName
  editLocation.value = device.location || ''
  showEdit.value = true
}

async function handleEdit() {
  if (!editDevice.value || !editName.value.trim()) return
  saving.value = true
  try {
    await updateDevice(editDevice.value.deviceId, {
      deviceName: editName.value.trim(),
      location: editLocation.value.trim() || null,
    })
    ElMessage.success('更新成功')
    showEdit.value = false
    await loadDevices()
  } catch {
    /* request interceptor shows error */
  } finally {
    saving.value = false
  }
}

async function handleDelete(id) {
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
    await deleteDeviceApi(id)
    ElMessage.success('删除成功')
    await loadDevices()
  } catch {
    /* request interceptor shows error */
  }
}

function statusLabel(status) {
  return statusText[status] || status
}

function deviceIconKind(device) {
  const text = `${device.productId || ''} ${device.productName || ''} ${device.deviceName || ''}`.toLowerCase()
  if (text.includes('smoke') || text.includes('烟') || text.includes('雾')) return 'smoke'
  if (text.includes('light') || text.includes('灯')) return 'light'
  if (text.includes('temp') || text.includes('温') || text.includes('湿')) return 'climate'
  if (text.includes('sensor') || text.includes('传感') || text.includes('探测')) return 'sensor'
  return 'device'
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
          <option v-for="p in products" :key="p.id" :value="p.id">{{ p.name }}</option>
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

    <div class="realtime-strip">
      <div class="realtime-item">
        <span class="status-dot online"></span>
        <strong>{{ statusCounts.online }}</strong>
        <span>在线</span>
      </div>
      <div class="realtime-item">
        <span class="status-dot offline"></span>
        <strong>{{ statusCounts.offline }}</strong>
        <span>离线</span>
      </div>
      <div class="realtime-item">
        <span class="status-dot inactive"></span>
        <strong>{{ statusCounts.inactive }}</strong>
        <span>未激活</span>
      </div>
      <div class="realtime-item socket" :class="{ connected }">
        <span class="socket-dot"></span>
        <span>WebSocket {{ connected ? '已连接' : '未连接' }}</span>
      </div>
    </div>

    <!-- ═══ Device Grid ═══ -->
    <div v-if="loading" class="loading-hint">加载中…</div>
    <div v-else class="card-grid">
      <div v-for="d in paged" :key="d.deviceId" class="device-card">
        <div class="card-header">
          <div class="card-icon" :class="[d.status, deviceIconKind(d)]">
            <svg v-if="deviceIconKind(d) === 'smoke'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <rect x="6" y="5" width="12" height="9" rx="2"/>
              <path d="M9 18h6"/>
              <path d="M12 14v4"/>
              <path d="M8.5 9.5h7"/>
              <path d="M8 21c1.1-1 2.2-1 3.3 0s2.2 1 3.4 0S17 20 18 21"/>
            </svg>
            <svg v-else-if="deviceIconKind(d) === 'climate'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 13.5V5.8a3 3 0 116 0v7.7a5 5 0 11-6 0z"/>
              <path d="M12 17.5v-6"/>
              <path d="M18.5 7.5c1.4 1.5 2.5 3.1 2.5 4.7a2.5 2.5 0 01-5 0c0-1.6 1.1-3.2 2.5-4.7z"/>
            </svg>
            <svg v-else-if="deviceIconKind(d) === 'light'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 18h6"/>
              <path d="M10 22h4"/>
              <path d="M8.6 14.8a6 6 0 116.8 0c-.9.7-1.4 1.6-1.4 2.7h-4c0-1.1-.5-2-1.4-2.7z"/>
              <path d="M12 2v1.5M4.9 5.1l1 1M19.1 5.1l-1 1M3 12h1.5M19.5 12H21"/>
            </svg>
            <svg v-else-if="deviceIconKind(d) === 'sensor'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 4v3"/>
              <path d="M6.8 6.8l2.1 2.1"/>
              <path d="M17.2 6.8l-2.1 2.1"/>
              <circle cx="12" cy="13" r="4"/>
              <path d="M4 18h16"/>
              <path d="M8 21h8"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <rect x="4" y="5" width="16" height="12" rx="2"/>
              <path d="M8 21h8M12 17v4"/>
              <path d="M8 9h.01M12 9h.01M16 9h.01"/>
              <path d="M8 13h8"/>
            </svg>
          </div>
          <div class="card-title-area">
            <div class="card-name">{{ d.deviceName }}</div>
            <div class="card-id mono">{{ d.deviceId }}</div>
          </div>
          <span class="status-badge" :class="d.status">{{ statusLabel(d.status) }}</span>
        </div>

        <div class="card-meta">
          <div class="meta-row">
            <span class="meta-label">所属产品</span>
            <span class="meta-val product-tag" :class="deviceIconKind(d)">{{ d.productName || d.productId || '—' }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">所在地</span>
            <span class="meta-val">{{ d.location || '未设置' }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">最后上线</span>
            <span class="meta-val">{{ formatDateTime(d.lastOnlineTime) }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">注册时间</span>
            <span class="meta-val">{{ formatDateTime(d.createdTime) }}</span>
          </div>
        </div>

        <div v-if="telemetrySummary(d.deviceId)" class="card-telemetry">
          <span class="tl-label">最新数据</span>
          <span class="tl-val">{{ telemetrySummary(d.deviceId) }}</span>
        </div>

        <div class="card-actions">
          <button class="card-action" @click="router.push(`/devices/${d.deviceId}`)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
            详情
          </button>
          <button class="card-action" @click="openEdit(d)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 013 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            编辑
          </button>
          <button class="card-action danger" @click="handleDelete(d.deviceId)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
            删除
          </button>
        </div>
      </div>
    </div>

    <div v-if="filtered.length === 0 && !loading" class="empty">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
      <p>暂无匹配设备</p>
    </div>

    <!-- ═══ Pagination ═══ -->
    <div v-if="filtered.length > pageSize" class="pg-bar">
      <span class="pg-info">显示 {{ (page - 1) * pageSize + 1 }} 至 {{ Math.min(page * pageSize, filtered.length) }} 共 {{ filtered.length }} 条结果</span>
      <div class="pg-btns">
        <button :disabled="page <= 1" @click="page--">&lsaquo;</button>
        <button v-for="p in totalPages" :key="p" :class="{ active: p === page }" @click="page = p">{{ p }}</button>
        <button :disabled="page >= totalPages" @click="page++">&rsaquo;</button>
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
              <option v-for="p in products" :key="p.id" :value="p.id">{{ p.name }}</option>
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
          <div class="form-group">
            <label>所在地</label>
            <input v-model="newDevice.location" maxlength="100" placeholder="如：教学楼A区" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button
              class="btn-primary"
              :disabled="creating || !newDevice.productId || !newDevice.deviceName.trim() || !newDevice.nodeId.trim()"
              @click="handleCreate"
            >
              {{ creating ? '提交中…' : '确认' }}
            </button>
          </div>
        </div>
      </div>
    </Transition>

    <!-- ═══ Credential Dialog ═══ -->
    <Transition name="fade">
      <div v-if="showCredential && credentialDevice" class="overlay" @click.self="showCredential = false">
        <div class="dialog credential-dialog">
          <h3>设备凭证</h3>
          <p class="dialog-desc">请妥善保存以下 MQTT 连接凭证，密码仅显示一次。</p>
          <div class="credential-list">
            <div class="credential-row">
              <span class="credential-label">Device ID</span>
              <span class="credential-val mono">{{ credentialDevice.deviceId }}</span>
            </div>
            <div class="credential-row">
              <span class="credential-label">Secret</span>
              <span class="credential-val mono">{{ credentialDevice.secret }}</span>
            </div>
            <div class="credential-row">
              <span class="credential-label">Client ID</span>
              <span class="credential-val mono">{{ credentialDevice.deviceId }}</span>
            </div>
            <div class="credential-row">
              <span class="credential-label">Username</span>
              <span class="credential-val mono">{{ credentialDevice.deviceId }}</span>
            </div>
            <div class="credential-row">
              <span class="credential-label">Password</span>
              <span class="credential-val mono">{{ credentialDevice.secret }}</span>
            </div>
          </div>
          <div class="dialog-actions">
            <button class="btn-primary" @click="showCredential = false">我已保存</button>
          </div>
        </div>
      </div>
    </Transition>

    <!-- ═══ Edit Dialog ═══ -->
    <Transition name="fade">
      <div v-if="showEdit" class="overlay" @click.self="showEdit = false">
        <div class="dialog">
          <h3>编辑设备</h3>
          <div class="form-group">
            <label>设备名称</label>
            <input v-model="editName" placeholder="设备名称" />
          </div>
          <div class="form-group">
            <label>所在地</label>
            <input v-model="editLocation" maxlength="100" placeholder="如：实验室B区" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showEdit = false">取消</button>
            <button class="btn-primary" :disabled="saving || !editName.trim()" @click="handleEdit">
              {{ saving ? '保存中…' : '保存' }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: none; }
.mono { font-family: var(--mono); font-size: 12px; }

.loading-hint {
  text-align: center; padding: 40px; color: var(--text2); font-size: 14px;
}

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

.realtime-strip {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}
.realtime-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  color: var(--text2);
  font-size: 13px;
}
.realtime-item strong {
  color: var(--text);
  font-size: 15px;
}
.realtime-item .status-dot::before {
  width: 7px;
  height: 7px;
}
.socket-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--danger);
}
.realtime-item.socket.connected .socket-dot {
  background: var(--success);
  box-shadow: 0 0 6px rgba(22,185,129,0.4);
}

/* ═══ Device Card Grid ═══ */
.card-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.device-card {
  background: var(--card);
  border-radius: 14px;
  padding: 22px;
  box-shadow: var(--shadow);
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: box-shadow 0.2s, transform 0.15s;
  border: 1px solid transparent;
}
.device-card:hover {
  box-shadow: var(--shadow-lg);
  border-color: rgba(0,122,255,0.08);
  transform: translateY(-2px);
}

.card-header {
  display: flex; align-items: flex-start; gap: 12px;
}
.card-icon {
  width: 52px; height: 52px; border-radius: 16px;
  display: grid; place-items: center; flex-shrink: 0; position: relative;
  background: rgba(0,0,0,0.05); color: var(--text2);
  box-shadow: inset 0 0 0 1px rgba(255,255,255,0.7), 0 8px 18px rgba(37,63,103,0.07);
}
.card-icon::after {
  content: '';
  position: absolute;
  right: 8px;
  top: 8px;
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: currentColor;
  opacity: 0.38;
}
.card-icon svg { width: 25px; height: 25px; }
.card-icon.smoke {
  background: linear-gradient(145deg, #eef2f7, #f8fafc);
  color: #64748b;
}
.card-icon.climate {
  background: linear-gradient(145deg, rgba(20,184,166,0.16), rgba(14,165,233,0.11));
  color: #0f9f8f;
}
.card-icon.light {
  background: linear-gradient(145deg, rgba(251,191,36,0.22), rgba(249,115,22,0.08));
  color: #d98200;
}
.card-icon.sensor {
  background: linear-gradient(145deg, rgba(99,102,241,0.14), rgba(47,107,255,0.09));
  color: #4f46e5;
}
.card-icon.device {
  background: rgba(0,0,0,0.05);
  color: var(--text2);
}
.card-icon.online {
  box-shadow: inset 0 0 0 1px rgba(22,185,129,0.24), 0 8px 18px rgba(37,63,103,0.07);
}
.card-icon.offline {
  filter: saturate(0.72);
  opacity: 0.9;
}
.card-icon.inactive {
  box-shadow: inset 0 0 0 1px rgba(255,159,10,0.24), 0 8px 18px rgba(37,63,103,0.07);
}

.card-title-area { flex: 1; min-width: 0; }
.card-name {
  font-size: 15px; font-weight: 700; color: var(--text);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.card-id { font-size: 12px; color: var(--text3); margin-top: 2px; }

.status-badge {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 3px 10px; border-radius: 7px; font-size: 11px; font-weight: 600;
  flex-shrink: 0; white-space: nowrap;
}
.status-badge.online { background: rgba(52,199,89,0.12); color: var(--success); }
.status-badge.online::before {
  content: ''; width: 6px; height: 6px; border-radius: 50%; background: var(--success);
}
.status-badge.offline { background: rgba(0,0,0,0.05); color: var(--text2); }
.status-badge.offline::before {
  content: ''; width: 6px; height: 6px; border-radius: 50%; background: var(--text3);
}
.status-badge.inactive { background: rgba(255,159,10,0.12); color: var(--warn); }
.status-badge.inactive::before {
  content: ''; width: 6px; height: 6px; border-radius: 50%; background: var(--warn);
}

.card-meta {
  display: flex; flex-direction: column; gap: 7px;
  padding: 10px 0; border-top: 1px solid var(--line);
}
.meta-row {
  display: flex; justify-content: space-between; align-items: center; font-size: 13px;
}
.meta-label { color: var(--text3); font-weight: 500; }
.meta-val { color: var(--text2); }
.product-tag {
  padding: 2px 8px; border-radius: 5px; font-size: 12px; font-weight: 600;
  background: rgba(0,122,255,0.06); color: var(--accent);
}
.product-tag.smoke {
  background: rgba(100,116,139,0.1);
  color: #475569;
}
.product-tag.climate {
  background: rgba(20,184,166,0.1);
  color: #0f766e;
}
.product-tag.light {
  background: rgba(245,158,11,0.12);
  color: #b45309;
}
.product-tag.sensor {
  background: rgba(79,70,229,0.1);
  color: #4f46e5;
}

.card-telemetry {
  padding: 10px 12px; border-radius: 8px;
  background: #f6f8fa; border: 1px solid rgba(0,0,0,0.04);
  display: flex; flex-direction: column; gap: 4px;
}
.tl-label { font-size: 11px; font-weight: 700; color: var(--text3); text-transform: uppercase; letter-spacing: 0.04em; }
.tl-val { font-size: 12px; color: var(--text2); font-family: var(--mono); line-height: 1.5; }

.card-actions {
  display: flex; align-items: center; gap: 4px;
  padding-top: 10px; border-top: 1px solid var(--line);
}
.card-action {
  display: inline-flex; align-items: center; gap: 5px;
  border: none; background: transparent; cursor: pointer;
  color: var(--accent); font: inherit; font-size: 12px; font-weight: 600;
  padding: 6px 10px; border-radius: 7px;
  transition: background 0.15s, color 0.15s;
}
.card-action svg { width: 14px; height: 14px; }
.card-action:hover { background: rgba(47,107,255,0.08); }
.card-action.danger { color: var(--danger); }
.card-action.danger:hover { background: rgba(239,68,68,0.08); }

/* Empty */
.empty {
  text-align: center; padding: 60px 20px; color: var(--text3);
}
.empty svg { width: 48px; height: 48px; margin-bottom: 12px; opacity: 0.4; }
.empty p { font-size: 14px; }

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
.dialog-desc { font-size: 13px; color: var(--text2); margin: -12px 0 16px; line-height: 1.5; }
.form-group { margin-bottom: 16px; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 6px; }
.form-group input, .form-group select {
  width: 100%; height: 40px; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s; background: #fff;
}
.form-group input:focus, .form-group select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 24px; }

.credential-dialog { width: 460px; }
.credential-list { margin-bottom: 8px; }
.credential-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 10px 0; border-bottom: 1px solid rgba(0,0,0,0.06); font-size: 14px;
}
.credential-row:last-child { border-bottom: none; }
.credential-label { color: var(--text2); flex-shrink: 0; }
.credential-val { color: var(--text); text-align: right; word-break: break-all; max-width: 65%; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 1100px) {
  .card-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 640px) {
  .card-grid { grid-template-columns: 1fr; }
  .filters { flex-direction: column; align-items: stretch; }
  .filter-input input { width: 100%; }
}
</style>
