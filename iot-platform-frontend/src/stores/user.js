import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')

  async function connectRealtime() {
    try {
      const { useRealtimeStore } = await import('@/stores/realtime')
      useRealtimeStore().connect()
    } catch (err) {
      console.warn('WebSocket realtime unavailable', err)
    }
  }

  async function disconnectRealtime() {
    try {
      const { useRealtimeStore } = await import('@/stores/realtime')
      useRealtimeStore().disconnect()
    } catch {
      /* ignore */
    }
  }

  async function login(user, pass) {
    const res = await loginApi(user, pass)
    token.value = res.token
    username.value = res.user?.username || user
    localStorage.setItem('token', token.value)
    localStorage.setItem('username', username.value)
    await connectRealtime()
  }

  function logout() {
    disconnectRealtime()
    token.value = ''
    username.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('username')
  }

  return { token, username, login, logout }
})
