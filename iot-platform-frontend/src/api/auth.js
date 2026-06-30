import request from './request'

export function getDashboardSummary() {
  return request.get('/dashboard/summary')
}

export function login(username, password) {
  return request.post('/auth/login', { username, password }).catch((err) => {
    // Mock fallback when backend is not running
    if (!err.response || err.code === 'ERR_NETWORK' || err.message?.includes('Network')) {
      if (username === 'admin' && password === 'admin123') {
        return Promise.resolve({ token: 'mock-jwt-token', username: 'admin' })
      }
      return Promise.reject(new Error('用户名或密码错误'))
    }
    return Promise.reject(err)
  })
}

export function getMe() {
  return request.get('/auth/me')
}
