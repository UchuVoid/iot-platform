<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import {
  listAlertRules,
  createAlertRule,
  updateAlertRule,
  deleteAlertRule,
} from '@/api/alerts'
import { listProducts, getThingModel } from '@/api/products'

const loading = ref(true)
const rules = ref([])
const products = ref([])
const properties = ref([])

const showCreate = ref(false)
const submitting = ref(false)

const operators = [
  { value: '>', label: '大于 (>)' },
  { value: '>=', label: '大于等于 (>=)' },
  { value: '<', label: '小于 (<)' },
  { value: '<=', label: '小于等于 (<=)' },
  { value: '==', label: '等于 (==)' },
  { value: '!=', label: '不等于 (!=)' },
]

const emptyForm = () => ({
  productId: '',
  propertyIdentifier: '',
  operator: '>',
  threshold: '',
  alertContent: '',
  enabled: true,
})

const newRule = ref(emptyForm())

const productMap = computed(() => {
  const map = new Map()
  products.value.forEach(p => map.set(p.id, p.name))
  return map
})

function formatCondition(rule) {
  return `${rule.propertyIdentifier} ${rule.operator} ${rule.threshold}`
}

async function loadProducts() {
  products.value = (await listProducts()) || []
}

async function loadRules() {
  rules.value = (await listAlertRules()) || []
}

async function loadProperties(productId) {
  if (!productId) {
    properties.value = []
    return
  }
  try {
    const model = await getThingModel(productId)
    properties.value = model?.properties || []
  } catch {
    properties.value = []
  }
}

async function reload() {
  loading.value = true
  try {
    await Promise.all([loadProducts(), loadRules()])
  } finally {
    loading.value = false
  }
}

watch(
  () => newRule.value.productId,
  async (productId) => {
    newRule.value.propertyIdentifier = ''
    await loadProperties(productId)
  },
)

onMounted(reload)

async function submitCreate() {
  if (!newRule.value.productId || !newRule.value.propertyIdentifier || !newRule.value.threshold.trim() || !newRule.value.alertContent.trim()) {
    return
  }
  submitting.value = true
  try {
    await createAlertRule({ ...newRule.value })
    showCreate.value = false
    newRule.value = emptyForm()
    properties.value = []
    await loadRules()
    ElMessage.success('规则创建成功')
  } finally {
    submitting.value = false
  }
}

async function toggleRule(rule) {
  const enabled = !rule.enabled
  try {
    await updateAlertRule(rule.id, {
      productId: rule.productId,
      propertyIdentifier: rule.propertyIdentifier,
      operator: rule.operator,
      threshold: rule.threshold,
      alertContent: rule.alertContent,
      enabled,
    })
    rule.enabled = enabled
  } catch {
    /* error handled by interceptor */
  }
}

