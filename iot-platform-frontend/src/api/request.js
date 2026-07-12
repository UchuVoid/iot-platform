import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const apiBaseURL = import.meta.env.VITE_API_BASE_URL || '/api'

const request = axios.create({ baseURL: apiBaseURL, timeout: 10000 })

function getToken() {
  return localStorage.getItem('token') || ''
}

function clearSession() {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  import('@/stores/realtime')
    .then(({ useRealtimeStore }) => useRealtimeStore().disconnect())
    .catch(() => {})
}

request.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body.code !== 200) {
      const message = body.message || '请求失败'
      if (!res.config?.silentError) ElMessage.error(message)
      return Promise.reject(new Error(message))
    }
    return body.data
  },
  (err) => {
    if (err.response?.status === 401) {
      clearSession()
      router.push('/login')
      ElMessage.error('登录已过期，请重新登录')
    } else if (err.response?.data?.message) {
      if (!err.config?.silentError) ElMessage.error(err.response.data.message)
    } else if (err.code === 'ERR_NETWORK') {
      if (!err.config?.silentError) ElMessage.error('无法连接后端服务，请确认后端已启动')
    } else if (err.message) {
      if (!err.config?.silentError) ElMessage.error(err.message)
    }
    return Promise.reject(err)
  },
)

export default request
