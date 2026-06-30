<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'

const router = useRouter()
const search = ref('')

const products = ref([
  { id: 'P_TEMP_SENSOR', name: '温湿度传感器', category: '传感器', type: 'sensor', deviceCount: 12, model: '2属性 0服务 2事件', status: '已发布' },
  { id: 'P_SMART_LIGHT', name: '智能灯', category: '执行器', type: 'actuator', deviceCount: 6, model: '2属性 2服务 0事件', status: '已发布' },
  { id: 'P_SMOKE', name: '烟雾报警器', category: '安防设备', type: 'sensor', deviceCount: 3, model: '1属性 0服务 1事件', status: '草稿' },
])

const showCreate = ref(false)
const newProduct = ref({ name: '', type: 'sensor' })

function createProduct() {
  const id = 'P_' + newProduct.value.name.toUpperCase().replace(/\s/g, '_')
  products.value.push({
    id, name: newProduct.value.name, category: newProduct.value.type === 'sensor' ? '传感器' : '执行器',
    type: newProduct.value.type, deviceCount: 0, model: '0属性 0服务 0事件', status: '草稿',
  })
  showCreate.value = false
  newProduct.value = { name: '', type: 'sensor' }
}

async function deleteProduct(id) {
  try {
    await ElMessageBox.confirm('确定要删除该产品吗？关联的设备和物模型将被清除。', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  products.value = products.value.filter(p => p.id !== id)
  ElMessage.success('删除成功')
}

const filtered = ref([])
filtered.value = products

import { computed } from 'vue'
const filteredProducts = computed(() => {
  if (!search.value) return products.value
  return products.value.filter(p => p.name.includes(search.value) || p.id.includes(search.value))
})
</script>

<template>
  <div class="page">
    <!-- Toolbar -->
    <div class="toolbar">
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="search" placeholder="搜索产品名称或 ID" />
      </div>
      <button class="btn-primary" @click="showCreate = true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        创建产品
      </button>
    </div>

    <!-- Table -->
    <div class="table-card">
      <table class="apple-table">
        <thead>
          <tr>
            <th>产品 ID</th><th>产品名称</th><th>类型</th><th>设备数</th><th>物模型</th><th>状态</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in filteredProducts" :key="p.id">
            <td class="mono">{{ p.id }}</td>
            <td class="name-cell">{{ p.name }}</td>
            <td><span class="type-tag" :class="p.type">{{ p.type === 'sensor' ? '传感器' : '执行器' }}</span></td>
            <td>{{ p.deviceCount }}</td>
            <td class="model-cell">{{ p.model }}</td>
            <td><span class="status-tag" :class="p.status === '已发布' ? 'published' : 'draft'">{{ p.status }}</span></td>
            <td class="actions">
              <button class="link-btn" @click="router.push(`/products/${p.id}/model`)">物模型</button>
              <button class="link-btn danger" @click="deleteProduct(p.id)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="filteredProducts.length === 0" class="empty">暂无产品数据</div>
    </div>

    <!-- Create Dialog -->
    <Transition name="fade">
      <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
        <div class="dialog">
          <h3>创建产品</h3>
          <div class="form-group">
            <label>产品名称</label>
            <input v-model="newProduct.name" placeholder="如：温湿度传感器" />
          </div>
          <div class="form-group">
            <label>设备类型</label>
            <div class="segmented">
              <button :class="{ active: newProduct.type === 'sensor' }" @click="newProduct.type = 'sensor'">传感器</button>
              <button :class="{ active: newProduct.type === 'actuator' }" @click="newProduct.type = 'actuator'">执行器</button>
            </div>
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button class="btn-primary" @click="createProduct" :disabled="!newProduct.name.trim()">确认创建</button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

/* Toolbar */
.toolbar {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;
}
.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 40px; width: 280px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.search-box:focus-within { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.search-box svg { width: 16px; height: 16px; color: var(--text3); flex-shrink: 0; }
.search-box input {
  border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%;
}
.search-box input::placeholder { color: var(--text3); }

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

/* Table */
.table-card {
  background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden;
}
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th {
  text-align: left; padding: 12px 16px; font-size: 12px; font-weight: 600;
  color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}
.apple-table td {
  padding: 14px 16px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04);
}
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }
.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.name-cell { font-weight: 500; }
.model-cell { font-size: 13px; color: var(--text2); }

.type-tag {
  display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500;
}
.type-tag.sensor { background: rgba(52,199,89,0.1); color: var(--success); }
.type-tag.actuator { background: rgba(0,122,255,0.1); color: var(--accent); }

.status-tag {
  display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500;
}
.status-tag.published { background: rgba(52,199,89,0.1); color: var(--success); }
.status-tag.draft { background: rgba(0,0,0,0.05); color: var(--text2); }

.actions { display: flex; gap: 12px; }
.link-btn {
  background: none; border: none; color: var(--accent); font: inherit; font-size: 13px;
  cursor: pointer; padding: 0; font-weight: 500; transition: color 0.15s;
}
.link-btn:hover { color: var(--accent-h); }
.link-btn.danger { color: var(--danger); }
.link-btn.danger:hover { color: #d63028; }

.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }

/* Dialog */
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
.form-group input {
  width: 100%; height: 40px; padding: 0 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s;
}
.form-group input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }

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
</style>
