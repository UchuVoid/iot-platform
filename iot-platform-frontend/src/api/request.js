import axios from 'axios'
import { useUserStore } from '@/stores/user'
import router from '@/router'

const apiBaseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const request = axios.create({ baseURL: apiBaseURL, timeout: 10000 })

request.interceptors.request.use((config) => {
  const { token } = useUserStore()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body.code !== 200) {
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body.data
  },
  (err) => {
    if (err.response?.status === 401) {
      const { logout } = useUserStore()
      logout()
      router.push('/login')
    }
    return Promise.reject(err)
  },
)

export default request
