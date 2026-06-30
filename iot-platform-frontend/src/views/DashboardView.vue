<script setup>
const metrics = [
  { label: '设备数量', value: '1,457', icon: 'M9 3H5a2 2 0 00-2 2v4m6-6h10a2 2 0 012 2v4M9 3v18m0 0h10a2 2 0 002-2V9M9 21H5a2 2 0 01-2-2V9m0 0h18', color: 'var(--accent)' },
  { label: '产品数量', value: '1,616', icon: 'M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4', color: 'var(--purple)' },
  { label: '指令日志', value: '34,741', icon: 'M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z', color: 'var(--success)' },
  { label: '监测数据', value: '2,539,725', icon: 'M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z', color: 'var(--warn)' },
  { label: '告警数量', value: '11,361', icon: 'M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6 6 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9', color: 'var(--danger)' },
  { label: '上报事件', value: '62,892', icon: 'M13 10V3L4 14h7v7l9-11h-7z', color: '#5AC8FA' },
]
</script>

<template>
  <div class="page">
    <!-- Metric Cards -->
    <div class="metrics-grid">
      <div v-for="m in metrics" :key="m.label" class="metric-card">
        <div class="metric-icon" :style="{ background: m.color + '14', color: m.color }">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path :d="m.icon"/>
          </svg>
        </div>
        <div class="metric-info">
          <span class="metric-val">{{ m.value }}</span>
          <span class="metric-label">{{ m.label }}</span>
        </div>
      </div>
    </div>

    <!-- Quick Access -->
    <div class="section-title">快捷入口</div>
    <div class="quick-grid">
      <router-link to="/devices" class="quick-card">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
        <span>设备管理</span>
      </router-link>
      <router-link to="/products" class="quick-card">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4"/></svg>
        <span>产品管理</span>
      </router-link>
      <router-link to="/alert-rules" class="quick-card">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6 6 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9"/></svg>
        <span>告警规则</span>
      </router-link>
      <router-link to="/mqtt-access" class="quick-card">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M13 10V3L4 14h7v7l9-11h-7z"/></svg>
        <span>MQTT 接入</span>
      </router-link>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 1200px; }

.metrics-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; margin-bottom: 28px;
}
.metric-card {
  background: var(--card); border-radius: 12px; padding: 20px;
  box-shadow: var(--shadow); display: flex; align-items: center; gap: 16px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.metric-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); }
.metric-icon {
  width: 44px; height: 44px; border-radius: 12px;
  display: grid; place-items: center; flex-shrink: 0;
}
.metric-icon svg { width: 20px; height: 20px; }
.metric-val { display: block; font-size: 24px; font-weight: 700; color: var(--text); line-height: 1.2; }
.metric-label { font-size: 13px; color: var(--text2); }

.section-title { font-size: 15px; font-weight: 600; color: var(--text); margin-bottom: 12px; }

.quick-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.quick-card {
  background: var(--card); border-radius: 12px; padding: 20px;
  box-shadow: var(--shadow); display: flex; flex-direction: column;
  align-items: center; gap: 10px; text-decoration: none; color: var(--text);
  transition: transform 0.2s, box-shadow 0.2s;
}
.quick-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); color: var(--text); }
.quick-card svg { width: 28px; height: 28px; color: var(--accent); }
.quick-card span { font-size: 14px; font-weight: 500; }
</style>
