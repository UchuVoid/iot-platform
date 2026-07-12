<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const collapsed = ref(false)
const connected = ref(false)

const menuGroups = [
  {
    label: '概览',
    items: [
      { path: '/dashboard', label: '控制台', icon: 'M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6' },
      { path: '/visual', label: '拓扑可视化', icon: 'M4 5a1 1 0 011-1h14a1 1 0 011 1v2a1 1 0 01-1 1H5a1 1 0 01-1-1V5zM4 13a1 1 0 011-1h6a1 1 0 011 1v6a1 1 0 01-1 1H5a1 1 0 01-1-1v-6zM16 13a1 1 0 011-1h2a1 1 0 011 1v6a1 1 0 01-1 1h-2a1 1 0 01-1-1v-6z' },
      { path: '/category', label: '设备分类', icon: 'M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10' },
    ],
  },
  {
    label: '设备管理',
    items: [
      { path: '/products', label: '产品管理', icon: 'M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4' },
      { path: '/devices', label: '设备管理', icon: 'M9 3H5a2 2 0 00-2 2v4m6-6h10a2 2 0 012 2v4M9 3v18m0 0h10a2 2 0 002-2V9M9 21H5a2 2 0 01-2-2V9m0 0h18' },
      { path: '/shadow', label: '设备影子', icon: 'M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15' },
      { path: '/access', label: 'MQTT 接入', icon: 'M13 10V3L4 14h7v7l9-11h-7z' },
    ],
  },
  {
    label: '规则与告警',
    items: [
      { path: '/alerts/rules', label: '告警规则', icon: 'M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.066 2.573c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.573 1.066c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.066-2.573c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z M15 12a3 3 0 11-6 0 3 3 0 016 0z' },
      { path: '/alerts/records', label: '告警记录', icon: 'M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9' },
    ],
  },
  {
    label: '数据与运维',
    items: [
      { path: '/data', label: '遥测数据', icon: 'M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z' },
      { path: '/logs/commands', label: '命令记录', icon: 'M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z' },
      { path: '/logs/connect', label: '连接日志', icon: 'M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z' },
    ],
  },
]

const allItems = computed(() => menuGroups.flatMap(g => g.items))
const pageDescriptions = {
  '/dashboard': '平台运行总览、设备分布与实时指标',
  '/visual': '查看设备拓扑与关系可视化',
  '/category': '维护设备分类与演示分组',
  '/products': '管理产品、物模型和设备类型',
  '/devices': '注册设备、编辑所在地并查看状态',
  '/shadow': '查看 reported、desired 和 delta 状态',
  '/access': '查看 MQTT.fx 连接参数和主题示例',
  '/alerts/rules': '配置属性阈值和告警规则',
  '/alerts/records': '查看、筛选和确认告警记录',
  '/data': '查看最新遥测与历史采集数据',
  '/logs/commands': '查看命令下发和响应记录',
  '/logs/connect': '查看 MQTT 上下线与认证日志',
}
const currentItem = computed(() => allItems.value.find(m => isActive(m.path)))
const currentTitle = computed(() => currentItem.value?.label || '首页')
const currentDescription = computed(() => pageDescriptions[currentItem.value?.path] || '物联网设备接入与管理平台')

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}

function logout() {
  userStore.logout()
  router.push('/login')
}

function openSwagger() {
  window.open('http://localhost:8080/swagger-ui/index.html', '_blank', 'noopener')
}

function goMqttAccess() {
  router.push('/access')
}

onMounted(async () => {
  if (!userStore.token) return
  try {
    const { useRealtimeStore } = await import('@/stores/realtime')
    const store = useRealtimeStore()
    store.connect()
    watch(() => store.connected, (v) => { connected.value = v }, { immediate: true })
  } catch (err) {
    console.warn('Realtime connect skipped', err)
  }
})
</script>

<template>
  <div class="layout">
    <!-- Sidebar -->
    <aside class="sidebar" :class="{ collapsed }">
      <div class="sidebar-header">
        <div class="logo-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 12a8 8 0 1116 0"/><path d="M8 12a4 4 0 118 0"/><circle cx="12" cy="12" r="1.5"/><path d="M12 13.5v6"/>
          </svg>
        </div>
        <div v-if="!collapsed" class="brand-copy">
          <span class="logo-text">IoT 平台</span>
          <span class="logo-sub">Device Admin</span>
        </div>
      </div>

      <nav class="sidebar-nav">
        <div v-for="group in menuGroups" :key="group.label" class="nav-group">
          <span v-if="!collapsed" class="nav-group-label">{{ group.label }}</span>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path :d="item.icon"/>
            </svg>
            <span v-if="!collapsed">{{ item.label }}</span>
          </router-link>
        </div>
      </nav>

      <div class="sidebar-footer">
        <button class="footer-action" @click="collapsed = !collapsed">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <polyline v-if="!collapsed" points="15 18 9 12 15 6"/>
            <polyline v-else points="9 18 15 12 9 6"/>
          </svg>
          <span v-if="!collapsed">收起</span>
        </button>
      </div>
    </aside>

    <!-- Main -->
    <div class="main">
      <!-- Topbar -->
      <header class="topbar">
        <div class="topbar-left">
          <h1 class="page-title">{{ currentTitle }}</h1>
          <p class="page-desc">{{ currentDescription }}</p>
        </div>
        <div class="topbar-right">
          <button class="topbar-link" type="button" @click="openSwagger">Swagger</button>
          <button class="topbar-link" type="button" @click="goMqttAccess">MQTT 1883</button>
          <span class="rt-status" :class="{ on: connected }">
            {{ connected ? '实时已连接' : '实时未连接' }}
          </span>
          <div class="user-chip">
            <div class="avatar">{{ userStore.username?.charAt(0)?.toUpperCase() || 'A' }}</div>
            <div class="user-meta">
              <span class="username">{{ userStore.username }}</span>
              <span class="user-role">Admin</span>
            </div>
            <button class="logout-btn" @click="logout" title="退出登录">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>
              </svg>
            </button>
          </div>
        </div>
      </header>

      <!-- Content -->
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  min-height: 100dvh;
  background: var(--bg);
}

