<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="page">
    <p class="desc">选择一个日志类别查看详细记录。</p>
    <div class="log-grid">
      <div class="log-card" @click="router.push('/logs/commands')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"/></svg>
        <div class="log-info">
          <div class="log-name">命令记录</div>
          <div class="log-desc">设备命令下发与响应日志</div>
        </div>
      </div>
      <div class="log-card" @click="router.push('/logs/connect')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z"/></svg>
        <div class="log-info">
          <div class="log-name">连接日志</div>
          <div class="log-desc">设备上下线与认证记录</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { max-width: 600px; }
.desc { font-size: 14px; color: var(--text2); margin-bottom: 20px; }
.log-grid { display: flex; flex-direction: column; gap: 12px; }
.log-card {
  background: var(--card); border-radius: 12px; padding: 20px;
  box-shadow: var(--shadow); display: flex; align-items: center; gap: 16px;
  cursor: pointer; transition: transform 0.2s, box-shadow 0.2s;
}
.log-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-lg); }
.log-card svg { width: 28px; height: 28px; color: var(--accent); flex-shrink: 0; }
.log-name { font-size: 15px; font-weight: 600; }
.log-desc { font-size: 13px; color: var(--text2); margin-top: 2px; }
</style>
