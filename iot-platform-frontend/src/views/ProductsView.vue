<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { listProducts, createProduct, updateProduct, deleteProduct } from '@/api/products'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const search = ref('')
const typeFilter = ref('')
const products = ref([])

const showCreate = ref(false)
const showEdit = ref(false)
const form = ref({ name: '', type: 'sensor', description: '' })
const editingId = ref(null)

const filteredProducts = computed(() => {
  let list = products.value
  if (typeFilter.value) {
    list = list.filter(p => p.type === typeFilter.value)
  }
  const q = search.value.trim().toLowerCase()
  if (q) {
    list = list.filter(p => p.name.toLowerCase().includes(q) || p.id.toLowerCase().includes(q))
  }
  return list
})

const page = ref(1)
const pageSize = 12
const totalPages = computed(() => Math.max(1, Math.ceil(filteredProducts.value.length / pageSize)))
const paged = computed(() => {
  const start = (page.value - 1) * pageSize
  return filteredProducts.value.slice(start, start + pageSize)
})

async function loadProducts() {
  loading.value = true
  try {
    products.value = (await listProducts()) || []
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.value = { name: '', type: 'sensor', description: '' }
  editingId.value = null
}

function openCreate() {
  resetForm()
  showCreate.value = true
}

function openEdit(product) {
  editingId.value = product.id
  form.value = {
    name: product.name,
    type: product.type,
    description: product.description || '',
  }
  showEdit.value = true
}

function typeLabel(type) {
  return type === 'sensor' ? '温湿度传感器' : type === 'actuator' ? '智能执行器' : (type || '—')
}

function productIconKind(product) {
  const text = `${product.id || ''} ${product.name || ''} ${product.type || ''}`.toLowerCase()
  if (text.includes('light') || text.includes('灯')) return 'light'
  if (text.includes('temp') || text.includes('温') || text.includes('湿')) return 'climate'
  return product.type === 'actuator' ? 'actuator' : 'sensor'
}

async function submitCreate() {
  const name = form.value.name.trim()
  if (!name) return
  const payload = {
    name,
    type: form.value.type,
    description: form.value.description.trim() || undefined,
  }
  await createProduct(payload)
  ElMessage.success('创建成功')
  showCreate.value = false
  resetForm()
  await loadProducts()
}

async function submitEdit() {
  const name = form.value.name.trim()
  if (!name || !editingId.value) return
  const payload = {
    name,
    type: form.value.type,
    description: form.value.description.trim() || undefined,
  }
  await updateProduct(editingId.value, payload)
  ElMessage.success('更新成功')
  showEdit.value = false
  resetForm()
  await loadProducts()
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('确定要删除该产品吗？关联的设备和物模型将被清除。', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  await deleteProduct(id)
  ElMessage.success('删除成功')
  await loadProducts()
}

function resetFilters() {
  search.value = ''
  typeFilter.value = ''
  page.value = 1
}

onMounted(loadProducts)
</script>

<template>
  <div class="page">
    <!-- Toolbar -->
    <div class="toolbar">
      <div class="filters">
        <div class="search-box">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <input v-model="search" placeholder="请输入产品名称" @input="page = 1" />
        </div>
        <select v-model="typeFilter" @change="page = 1">
          <option value="">全部类型</option>
          <option value="sensor">传感器</option>
          <option value="actuator">执行器</option>
        </select>
        <button class="btn-search" @click="page = 1">搜索</button>
        <button class="btn-reset" @click="resetFilters">重置</button>
      </div>
      <button class="btn-primary" @click="openCreate">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        新增
      </button>
    </div>

    <!-- Product Grid -->
    <div v-if="loading" class="empty">加载中...</div>
    <div v-else class="card-grid">
      <div v-for="p in paged" :key="p.id" class="product-card">
        <div class="card-header">
          <div class="card-icon" :class="productIconKind(p)">
            <svg v-if="productIconKind(p) === 'climate'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 13.5V5.8a3 3 0 116 0v7.7a5 5 0 11-6 0z"/>
              <path d="M12 17.5v-6"/>
              <path d="M18.5 7.5c1.4 1.5 2.5 3.1 2.5 4.7a2.5 2.5 0 01-5 0c0-1.6 1.1-3.2 2.5-4.7z"/>
            </svg>
            <svg v-else-if="productIconKind(p) === 'light'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 18h6"/>
              <path d="M10 22h4"/>
              <path d="M8.6 14.8a6 6 0 116.8 0c-.9.7-1.4 1.6-1.4 2.7h-4c0-1.1-.5-2-1.4-2.7z"/>
              <path d="M12 2v1.5M4.9 5.1l1 1M19.1 5.1l-1 1M3 12h1.5M19.5 12H21"/>
            </svg>
            <svg v-else-if="productIconKind(p) === 'actuator'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 7h10"/>
              <path d="M4 17h10"/>
              <circle cx="17" cy="7" r="3"/>
              <circle cx="7" cy="17" r="3"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <rect x="5" y="5" width="14" height="14" rx="3"/>
              <path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3"/>
              <circle cx="12" cy="12" r="2"/>
            </svg>
          </div>
          <div class="card-title-area">
            <div class="card-name">{{ p.name }}</div>
            <div class="card-id mono">{{ p.id }}</div>
          </div>
          <span class="type-pill" :class="p.type">{{ typeLabel(p.type) }}</span>
        </div>
        <p v-if="p.description" class="card-desc">{{ p.description }}</p>
        <div class="card-meta">
          <div class="meta-row">
            <span class="meta-label">创建时间</span>
            <span class="meta-val">{{ formatDateTime(p.createdTime) }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">设备数量</span>
            <span class="meta-val"><strong>{{ p.deviceCount ?? 0 }}</strong> 台</span>
          </div>
        </div>
        <div class="card-actions">
          <button class="card-action" @click="router.push(`/products/${p.id}/model`)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
            物模型
          </button>
          <button class="card-action" @click="openEdit(p)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 013 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            编辑
          </button>
          <button class="card-action danger" @click="handleDelete(p.id)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
            删除
          </button>
        </div>
      </div>
    </div>

    <div v-if="!loading && filteredProducts.length === 0" class="empty">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
      <p>暂无产品数据</p>
    </div>

    <!-- Pagination -->
    <div v-if="filteredProducts.length > pageSize" class="pg-bar">
      <span class="pg-info">共 {{ filteredProducts.length }} 条</span>
      <div class="pg-btns">
        <button :disabled="page <= 1" @click="page--">&lsaquo;</button>
        <button v-for="pg in totalPages" :key="pg" :class="{ active: pg === page }" @click="page = pg">{{ pg }}</button>
        <button :disabled="page >= totalPages" @click="page++">&rsaquo;</button>
      </div>
    </div>

    <!-- Create Dialog -->
    <Transition name="fade">
      <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
        <div class="dialog">
          <h3>创建产品</h3>
          <div class="form-group">
            <label>产品名称</label>
            <input v-model="form.name" placeholder="如：温湿度传感器" />
          </div>
          <div class="form-group">
            <label>设备类型</label>
            <div class="segmented">
              <button :class="{ active: form.type === 'sensor' }" @click="form.type = 'sensor'">传感器</button>
              <button :class="{ active: form.type === 'actuator' }" @click="form.type = 'actuator'">执行器</button>
            </div>
          </div>
          <div class="form-group">
            <label>描述（可选）</label>
            <textarea v-model="form.description" placeholder="产品说明" rows="3" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button class="btn-primary" @click="submitCreate" :disabled="!form.name.trim()">确认创建</button>
          </div>
        </div>
      </div>
    </Transition>

    <!-- Edit Dialog -->
    <Transition name="fade">
      <div v-if="showEdit" class="overlay" @click.self="showEdit = false">
        <div class="dialog">
          <h3>编辑产品</h3>
          <div class="form-group">
            <label>产品名称</label>
            <input v-model="form.name" placeholder="如：温湿度传感器" />
          </div>
          <div class="form-group">
            <label>设备类型</label>
            <div class="segmented">
              <button :class="{ active: form.type === 'sensor' }" @click="form.type = 'sensor'">传感器</button>
              <button :class="{ active: form.type === 'actuator' }" @click="form.type = 'actuator'">执行器</button>
            </div>
          </div>
          <div class="form-group">
            <label>描述（可选）</label>
            <textarea v-model="form.description" placeholder="产品说明" rows="3" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showEdit = false">取消</button>
            <button class="btn-primary" @click="submitEdit" :disabled="!form.name.trim()">保存</button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: none; }
.mono { font-family: var(--mono); }

/* Toolbar */
.toolbar {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; gap: 12px; flex-wrap: wrap;
}
.filters { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 40px; width: 240px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.search-box:focus-within { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(47,107,255,0.12); }
.search-box svg { width: 16px; height: 16px; color: var(--text3); flex-shrink: 0; }
.search-box input {
  border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%;
}
.search-box input::placeholder { color: var(--text3); }
.filters select {
  height: 40px; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; background: var(--card); font: inherit; font-size: 14px;
  color: var(--text); outline: none; cursor: pointer; transition: border-color 0.15s;
}
.filters select:focus { border-color: var(--accent); }

.btn-search {
  height: 40px; padding: 0 18px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-search:hover { background: var(--accent-h); }
.btn-reset {
  height: 40px; padding: 0 16px; border: 1.5px solid var(--line); border-radius: 10px;
  background: #fff; color: var(--text2); font: inherit; font-size: 14px; font-weight: 500;
  cursor: pointer; transition: all 0.15s;
}
.btn-reset:hover { background: #f8fbff; border-color: var(--line-strong); color: var(--text); }

.btn-primary {
  display: flex; align-items: center; gap: 6px;
  height: 40px; padding: 0 18px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s, transform 0.1s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary:active { transform: scale(0.97); }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }
.btn-primary svg { width: 16px; height: 16px; }

/* Product Card Grid */
.card-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.product-card {
  background: var(--card);
  border-radius: 14px;
  padding: 22px;
  box-shadow: var(--shadow);
  display: flex;
  flex-direction: column;
  gap: 14px;
  transition: box-shadow 0.2s, transform 0.15s;
  border: 1px solid transparent;
}
.product-card:hover {
  box-shadow: var(--shadow-lg);
  border-color: rgba(0,122,255,0.08);
  transform: translateY(-2px);
}

.card-header {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}
.card-icon {
  width: 42px; height: 42px; border-radius: 11px;
  display: grid; place-items: center; flex-shrink: 0;
}
.card-icon svg { width: 22px; height: 22px; }
.card-icon.climate {
  background: linear-gradient(145deg, rgba(20,184,166,0.14), rgba(47,107,255,0.1));
  color: #0f9f8f;
}
.card-icon.light {
  background: linear-gradient(145deg, rgba(255,184,77,0.18), rgba(124,109,242,0.1));
  color: #d98200;
}
.card-icon.sensor { background: rgba(0,122,255,0.08); color: var(--accent); }
.card-icon.actuator { background: rgba(124,109,242,0.1); color: var(--purple); }

.card-title-area { flex: 1; min-width: 0; }
.card-name {
  font-size: 15px; font-weight: 700; color: var(--text);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.card-id {
  font-size: 12px; color: var(--text3); margin-top: 2px;
}

.type-pill {
  display: inline-flex; align-items: center;
  height: 24px; padding: 0 10px; border-radius: 6px;
  font-size: 11px; font-weight: 600;
  background: var(--accent-soft); color: var(--accent);
  white-space: nowrap; flex-shrink: 0;
}
.type-pill.actuator { background: rgba(124,109,242,0.1); color: var(--purple); }

.card-desc {
  font-size: 13px; color: var(--text2); line-height: 1.5;
  margin: 0; display: -webkit-box; -webkit-line-clamp: 2;
  -webkit-box-orient: vertical; overflow: hidden;
}

.card-meta {
  display: flex; flex-direction: column; gap: 8px;
  padding: 12px 0; border-top: 1px solid var(--line);
}
.meta-row {
  display: flex; justify-content: space-between; align-items: center;
  font-size: 13px;
}
.meta-label { color: var(--text3); font-weight: 500; }
.meta-val { color: var(--text2); }
.meta-val strong { color: var(--text); font-weight: 700; }

.card-actions {
  display: flex; align-items: center; gap: 4px;
  padding-top: 12px; border-top: 1px solid var(--line);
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

/* Overlay & Dialog (unchanged) */
.overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.3); backdrop-filter: blur(4px);
  display: grid; place-items: center; z-index: 50;
}
.dialog {
  background: var(--card); border-radius: 16px; padding: 28px; width: 400px;
  box-shadow: var(--shadow-lg);
}
.dialog h3 { font-size: 18px; font-weight: 700; margin-bottom: 20px; }
.form-group { margin-bottom: 16px; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 6px; }
.form-group input,
.form-group textarea {
  width: 100%; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s;
  box-sizing: border-box;
}
.form-group input { height: 40px; }
.form-group textarea {
  padding: 10px 12px; resize: vertical; min-height: 72px;
}
.form-group input:focus,
.form-group textarea:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(47,107,255,0.1); }

.segmented {
  display: flex; background: rgba(0,0,0,0.04); border-radius: 8px; padding: 2px;
}
.segmented button {
  flex: 1; height: 34px; border: none; border-radius: 6px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer;
  transition: all 0.15s;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 24px; }
.btn-ghost {
  height: 38px; padding: 0 16px; border: none; border-radius: 8px;
  background: rgba(0,0,0,0.04); color: var(--text2); font: inherit; font-size: 14px;
  font-weight: 500; cursor: pointer; transition: background 0.15s;
}
.btn-ghost:hover { background: rgba(0,0,0,0.08); }

.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* Responsive */
@media (max-width: 1100px) {
  .card-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 640px) {
  .card-grid { grid-template-columns: 1fr; }
  .filters { flex-direction: column; align-items: stretch; }
  .search-box { width: 100%; }
}
</style>