/* Sidebar */
.sidebar {
  width: 260px;
  background: #fff;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  padding: 18px 12px;
  transition: width 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  position: sticky;
  top: 0;
  height: 100dvh;
  flex-shrink: 0;
}
.sidebar.collapsed { width: 68px; }

.sidebar-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 14px 18px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 14px;
}
.logo-icon {
  width: 34px; height: 34px; border-radius: 10px; flex-shrink: 0;
  background: linear-gradient(135deg, #4f8fff, #2f6bff);
  display: grid; place-items: center;
  box-shadow: 0 8px 20px rgba(47,107,255,0.18);
}
.logo-icon svg { width: 18px; height: 18px; color: #fff; }
.brand-copy { display: flex; flex-direction: column; min-width: 0; }
.logo-text { font-size: 16px; font-weight: 700; color: var(--text); white-space: nowrap; }
.logo-sub { font-size: 11px; color: var(--text3); line-height: 1.2; }

/* Nav */
.sidebar-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow-y: auto;
  padding-right: 2px;
}
.nav-group {
  margin-bottom: 2px;
}
.nav-group-label {
  display: block;
  font-size: 11px;
  font-weight: 600;
  color: var(--text3);
  letter-spacing: 0;
  padding: 6px 14px 5px;
  white-space: nowrap;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 14px;
  border-radius: 8px;
  color: #334155;
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  transition: background 0.15s, color 0.15s, box-shadow 0.15s;
  white-space: nowrap;
}
.nav-item svg { width: 18px; height: 18px; flex-shrink: 0; color: #64748b; }
.nav-item:hover { background: #f5f8fd; color: var(--accent); }
.nav-item:hover svg { color: var(--accent); }
.nav-item.active {
  background: var(--accent-soft);
  color: var(--accent);
}
.nav-item.active svg {
  color: var(--accent);
}

.sidebar-footer {
  padding-top: 12px;
  border-top: 1px solid var(--line);
}
.footer-action {
  width: 100%;
  height: 40px;
  padding: 0 14px;
  border: none; background: transparent; cursor: pointer;
  color: var(--text2); border-radius: 8px;
  display: flex; align-items: center; gap: 10px;
  transition: background 0.15s, color 0.15s;
  text-align: left;
}
.footer-action:hover { background: #f5f8fd; color: var(--accent); }
.footer-action svg { width: 16px; height: 16px; flex-shrink: 0; }
.sidebar.collapsed .footer-action { justify-content: center; padding: 0; }
.sidebar.collapsed .sidebar-header { justify-content: center; padding-left: 0; padding-right: 0; }
.sidebar.collapsed .nav-item { justify-content: center; padding: 0; }

/* Main */
.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* Topbar */
.topbar {
  min-height: 64px;
  padding: 10px 18px 10px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--line);
  background: #fff;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  z-index: 10;
}
.topbar-left { min-width: 0; }
.page-title { font-size: 18px; font-weight: 700; line-height: 1.25; }
.page-desc { font-size: 12px; color: var(--text3); margin-top: 2px; }

.topbar-right { display: flex; align-items: center; gap: 12px; }
.topbar-link {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--text2);
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s, color 0.15s, border-color 0.15s;
}
.topbar-link:hover {
  background: #f8fbff;
  border-color: var(--line-strong);
  color: var(--accent);
}
.rt-status {
  font-size: 12px; font-weight: 600; padding: 6px 10px; border-radius: 8px;
  background: #f5f8fd; color: var(--text2); border: 1px solid var(--line);
}
.rt-status.on { background: rgba(22,185,129,0.1); color: var(--success); border-color: rgba(22,185,129,0.22); }

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-left: 4px;
}
.avatar {
  width: 34px; height: 34px; border-radius: 999px;
  background: var(--accent); color: #fff;
  display: grid; place-items: center;
  font-size: 13px; font-weight: 700;
}
.user-meta { display: flex; flex-direction: column; line-height: 1.15; }
.username { font-size: 14px; font-weight: 600; color: var(--text); }
.user-role { font-size: 11px; color: var(--text3); margin-top: 2px; }
.logout-btn {
  width: 34px; height: 34px;
  border: 1px solid var(--line); background: #fff; cursor: pointer;
  color: var(--text3); border-radius: 8px;
  display: grid; place-items: center;
  transition: background 0.15s, color 0.15s, border-color 0.15s;
}
.logout-btn:hover { background: rgba(239,68,68,0.08); border-color: rgba(239,68,68,0.18); color: var(--danger); }
.logout-btn svg { width: 16px; height: 16px; }

/* Content */
.content {
  flex: 1;
  padding: 18px;
  overflow-y: auto;
  background: var(--bg);
}

@media (max-width: 920px) {
  .sidebar { width: 72px; }
  .brand-copy, .nav-group-label, .nav-item span, .footer-action span { display: none; }
  .sidebar-header, .nav-item, .footer-action { justify-content: center; padding-left: 0; padding-right: 0; }
  .topbar { align-items: flex-start; gap: 10px; flex-direction: column; }
  .topbar-right { width: 100%; flex-wrap: wrap; }
}
</style>
