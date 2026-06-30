<script setup>
import { ref } from 'vue'

const connectionConfig = {
  broker: 'localhost',
  port: 1883,
  clientId: 'DVC_TEMP_001',
  username: 'DVC_TEMP_001',
  password: 'temp-secret-001',
}

const telemetryTopic = 'iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry'
const telemetryPayload = '{\n  "temperature": 31.5,\n  "humidity": 66\n}'

const commandTopic = 'iot/P_TEMP_SENSOR/DVC_TEMP_001/command'
const responseTopic = 'iot/P_TEMP_SENSOR/DVC_TEMP_001/command/reply'
const responsePayload = '{\n  "commandId": "CMD_14300012",\n  "success": true,\n  "message": "mode updated",\n  "timestamp": "2026-06-30T14:30:12"\n}'

const flowSteps = [
  { step: 1, title: '设备 CONNECT', desc: '使用 deviceId + secret 认证连接' },
  { step: 2, title: '发布遥测数据', desc: '后端校验物模型字段类型和范围' },
  { step: 3, title: '写入数据库', desc: 'telemetry_latest / telemetry_record + 更新影子 reported' },
  { step: 4, title: '触发告警 + 推送', desc: '判断告警规则，WebSocket 推送前端' },
]

function copyText(text) {
  navigator.clipboard.writeText(text)
}
</script>

<template>
  <div class="page">
    <p class="page-desc">使用 MQTT.fx 或任意 MQTT 客户端连接 Broker，模拟设备上报数据。</p>

    <div class="section-grid">
      <!-- Connection Config -->
      <div class="doc-card">
        <h3>MQTT.fx 连接配置</h3>
        <div class="config-list">
          <div class="config-row" v-for="(val, key) in connectionConfig" :key="key">
            <span class="config-label">{{ key === 'broker' ? 'Broker Host' : key === 'port' ? 'Port' : key === 'clientId' ? 'Client ID' : key === 'username' ? 'Username' : 'Password' }}</span>
            <span class="config-val mono">{{ val }}</span>
          </div>
        </div>
      </div>

      <!-- Flow Steps -->
      <div class="doc-card">
        <h3>接入流程</h3>
        <div class="flow-steps">
          <div v-for="s in flowSteps" :key="s.step" class="flow-step">
            <div class="step-num">{{ s.step }}</div>
            <div>
              <div class="step-title">{{ s.title }}</div>
              <div class="step-desc">{{ s.desc }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Telemetry -->
    <div class="section-title">遥测上报</div>
    <div class="code-card">
      <div class="code-header">
        <span class="code-label">Topic</span>
        <button class="copy-btn" @click="copyText(telemetryTopic)">复制</button>
      </div>
      <pre class="code-block">{{ telemetryTopic }}</pre>
      <div class="code-header" style="margin-top:12px">
        <span class="code-label">Payload (JSON)</span>
        <button class="copy-btn" @click="copyText(telemetryPayload)">复制</button>
      </div>
      <pre class="code-block">{{ telemetryPayload }}</pre>
    </div>

    <!-- Command -->
    <div class="section-title">命令下发</div>
    <div class="code-card">
      <div class="code-header">
        <span class="code-label">Command Topic（设备订阅）</span>
        <button class="copy-btn" @click="copyText(commandTopic)">复制</button>
      </div>
      <pre class="code-block">{{ commandTopic }}</pre>
      <div class="code-header" style="margin-top:12px">
        <span class="code-label">Response Topic（设备发布）</span>
        <button class="copy-btn" @click="copyText(responseTopic)">复制</button>
      </div>
      <pre class="code-block">{{ responseTopic }}</pre>
      <div class="code-header" style="margin-top:12px">
        <span class="code-label">Response Payload</span>
        <button class="copy-btn" @click="copyText(responsePayload)">复制</button>
      </div>
      <pre class="code-block">{{ responsePayload }}</pre>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1000px; }
.page-desc { font-size: 14px; color: var(--text2); margin-bottom: 20px; }

.section-grid { display: flex; gap: 16px; margin-bottom: 24px; }
.doc-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 24px;
  box-shadow: var(--shadow);
}
.doc-card h3 { font-size: 16px; font-weight: 600; margin-bottom: 16px; }

.config-list { }
.config-row {
  display: flex; justify-content: space-between; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04); font-size: 14px;
}
.config-row:last-child { border-bottom: none; }
.config-label { color: var(--text2); }
.mono { font-family: var(--mono); font-size: 13px; }

.flow-steps { }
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

.section-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }

.code-card {
  background: var(--card); border-radius: 12px; padding: 20px; box-shadow: var(--shadow);
  margin-bottom: 20px;
}
.code-header { display: flex; justify-content: space-between; align-items: center; }
.code-label { font-size: 12px; font-weight: 600; color: var(--text2); text-transform: uppercase; letter-spacing: 0.04em; }
.copy-btn {
  padding: 4px 10px; border: 1px solid rgba(0,0,0,0.1); border-radius: 6px;
  background: transparent; color: var(--text2); font: inherit; font-size: 12px;
  cursor: pointer; transition: all 0.15s;
}
.copy-btn:hover { background: rgba(0,0,0,0.04); color: var(--text); }

.code-block {
  font-family: var(--mono); font-size: 13px; line-height: 1.6;
  color: var(--text); background: rgba(0,0,0,0.02); border-radius: 8px;
  padding: 12px; margin: 8px 0 0; overflow-x: auto;
}
</style>
