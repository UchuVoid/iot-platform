<script setup>
import { ref } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'

const rules = ref([
  { id: 'R001', name: '高温告警', product: '温湿度传感器', condition: 'temperature > 30', action: '生成告警', status: true },
  { id: 'R002', name: '高湿告警', product: '温湿度传感器', condition: 'humidity >= 80', action: '生成告警', status: false },
  { id: 'R003', name: '设备离线检测', product: '智能灯', condition: 'status == offline', action: '生成告警', status: true },
])

const showCreate = ref(false)
const newRule = ref({ name: '', product: '温湿度传感器', condition: '', action: '生成告警' })

function createRule() {
  rules.value.push({ id: 'R' + String(rules.value.length + 1).padStart(3, '0'), ...newRule.value, status: true })
  showCreate.value = false
  newRule.value = { name: '', product: '温湿度传感器', condition: '', action: '生成告警' }
}

function toggleRule(rule) { rule.status = !rule.status }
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
  rules.value = rules.value.filter(r => r.id !== id)
  ElMessage.success('删除成功')
}
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <p class="desc">设置告警触发条件，当设备遥测数据满足规则时自动生成告警记录。</p>
      <button class="btn-primary" @click="showCreate = true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        新建规则
      </button>
    </div>

    <div class="rules-list">
      <div v-for="r in rules" :key="r.id" class="rule-card">
        <div class="rule-left">
          <div class="rule-name">{{ r.name }}</div>
          <div class="rule-meta">
            <span class="meta-tag">{{ r.product }}</span>
            <span class="rule-cond mono">{{ r.condition }}</span>
          </div>
        </div>
        <div class="rule-right">
          <span class="action-tag">{{ r.action }}</span>
          <!-- iOS Toggle -->
          <button class="toggle" :class="{ on: r.status }" @click="toggleRule(r)">
            <span class="toggle-knob"></span>
          </button>
          <button class="del-btn" @click="deleteRule(r.id)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
          </button>
        </div>
      </div>
    </div>

    <!-- Create Dialog -->
    <Transition name="fade">
      <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
        <div class="dialog">
          <h3>新建告警规则</h3>
          <div class="form-group">
            <label>规则名称</label>
            <input v-model="newRule.name" placeholder="如：高温告警" />
          </div>
          <div class="form-group">
            <label>关联产品</label>
            <select v-model="newRule.product">
              <option>温湿度传感器</option>
              <option>智能灯</option>
              <option>烟雾报警器</option>
            </select>
          </div>
          <div class="form-group">
            <label>触发条件</label>
            <input v-model="newRule.condition" placeholder="如：temperature > 30" />
          </div>
          <div class="dialog-actions">
            <button class="btn-ghost" @click="showCreate = false">取消</button>
            <button class="btn-primary" @click="createRule" :disabled="!newRule.name.trim() || !newRule.condition.trim()">确认</button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.page { max-width: 1000px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.desc { font-size: 14px; color: var(--text2); max-width: 480px; }

.btn-primary {
  display: flex; align-items: center; gap: 6px;
  height: 40px; padding: 0 18px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }
.btn-primary svg { width: 16px; height: 16px; }
.btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }

.rules-list { display: flex; flex-direction: column; gap: 10px; }
.rule-card {
  background: var(--card); border-radius: 12px; padding: 18px 20px;
  box-shadow: var(--shadow); display: flex; justify-content: space-between; align-items: center;
}
.rule-name { font-size: 15px; font-weight: 600; margin-bottom: 4px; }
.rule-meta { display: flex; gap: 8px; align-items: center; }
.meta-tag {
  padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500;
  background: rgba(0,122,255,0.1); color: var(--accent);
}
.rule-cond { font-size: 12px; color: var(--text2); }
.mono { font-family: var(--mono); }

.rule-right { display: flex; align-items: center; gap: 12px; }
.action-tag {
  padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500;
  background: rgba(255,159,10,0.1); color: var(--warn);
}

/* iOS Toggle */
.toggle {
  width: 44px; height: 26px; border-radius: 13px; border: none;
  background: rgba(0,0,0,0.12); cursor: pointer; position: relative;
  transition: background 0.25s; padding: 0;
}
.toggle.on { background: var(--success); }
.toggle-knob {
  position: absolute; top: 2px; left: 2px;
  width: 22px; height: 22px; border-radius: 50%;
  background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,0.15);
  transition: transform 0.25s;
}
.toggle.on .toggle-knob { transform: translateX(18px); }

.del-btn {
  width: 30px; height: 30px; border: none; background: transparent; cursor: pointer;
  color: var(--text3); border-radius: 6px; display: grid; place-items: center;
  transition: all 0.15s;
}
.del-btn:hover { background: rgba(255,59,48,0.08); color: var(--danger); }
.del-btn svg { width: 16px; height: 16px; }

/* Dialog */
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
  outline: none; transition: border-color 0.15s, box-shadow 0.15s;
  background: #fff;
}
.form-group input:focus, .form-group select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 24px; }
.btn-ghost {
  height: 38px; padding: 0 16px; border: none; border-radius: 8px;
  background: rgba(0,0,0,0.04); color: var(--text2); font: inherit; font-size: 14px;
  font-weight: 500; cursor: pointer;
}
.btn-ghost:hover { background: rgba(0,0,0,0.08); }

.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
