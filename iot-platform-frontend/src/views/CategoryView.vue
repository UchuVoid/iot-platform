<script setup>
import { ref, computed } from 'vue'

const categories = ref([
  { id: 'sensor', name: '传感器', desc: '温湿度、烟雾等数据采集设备', count: 2 },
  { id: 'actuator', name: '执行器', desc: '智能灯、开关等可控设备', count: 1 },
  { id: 'gateway', name: '网关', desc: '边缘网关与集中器', count: 0 },
])

const search = ref('')
const filtered = computed(() => {
  if (!search.value) return categories.value
  return categories.value.filter(c => c.name.includes(search.value))
})
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <div class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="search" placeholder="搜索分类" />
      </div>
    </div>

    <div class="cat-grid">
      <div v-for="c in filtered" :key="c.id" class="cat-card">
        <div class="cat-icon" :class="c.id">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
        </div>
        <div class="cat-info">
          <div class="cat-name">{{ c.name }}</div>
          <div class="cat-desc">{{ c.desc }}</div>
        </div>
        <div class="cat-count">{{ c.count }}</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 800px; }
.toolbar { margin-bottom: 20px; }
.search-box {
  display: flex; align-items: center; gap: 8px;
  background: var(--card); border: 1.5px solid rgba(0,0,0,0.08);
  border-radius: 10px; padding: 0 12px; height: 40px; width: 280px;
}
.search-box svg { width: 16px; height: 16px; color: var(--text3); }
.search-box input { border: none; background: none; outline: none; font: inherit; font-size: 14px; color: var(--text); width: 100%; }
.cat-grid { display: flex; flex-direction: column; gap: 10px; }
.cat-card {
  background: var(--card); border-radius: 12px; padding: 18px 20px;
  box-shadow: var(--shadow); display: flex; align-items: center; gap: 14px;
}
.cat-icon { width: 40px; height: 40px; border-radius: 10px; display: grid; place-items: center; }
.cat-icon.sensor { background: rgba(0,122,255,0.1); color: var(--accent); }
.cat-icon.actuator { background: rgba(175,82,222,0.1); color: var(--purple); }
.cat-icon.gateway { background: rgba(255,159,10,0.1); color: var(--warn); }
.cat-icon svg { width: 20px; height: 20px; }
.cat-info { flex: 1; }
.cat-name { font-size: 15px; font-weight: 600; }
.cat-desc { font-size: 13px; color: var(--text2); margin-top: 2px; }
.cat-count { font-size: 24px; font-weight: 700; color: var(--text); }
</style>
