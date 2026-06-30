<script setup>
import { ref } from 'vue'

const commands = ref([
  { id: 'CMD_14300012', device: 'DVC_LIGHT_001', service: 'setBrightness', params: '{ "switch": true, "brightness": 80 }', status: 'success', requestTime: '2026-06-30 14:30:12', response: 'mode updated' },
  { id: 'CMD_14300011', device: 'DVC_LIGHT_001', service: 'setSwitch', params: '{ "switch": true }', status: 'success', requestTime: '2026-06-30 14:28:05', response: 'switch on' },
  { id: 'CMD_14300010', device: 'DVC_LIGHT_002', service: 'setBrightness', params: '{ "brightness": 60 }', status: 'pending', requestTime: '2026-06-30 14:25:33', response: '—' },
  { id: 'CMD_14300009', device: 'DVC_LIGHT_002', service: 'setSwitch', params: '{ "switch": false }', status: 'failed', requestTime: '2026-06-30 13:50:21', response: 'device offline' },
])

const dispatchForm = ref({ device: 'DVC_LIGHT_001', service: 'setBrightness', params: '{ "switch": true, "brightness": 80 }' })

const statusMap = { success: '成功', pending: '等待中', failed: '失败' }
const pipeline = ['已创建', '已发布', '等待响应', '完成']
</script>

<template>
  <div class="page">
    <div class="top-row">
      <!-- Dispatch Form -->
      <div class="dispatch-card">
        <h3>下发命令</h3>
        <div class="form-group">
          <label>目标设备</label>
          <select v-model="dispatchForm.device">
            <option>DVC_LIGHT_001</option>
            <option>DVC_LIGHT_002</option>
          </select>
        </div>
        <div class="form-group">
          <label>服务标识</label>
          <select v-model="dispatchForm.service">
            <option>setBrightness</option>
            <option>setSwitch</option>
          </select>
        </div>
        <div class="form-group">
          <label>参数 JSON</label>
          <textarea v-model="dispatchForm.params" rows="3"></textarea>
        </div>
        <button class="btn-primary">发布到 MQTT Topic</button>
      </div>

      <!-- Pipeline -->
      <div class="pipeline-card">
        <h3>命令流转</h3>
        <div class="pipeline">
          <div v-for="(step, i) in pipeline" :key="step" class="step">
            <div class="step-circle">{{ i + 1 }}</div>
            <div class="step-label">{{ step }}</div>
          </div>
          <div class="pipeline-line"></div>
        </div>
        <div class="pipeline-desc">
          <p><strong>已创建</strong> — 生成 commandId，写入 command_log</p>
          <p><strong>已发布</strong> — 向设备 command topic 发布 JSON</p>
          <p><strong>等待响应</strong> — 设备通过 reply topic 返回结果</p>
          <p><strong>完成</strong> — 更新状态，推送 WebSocket</p>
        </div>
      </div>
    </div>

    <!-- Log Table -->
    <div class="section-title">命令记录</div>
    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>命令 ID</th><th>设备</th><th>服务</th><th>参数</th><th>状态</th><th>请求时间</th><th>响应结果</th></tr></thead>
        <tbody>
          <tr v-for="c in commands" :key="c.id">
            <td class="mono">{{ c.id }}</td>
            <td class="mono">{{ c.device }}</td>
            <td class="mono">{{ c.service }}</td>
            <td class="params-cell">{{ c.params }}</td>
            <td><span class="status-tag" :class="c.status">{{ statusMap[c.status] }}</span></td>
            <td class="time">{{ c.requestTime }}</td>
            <td class="resp">{{ c.response }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.top-row { display: flex; gap: 16px; margin-bottom: 24px; }

.dispatch-card, .pipeline-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 24px;
  box-shadow: var(--shadow);
}
.dispatch-card h3, .pipeline-card h3 { font-size: 16px; font-weight: 600; margin-bottom: 16px; }

.form-group { margin-bottom: 14px; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text2); margin-bottom: 4px; }
.form-group select, .form-group textarea {
  width: 100%; padding: 8px 12px; border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 8px; font: inherit; font-size: 14px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s; background: #fff;
}
.form-group textarea { font-family: var(--mono); font-size: 13px; resize: vertical; }
.form-group select:focus, .form-group textarea:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }

.btn-primary {
  width: 100%; height: 40px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }

/* Pipeline */
.pipeline {
  display: flex; justify-content: space-between; align-items: flex-start;
  position: relative; padding: 0 10px; margin-bottom: 20px;
}
.pipeline-line {
  position: absolute; top: 16px; left: 30px; right: 30px; height: 2px;
  background: rgba(0,122,255,0.2); z-index: 0;
}
.step { display: flex; flex-direction: column; align-items: center; gap: 6px; position: relative; z-index: 1; }
.step-circle {
  width: 32px; height: 32px; border-radius: 50%;
  background: var(--accent); color: #fff;
  display: grid; place-items: center; font-size: 13px; font-weight: 600;
}
.step-label { font-size: 12px; color: var(--text2); white-space: nowrap; }
.pipeline-desc p { font-size: 13px; color: var(--text2); margin-bottom: 6px; }
.pipeline-desc strong { color: var(--text); }

.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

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
.params-cell { font-family: var(--mono); font-size: 12px; color: var(--text2); max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }
.resp { font-size: 13px; }

.status-tag { display: inline-block; padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.status-tag.success { background: rgba(52,199,89,0.1); color: var(--success); }
.status-tag.pending { background: rgba(255,159,10,0.1); color: var(--warn); }
.status-tag.failed { background: rgba(255,59,48,0.1); color: var(--danger); }
</style>
