<script setup>
import { ref } from 'vue'

const selectedDevice = ref('DVC_TEMP_001')

const shadow = ref({
  version: 3,
  reported: { temperature: 24.2, humidity: 59.1, mode: 'auto' },
  desired: { mode: 'eco', threshold: 30 },
  delta: { mode: 'eco' },
})

const updateLogs = ref([
  { version: 3, device: 'DVC_TEMP_001', type: 'reported', field: 'temperature', source: '设备上报', time: '2026-06-30 14:30:12' },
  { version: 3, device: 'DVC_TEMP_001', type: 'desired', field: 'mode', source: '平台下发', time: '2026-06-30 14:28:05' },
  { version: 2, device: 'DVC_TEMP_001', type: 'reported', field: 'humidity', source: '设备上报', time: '2026-06-30 13:15:44' },
])

const flowSteps = [
  { step: 1, title: '前端修改 desired', desc: '如 threshold = 30' },
  { step: 2, title: '后端生成 delta', desc: '保存到 device_shadow' },
  { step: 3, title: 'MQTT 下发命令', desc: 'publish 到 /command topic' },
  { step: 4, title: '设备响应更新', desc: 'delta cleared, version +1' },
]
</script>

<template>
  <div class="page">
    <!-- Summary -->
    <div class="stats-row">
      <div class="stat-card"><span class="stat-val">v{{ shadow.version }}</span><span class="stat-label">影子版本</span></div>
      <div class="stat-card"><span class="stat-val">{{ Object.keys(shadow.reported).length }}</span><span class="stat-label">reported 属性</span></div>
      <div class="stat-card"><span class="stat-val">{{ Object.keys(shadow.desired).length }}</span><span class="stat-label">desired 属性</span></div>
      <div class="stat-card c-amber"><span class="stat-val">{{ Object.keys(shadow.delta).length }}</span><span class="stat-label">待同步 delta</span></div>
    </div>

    <div class="shadow-layout">
      <!-- Left: Flow -->
      <div class="flow-panel">
        <h3>影子同步流程</h3>
        <div class="flow-steps">
          <div v-for="s in flowSteps" :key="s.step" class="flow-step">
            <div class="step-num">{{ s.step }}</div>
            <div class="step-content">
              <div class="step-title">{{ s.title }}</div>
              <div class="step-desc">{{ s.desc }}</div>
            </div>
          </div>
        </div>

        <div class="device-info">
          <div class="info-row"><span class="label">所属产品</span><span>温湿度传感器</span></div>
          <div class="info-row"><span class="label">在线状态</span><span class="online-dot">在线</span></div>
          <div class="info-row"><span class="label">最后上报</span><span>2026-06-30 14:30:12</span></div>
        </div>
      </div>

      <!-- Right: JSON -->
      <div class="json-panel">
        <div class="json-grid">
          <div class="json-box">
            <div class="json-header">reported</div>
            <pre class="json-code">{{ JSON.stringify(shadow.reported, null, 2) }}</pre>
          </div>
          <div class="json-box tint-blue">
            <div class="json-header">desired</div>
            <pre class="json-code">{{ JSON.stringify(shadow.desired, null, 2) }}</pre>
          </div>
          <div class="json-box tint-amber">
            <div class="json-header">delta</div>
            <pre class="json-code">{{ JSON.stringify(shadow.delta, null, 2) }}</pre>
          </div>
        </div>
      </div>
    </div>

    <!-- Update Log -->
    <div class="section-title">影子更新记录</div>
    <div class="table-card">
      <table class="apple-table">
        <thead><tr><th>版本</th><th>设备</th><th>类型</th><th>变更字段</th><th>来源</th><th>时间</th></tr></thead>
        <tbody>
          <tr v-for="(l, i) in updateLogs" :key="i">
            <td class="mono">v{{ l.version }}</td>
            <td class="mono">{{ l.device }}</td>
            <td><span class="type-tag" :class="l.type">{{ l.type }}</span></td>
            <td class="mono">{{ l.field }}</td>
            <td>{{ l.source }}</td>
            <td class="time">{{ l.time }}</td>
          </tr>
        </tbody>
      </table>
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

.shadow-layout { display: flex; gap: 16px; margin-bottom: 24px; }

.flow-panel {
  width: 320px; flex-shrink: 0;
  background: var(--card); border-radius: 12px; padding: 24px; box-shadow: var(--shadow);
}
.flow-panel h3 { font-size: 16px; font-weight: 600; margin-bottom: 16px; }

.flow-steps { margin-bottom: 20px; }
.flow-step {
  display: flex; gap: 12px; align-items: flex-start; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}
.flow-step:last-child { border-bottom: none; }
.step-num {
  width: 28px; height: 28px; border-radius: 50%; flex-shrink: 0;
  background: var(--accent); color: #fff;
  display: grid; place-items: center; font-size: 13px; font-weight: 600;
}
.step-title { font-size: 14px; font-weight: 500; }
.step-desc { font-size: 12px; color: var(--text2); margin-top: 2px; }

.device-info { border-top: 1px solid rgba(0,0,0,0.06); padding-top: 16px; }
.info-row {
  display: flex; justify-content: space-between; padding: 8px 0;
  font-size: 13px; border-bottom: 1px solid rgba(0,0,0,0.04);
}
.info-row:last-child { border-bottom: none; }
.info-row .label { color: var(--text2); }
.online-dot { color: var(--success); font-weight: 500; }

.json-panel { flex: 1; }
.json-grid { display: flex; flex-direction: column; gap: 12px; }
.json-box {
  background: var(--card); border-radius: 12px; padding: 16px 20px;
  box-shadow: var(--shadow);
}
.json-box.tint-blue { background: rgba(0,122,255,0.03); }
.json-box.tint-amber { background: rgba(255,159,10,0.03); }
.json-header {
  font-size: 12px; font-weight: 600; text-transform: uppercase;
  letter-spacing: 0.04em; color: var(--text2); margin-bottom: 8px;
}
.json-code {
  font-family: var(--mono); font-size: 13px; line-height: 1.6;
  color: var(--text); background: rgba(0,0,0,0.02); border-radius: 8px;
  padding: 12px; margin: 0; overflow-x: auto;
}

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
.time { font-size: 13px; color: var(--text2); white-space: nowrap; }
.type-tag { display: inline-block; padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.type-tag.reported { background: rgba(52,199,89,0.1); color: var(--success); }
.type-tag.desired { background: rgba(0,122,255,0.1); color: var(--accent); }
</style>