async function deleteRule(id) {
  try {
    await ElMessageBox.confirm('确定要删除该告警规则吗？', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  await deleteAlertRule(id)
  rules.value = rules.value.filter(r => r.id !== id)
  ElMessage.success('删除成功')
}

function openCreate() {
  newRule.value = emptyForm()
  if (products.value.length > 0) {
    newRule.value.productId = products.value[0].id
  }
  showCreate.value = true
}
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <p class="desc">设置告警触发条件，当设备遥测数据满足规则时自动生成告警记录。</p>
      <button class="btn-primary" @click="openCreate">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        新建规则
      </button>
    </div>

    <div v-if="loading" class="empty">加载中…</div>

    <div v-else class="rules-list">
      <div v-for="r in rules" :key="r.id" class="rule-card">
        <div class="rule-left">
          <div class="rule-name">{{ r.alertContent }}</div>
          <div class="rule-meta">
            <span class="meta-tag">{{ productMap.get(r.productId) || r.productId }}</span>
            <span class="rule-cond mono">{{ formatCondition(r) }}</span>
          </div>
        </div>
        <div class="rule-right">
          <span class="action-tag">生成告警</span>
          <button class="toggle" :class="{ on: r.enabled }" @click="toggleRule(r)">
            <span class="toggle-knob"></span>
          </button>
          <button class="del-btn" @click="deleteRule(r.id)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
          </button>
        </div>
      </div>
      <div v-if="rules.length === 0" class="empty">暂无告警规则</div>
    </div>

    <Transition name="fade">
      <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
        <div class="dialog">
          <h3>新建告警规则</h3>
          <div class="form-group">
            <label>关联产品</label>
            <select v-model="newRule.productId">
              <option value="" disabled>请选择产品</option>
              <option v-for="p in products" :key="p.id" :value="p.id">{{ p.name }}</option>
            </select>
          </div>
          <div class="form-group">
            <label>监测属性</label>
            <select v-model="newRule.propertyIdentifier" :disabled="!newRule.productId">
              <option value="" disabled>请选择属性</option>
              <option v-for="prop in properties" :key="prop.identifier" :value="prop.identifier">
                {{ prop.name }} ({{ prop.identifier }})
              </option>
            </select>
          </div>
          <div class="form-group">
            <label>比较运算符</label>
            <select v-model="newRule.operator">
              <option v-for="op in operators" :key="op.value" :value="op.value">{{ op.label }}</option>
            </select>
          </div>
          <div class="form-group">
            <label>阈值</label>
            <input v-model="newRule.threshold" placeholder="如：30" />
          </div>
          <div class="form-group">
            <label>告警内容</label>
            <input v-model="newRule.alertContent" placeholder="如：温度超过阈值" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button
              class="btn-primary"
              :disabled="submitting || !newRule.productId || !newRule.propertyIdentifier || !newRule.threshold.trim() || !newRule.alertContent.trim()"
              @click="submitCreate"
            >
              确认
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: none; }

.toolbar {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 24px; gap: 16px;
  background: var(--card); border-radius: 14px; padding: 18px 22px;
  box-shadow: var(--shadow);
}
.desc { font-size: 14px; color: var(--text2); max-width: 520px; line-height: 1.5; }

.btn-primary {
  display: flex; align-items: center; gap: 6px;
  height: 40px; padding: 0 20px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s, transform 0.1s;
  white-space: nowrap; flex-shrink: 0;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary:active { transform: scale(0.97); }
.btn-primary svg { width: 16px; height: 16px; }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }

/* Rule cards */
.rules-list { display: flex; flex-direction: column; gap: 12px; }
.rule-card {
  background: var(--card); border-radius: 14px; padding: 20px 24px;
  box-shadow: var(--shadow); display: flex; justify-content: space-between; align-items: center;
  transition: box-shadow 0.2s, transform 0.15s;
  border: 1px solid transparent;
}
.rule-card:hover {
  box-shadow: var(--shadow-lg);
  border-color: rgba(0,122,255,0.08);
}
.rule-left { flex: 1; min-width: 0; }
.rule-name {
  font-size: 15px; font-weight: 700; margin-bottom: 8px;
  display: flex; align-items: center; gap: 8px;
}
.rule-name::before {
  content: ''; width: 8px; height: 8px; border-radius: 50%;
  background: var(--success); flex-shrink: 0;
  box-shadow: 0 0 0 3px rgba(22,185,129,0.15);
}
.rule-card:has(.toggle:not(.on)) .rule-name::before {
  background: var(--text3);
  box-shadow: 0 0 0 3px rgba(0,0,0,0.06);
}
.rule-meta { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; padding-left: 16px; }
.meta-tag {
  padding: 3px 10px; border-radius: 7px; font-size: 12px; font-weight: 600;
  background: rgba(0,122,255,0.08); color: var(--accent);
}
.rule-cond {
  font-size: 12px; color: var(--text2);
  background: rgba(0,0,0,0.03); padding: 3px 10px; border-radius: 6px;
}
.mono { font-family: var(--mono); }

.rule-right { display: flex; align-items: center; gap: 14px; flex-shrink: 0; }
.action-tag {
  padding: 4px 12px; border-radius: 7px; font-size: 12px; font-weight: 600;
  background: rgba(255,159,10,0.08); color: var(--warn);
  display: flex; align-items: center; gap: 5px;
}
.action-tag::before {
  content: ''; width: 6px; height: 6px; border-radius: 50%;
  background: var(--warn);
}

/* Toggle switch */
.toggle {
  width: 44px; height: 26px; border-radius: 13px; border: none;
  background: rgba(0,0,0,0.12); cursor: pointer; position: relative;
  transition: background 0.25s; padding: 0;
}
.toggle.on { background: var(--success); }
.toggle-knob {
  position: absolute; top: 2px; left: 2px;
  width: 22px; height: 22px; border-radius: 50%;
  background: #fff; box-shadow: 0 1px 4px rgba(0,0,0,0.18);
  transition: transform 0.25s;
}
.toggle.on .toggle-knob { transform: translateX(18px); }

.del-btn {
  width: 34px; height: 34px; border: 1px solid transparent; background: transparent; cursor: pointer;
  color: var(--text3); border-radius: 8px; display: grid; place-items: center;
  transition: all 0.15s;
}
.del-btn:hover { background: rgba(255,59,48,0.06); color: var(--danger); border-color: rgba(255,59,48,0.12); }
.del-btn svg { width: 16px; height: 16px; }

/* Empty state */
.empty {
  text-align: center; padding: 60px 20px; color: var(--text3); font-size: 14px;
  background: var(--card); border-radius: 14px; box-shadow: var(--shadow);
}

/* Dialog overlay */
.overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.3); backdrop-filter: blur(6px);
  display: grid; place-items: center; z-index: 50;
}
.dialog {
  background: var(--card); border-radius: 18px; padding: 32px; width: 460px;
  box-shadow: var(--shadow-lg);
}
.dialog h3 {
  font-size: 18px; font-weight: 700; margin-bottom: 24px;
  padding-bottom: 16px; border-bottom: 1px solid var(--line);
}
.form-group { margin-bottom: 18px; }
.form-group label {
  display: block; font-size: 12px; font-weight: 700; color: var(--text2);
  margin-bottom: 7px; text-transform: uppercase; letter-spacing: 0.04em;
}
.form-group input, .form-group select {
  width: 100%; height: 42px; padding: 0 14px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 9px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s;
  background: #fafbfc;
}
.form-group input:focus, .form-group select:focus {
  border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1);
  background: #fff;
}
.form-group select:disabled { opacity: 0.5; cursor: not-allowed; }
.dialog-actions {
  display: flex; justify-content: flex-end; gap: 10px; margin-top: 28px;
  padding-top: 18px; border-top: 1px solid var(--line);
}
.btn-ghost {
  height: 40px; padding: 0 18px; border: 1px solid var(--line); border-radius: 9px;
  background: #fff; color: var(--text2); font: inherit; font-size: 14px;
  font-weight: 500; cursor: pointer; transition: all 0.15s;
}
.btn-ghost:hover { background: #f8f9fa; color: var(--text); border-color: var(--line-strong); }

.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
