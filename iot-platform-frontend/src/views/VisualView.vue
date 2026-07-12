<script setup>
import { ref, computed, onMounted } from 'vue'
import { listDevices } from '@/api/devices'
import { listProducts } from '@/api/products'
import { getDashboardSummary } from '@/api/dashboard'

const devices = ref([])
const products = ref([])
const summary = ref({ deviceTotal: 0, onlineDeviceCount: 0, productTotal: 0 })

const nodes = computed(() => {
  const list = [{ id: 'broker', label: 'MQTT Broker', type: 'broker', x: 600, y: 60 }]
  products.value.forEach((p, i) => {
    list.push({
      id: p.id,
      label: p.id,
      type: 'product',
      x: 300 + i * 300,
      y: 200,
    })
  })
  const byProduct = new Map()
  devices.value.forEach((d) => {
    if (!byProduct.has(d.productId)) byProduct.set(d.productId, [])
    byProduct.get(d.productId).push(d)
  })
  products.value.forEach((p, pi) => {
    const devs = byProduct.get(p.id) || []
    devs.forEach((d, di) => {
      list.push({
        id: d.deviceId,
        label: d.deviceId,
        type: 'device',
        x: 180 + pi * 300 + (di % 2) * 120,
        y: 370 + Math.floor(di / 2) * 80,
        status: d.status,
      })
    })
  })
  return list
})

const edges = computed(() => {
  const list = []
  products.value.forEach((p) => {
    list.push({ from: 'broker', to: p.id })
    devices.value.filter((d) => d.productId === p.id).forEach((d) => {
      list.push({ from: p.id, to: d.deviceId })
    })
  })
  return list
})

const selected = ref(null)

function nodeColor(type) {
  return { broker: '#007AFF', product: '#8B5CF6', device: '#10B981' }[type] || '#999'
}

function nodePos(id) {
  return nodes.value.find((n) => n.id === id)
}

onMounted(async () => {
  try {
    const [devs, prods, sum] = await Promise.all([
      listDevices(),
      listProducts(),
      getDashboardSummary(),
    ])
    devices.value = devs || []
    products.value = prods || []
    if (sum) summary.value = sum
  } catch {
    devices.value = []
    products.value = []
  }
})
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <p class="desc">设备拓扑 — 基于后端产品与设备数据动态生成。</p>
      <div class="stats">
        <span>设备 {{ summary.deviceTotal }}</span>
        <span>在线 {{ summary.onlineDeviceCount }}</span>
        <span>产品 {{ summary.productTotal }}</span>
      </div>
    </div>

    <div class="canvas-card">
      <svg viewBox="0 0 1200 520" class="topo-svg" preserveAspectRatio="xMidYMid meet">
        <line
          v-for="(e, i) in edges"
          :key="i"
          :x1="nodePos(e.from)?.x"
          :y1="nodePos(e.from)?.y"
          :x2="nodePos(e.to)?.x"
          :y2="nodePos(e.to)?.y"
          stroke="rgba(0,0,0,0.12)"
          stroke-width="2"
        />
        <g
          v-for="n in nodes"
          :key="n.id"
          :transform="`translate(${n.x}, ${n.y})`"
          class="node"
          :class="{ selected: selected === n.id }"
          @click="selected = n.id"
        >
          <circle r="24" :fill="nodeColor(n.type)" opacity="0.12" />
          <circle r="18" :fill="nodeColor(n.type)" />
          <text y="36" text-anchor="middle" class="node-label">{{ n.label }}</text>
        </g>
      </svg>
      <div v-if="!nodes.length" class="empty">暂无拓扑数据</div>
    </div>

    <div class="legend">
      <span class="legend-item"><i class="dot" style="background:#007AFF"></i>MQTT Broker</span>
      <span class="legend-item"><i class="dot" style="background:#8B5CF6"></i>产品</span>
      <span class="legend-item"><i class="dot" style="background:#10B981"></i>设备</span>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: none; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; flex-wrap: wrap; gap: 8px; }
.desc { font-size: 14px; color: var(--text2); margin: 0; }
.stats { display: flex; gap: 16px; font-size: 13px; font-weight: 600; color: var(--text); }
.canvas-card {
  background: var(--card); border-radius: 12px; box-shadow: var(--shadow);
  padding: 16px; position: relative;
}
.topo-svg { width: 100%; height: auto; }
.node { cursor: pointer; }
.node.selected circle:last-of-type { stroke: #000; stroke-width: 2; }
.node-label { font-size: 10px; fill: var(--text2); font-family: var(--mono); }
.legend { display: flex; gap: 20px; margin-top: 12px; font-size: 13px; color: var(--text2); }
.legend-item { display: flex; align-items: center; gap: 6px; }
.dot { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
.empty { text-align: center; padding: 40px; color: var(--text3); font-size: 14px; }
</style>
