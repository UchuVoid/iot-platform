import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { guest: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    meta: { auth: true },
    children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/DashboardView.vue') },
      { path: 'visual', name: 'Visual', component: () => import('@/views/VisualView.vue') },
      { path: 'category', name: 'Category', component: () => import('@/views/CategoryView.vue') },
      { path: 'products', name: 'Products', component: () => import('@/views/ProductsView.vue') },
      { path: 'products/:id/model', name: 'ThingModel', component: () => import('@/views/ThingModelView.vue') },
      { path: 'devices', name: 'Devices', component: () => import('@/views/DevicesView.vue') },
      { path: 'devices/:id', name: 'DeviceDetail', component: () => import('@/views/DeviceDetailView.vue') },
      { path: 'shadow', name: 'Shadow', component: () => import('@/views/ShadowView.vue') },
      { path: 'access', name: 'MqttAccess', component: () => import('@/views/MqttAccessView.vue') },
      { path: 'alerts/rules', name: 'AlertRules', component: () => import('@/views/AlertRulesView.vue') },
      { path: 'alerts/records', name: 'AlertRecords', component: () => import('@/views/AlertRecordsView.vue') },
      { path: 'data', name: 'Data', component: () => import('@/views/DataView.vue') },
      { path: 'logs', name: 'Logs', component: () => import('@/views/LogsView.vue') },
      { path: 'logs/commands', name: 'Commands', component: () => import('@/views/CommandsView.vue') },
      { path: 'logs/connect', name: 'ConnectLogs', component: () => import('@/views/ConnectLogsView.vue') },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const user = useUserStore()
  if (to.meta.auth && !user.token) return { name: 'Login' }
  if (to.meta.guest && user.token) return { path: '/dashboard' }
})

export default router
