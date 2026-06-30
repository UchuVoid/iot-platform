<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const productId = route.params.id
const activeTab = ref('properties')

const properties = ref([
  { name: '温度', id: 'temperature', dataType: 'double', range: '-20~50', unit: '°C', rw: '只读' },
  { name: '湿度', id: 'humidity', dataType: 'int', range: '0~100', unit: '%', rw: '只读' },
])

const services = ref([
  { name: '设置亮度', id: 'setBrightness', input: 'brightness (int 0~100)', output: 'success (bool)' },
  { name: '设置开关', id: 'setSwitch', input: 'switch (bool)', output: 'success (bool)' },
])

const events = ref([
  { name: '高温告警', id: 'tempAlert', level: '严重', output: 'temperature, timestamp' },
  { name: '设备故障', id: 'deviceFault', level: '提醒', output: 'errorCode, timestamp' },
])
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2>{{ productId }}</h2>
        <p class="subtitle">物模型定义 — 属性、服务、事件</p>
      </div>
    </div>

    <!-- Segmented Control -->
    <div class="segmented">
      <button :class="{ active: activeTab === 'properties' }" @click="activeTab = 'properties'">属性定义</button>
      <button :class="{ active: activeTab === 'services' }" @click="activeTab = 'services'">服务定义</button>
      <button :class="{ active: activeTab === 'events' }" @click="activeTab = 'events'">事件定义</button>
    </div>

    <!-- Properties -->
    <div v-if="activeTab === 'properties'" class="table-card">
      <table class="apple-table">
        <thead><tr><th>名称</th><th>标识符</th><th>数据类型</th><th>取值范围</th><th>单位</th><th>读写</th></tr></thead>
        <tbody>
          <tr v-for="p in properties" :key="p.id">
            <td class="fw5">{{ p.name }}</td>
            <td class="mono">{{ p.id }}</td>
            <td><span class="type-badge">{{ p.dataType }}</span></td>
            <td class="mono">{{ p.range }}</td>
            <td>{{ p.unit }}</td>
            <td><span class="rw-tag" :class="p.rw === '读写' ? 'rw' : 'ro'">{{ p.rw }}</span></td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Services -->
    <div v-if="activeTab === 'services'" class="table-card">
      <table class="apple-table">
        <thead><tr><th>名称</th><th>标识符</th><th>输入参数</th><th>输出参数</th></tr></thead>
        <tbody>
          <tr v-for="s in services" :key="s.id">
            <td class="fw5">{{ s.name }}</td>
            <td class="mono">{{ s.id }}</td>
            <td class="mono sm">{{ s.input }}</td>
            <td class="mono sm">{{ s.output }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Events -->
    <div v-if="activeTab === 'events'" class="table-card">
      <table class="apple-table">
        <thead><tr><th>名称</th><th>标识符</th><th>级别</th><th>输出参数</th></tr></thead>
        <tbody>
          <tr v-for="e in events" :key="e.id">
            <td class="fw5">{{ e.name }}</td>
            <td class="mono">{{ e.id }}</td>
            <td><span class="level-tag" :class="e.level === '严重' ? 'critical' : 'info'">{{ e.level }}</span></td>
            <td class="mono sm">{{ e.output }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }
.page-header { margin-bottom: 20px; }
.page-header h2 { font-size: 22px; font-weight: 700; }
.subtitle { font-size: 14px; color: var(--text2); margin-top: 4px; }

.segmented {
  display: inline-flex; background: rgba(0,0,0,0.04); border-radius: 10px; padding: 3px; margin-bottom: 20px;
}
.segmented button {
  padding: 8px 20px; border: none; border-radius: 8px; font: inherit; font-size: 13px;
  font-weight: 500; background: transparent; color: var(--text2); cursor: pointer; transition: all 0.15s;
}
.segmented button.active { background: var(--card); color: var(--text); box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.table-card { background: var(--card); border-radius: 12px; box-shadow: var(--shadow); overflow: hidden; }
.apple-table { width: 100%; border-collapse: collapse; }
.apple-table th {
  text-align: left; padding: 12px 16px; font-size: 12px; font-weight: 600;
  color: var(--text2); text-transform: uppercase; letter-spacing: 0.03em;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}
.apple-table td { padding: 14px 16px; font-size: 14px; border-bottom: 1px solid rgba(0,0,0,0.04); }
.apple-table tr:last-child td { border-bottom: none; }
.apple-table tr:hover td { background: rgba(0,0,0,0.015); }

.fw5 { font-weight: 500; }
.mono { font-family: var(--mono); font-size: 13px; color: var(--text2); }
.mono.sm { font-size: 12px; }

.type-badge {
  display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px;
  font-family: var(--mono); background: rgba(175,82,222,0.1); color: var(--purple);
}
.rw-tag { display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.rw-tag.ro { background: rgba(0,0,0,0.04); color: var(--text2); }
.rw-tag.rw { background: rgba(0,122,255,0.1); color: var(--accent); }
.level-tag { display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.level-tag.critical { background: rgba(255,59,48,0.1); color: var(--danger); }
.level-tag.info { background: rgba(255,159,10,0.1); color: var(--warn); }
</style>
