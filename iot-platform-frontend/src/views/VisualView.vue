<script setup>
import { ref } from 'vue'

const nodes = ref([
  { id: 'node-1', label: 'MQTT Broker', type: 'broker', x: 400, y: 60 },
  { id: 'node-2', label: 'P_TEMP_SENSOR', type: 'product', x: 160, y: 200 },
  { id: 'node-3', label: 'P_SMART_LIGHT', type: 'product', x: 640, y: 200 },
  { id: 'node-4', label: 'DVC_TEMP_001', type: 'device', x: 80, y: 360 },
  { id: 'node-5', label: 'DVC_TEMP_002', type: 'device', x: 260, y: 360 },
  { id: 'node-6', label: 'DVC_LIGHT_001', type: 'device', x: 540, y: 360 },
  { id: 'node-7', label: 'DVC_LIGHT_002', type: 'device', x: 720, y: 360 },
])

const edges = [
  { from: 'node-1', to: 'node-2' },
  { from: 'node-1', to: 'node-3' },
  { from: 'node-2', to: 'node-4' },
  { from: 'node-2', to: 'node-5' },
  { from: 'node-3', to: 'node-6' },
  { from: 'node-3', to: 'node-7' },
]

const selected = ref(null)

function nodeColor(type) {
  return { broker: '#007AFF', product: '#8B5CF6', device: '#10B981' }[type] || '#999'
}
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <p class="desc">设备拓扑可视化 — MQTT Broker、产品与设备的连接关系。</p>
    </div>

    <div class="canvas-card">
      <svg viewBox="0 0 880 440" class="topo-svg">
        <!-- Edges -->
        <line v-for="(e, i) in edges" :key="i"
          :x1="nodes.find(n => n.id === e.from)?.x" :y1="nodes.find(n => n.id === e.from)?.y"
          :x2="nodes.find(n => n.id === e.to)?.x" :y2="nodes.find(n => n.id === e.to)?.y"
          stroke="rgba(0,0,0,0.12)" stroke-width="2" />
        <!-- Nodes -->
        <g v-for="n in nodes" :key="n.id" :transform="`translate(${n.x}, ${n.y})`"
          class="node" :class="{ selected: selected === n.id }" @click="selected = n.id">
          <circle r="24" :fill="nodeColor(n.type)" opacity="0.12" />
          <circle r="18" :fill="nodeColor(n.type)" />
          <text y="36" text-anchor="middle" class="node-label">{{ n.label }}</text>
        </g>
      </svg>
    </div>

    <div class="legend">
      <span class="legend-item"><i class="dot" style="background:#007AFF"></i>MQTT Broker</span>
      <span class="legend-item"><i class="dot" style="background:#8B5CF6"></i>产品</span>
      <span class="legend-item"><i class="dot" style="background:#10B981"></i>设备</span>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1000px; }
.toolbar { margin-bottom: 16px; }
.desc { font-size: 14px; color: var(--text2); }
.canvas-card {
  background: var(--card); border-radius: 14px; padding: 24px;
  box-shadow: var(--shadow); margin-bottom: 16px;
}
.topo-svg { width: 100%; height: auto; }
.node { cursor: pointer; }
.node-label { font-size: 11px; fill: var(--text2); font-family: var(--mono); }
.node.selected circle:first-of-type { r: 28; opacity: 0.2; }
.legend { display: flex; gap: 20px; }
.legend-item { display: flex; align-items: center; gap: 6px; font-size: 13px; color: var(--text2); }
.dot { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
</style>
