<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const deviceId = route.params.id
const activeTab = ref('info')

const device = ref({
  id: deviceId, name: '教学楼-温湿度-01', product: '温湿度传感器', productId: 'P_TEMP_SENSOR',
  status: 'online', secret: 'temp-secret-001', activatedAt: '2026-06-28 09:00:00',
  shadowVersion: 3,
})

const telemetry = ref({ '空气温度': { value: 24.0, unit: '°C', max: 50 }, '空气湿度': { value: 59.1, unit: '%', max: 100 } })
</script>

<template>
  <div class="page">
    <button class="back-btn" @click="router.push('/devices')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"/></svg>
      返回设备列表
    </button>

    <div class="detail-layout">
      <!-- Left: Info Panel -->
      <div class="info-panel">
        <div class="info-header">
          <h2>{{ device.name }}</h2>
          <span class="status-tag" :class="device.status">{{ device.status === 'online' ? '在线' : '离线' }}</span>
        </div>
        <div class="info-list">
          <div class="info-row"><span class="label">设备编号</span><span class="val mono">{{ device.id }}</span></div>
          <div class="info-row"><span class="label">所属产品</span><span class="val">{{ device.product }}</span></div>
          <div class="info-row"><span class="label">影子版本</span><span class="val mono">v{{ device.shadowVersion }}</span></div>
          <div class="info-row"><span class="label">激活时间</span><span class="val">{{ device.activatedAt || '—' }}</span></div>
        </div>
        <div class="info-actions">
          <button class="btn-outline" @click="activeTab = 'info'">编辑设备</button>
          <button class="btn-primary" @click="router.push('/logs/commands')">下发命令</button>
        </div>
      </div>

      <!-- Right: Gauges + Tabs -->
      <div class="main-panel">
        <!-- Gauges -->
        <div class="gauges-row">
          <div v-for="(t, key) in telemetry" :key="key" class="gauge-card">
            <div class="gauge-ring">
              <svg viewBox="0 0 100 100">
                <circle cx="50" cy="50" r="42" fill="none" stroke="rgba(0,0,0,0.06)" stroke-width="8"/>
                <circle cx="50" cy="50" r="42" fill="none" stroke="var(--accent)" stroke-width="8"
                  :stroke-dasharray="`${(t.value / t.max) * 264} 264`"
                  stroke-linecap="round" transform="rotate(-90 50 50)"/>
              </svg>
              <div class="gauge-center">
                <span class="gauge-val">{{ t.value }}</span>
                <span class="gauge-unit">{{ t.unit }}</span>
              </div>
            </div>
            <div class="gauge-label">{{ key }}</div>
          </div>
        </div>

        <!-- Tabs -->
        <div class="segmented">
          <button :class="{ active: activeTab === 'info' }" @click="activeTab = 'info'">基本信息</button>
          <button :class="{ active: activeTab === 'running' }" @click="activeTab = 'running'">运行状态</button>
          <button :class="{ active: activeTab === 'events' }" @click="activeTab = 'events'">事件日志</button>
        </div>

        <div class="tab-content">
          <div v-if="activeTab === 'info'" class="info-block">
            <p>设备模式：在线模式</p>
            <p>数据格式：JSON</p>
            <p>协议：MQTT 3.1.1</p>
          </div>
          <div v-if="activeTab === 'running'" class="info-block">
            <p>OTA 升级：已是最新版本</p>
            <p>固件版本：v1.0.2</p>
          </div>
          <div v-if="activeTab === 'events'" class="info-block">
            <p class="muted">暂无事件记录</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.back-btn {
  display: inline-flex; align-items: center; gap: 4px;
  border: none; background: none; color: var(--accent); font: inherit; font-size: 14px;
  font-weight: 500; cursor: pointer; padding: 0; margin-bottom: 16px;
}
.back-btn svg { width: 16px; height: 16px; }
.back-btn:hover { color: var(--accent-h); }

.detail-layout { display: flex; gap: 20px; }

.info-panel {
  width: 280px; flex-shrink: 0;
  background: var(--card); border-radius: 12px; padding: 24px; box-shadow: var(--shadow);
}
.info-header { margin-bottom: 20px; }
.info-header h2 { font-size: 18px; font-weight: 700; margin-bottom: 8px; }
.status-tag {
  display: inline-block; padding: 3px 10px; border-radius: 6px; font-size: 12px; font-weight: 500;
}
.status-tag.online { background: rgba(52,199,89,0.1); color: var(--success); }
.status-tag.offline { background: rgba(0,0,0,0.05); color: var(--text2); }

.info-list { margin-bottom: 20px; }
.info-row {
  display: flex; justify-content: space-between; padding: 10px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04); font-size: 13px;
}
.info-row:last-child { border-bottom: none; }
.info-row .label { color: var(--text2); }
.info-row .val { font-weight: 500; }
.mono { font-family: var(--mono); font-size: 12px; }

.info-actions { display: flex; gap: 8px; }
.btn-outline {
  flex: 1; height: 36px; border: 1.5px solid rgba(0,0,0,0.12); border-radius: 8px;
  background: transparent; color: var(--text); font: inherit; font-size: 13px; font-weight: 500;
  cursor: pointer; transition: all 0.15s;
}
.btn-outline:hover { border-color: var(--accent); color: var(--accent); }
.btn-primary {
  flex: 1; height: 36px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font: inherit; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-h); }

.main-panel { flex: 1; min-width: 0; }

.gauges-row { display: flex; gap: 14px; margin-bottom: 20px; }
.gauge-card {
  flex: 1; background: var(--card); border-radius: 12px; padding: 20px;
  box-shadow: var(--shadow); text-align: center;
}
.gauge-ring { position: relative; width: 100px; height: 100px; margin: 0 auto 10px; }
.gauge-ring svg { width: 100%; height: 100%; }
.gauge-center {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
}
.gauge-val { font-size: 22px; font-weight: 700; }
.gauge-unit { font-size: 12px; color: var(--text2); }
.gauge-label { font-size: 13px; color: var(--text2); }

.segmented {
  display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 10px; padding: 3px; margin-bottom: 16px;
}
.segmented button {
  padding: 8px 18px; border: none; border-radius: 8px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.tab-content {
  background: var(--card); border-radius: 12px; padding: 20px; box-shadow: var(--shadow);
}
.info-block p { font-size: 14px; color: var(--text); margin-bottom: 8px; }
.muted { color: var(--text3) !important; }
</style>
