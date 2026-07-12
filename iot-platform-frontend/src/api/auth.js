import request from './request'

const demoMode = import.meta.env.VITE_DEMO_MODE === 'true'

export function login(username, password) {
  return request.post('/auth/login', { username, password }).catch((err) => {
    if (demoMode && (!err.response || err.code === 'ERR_NETWORK')) {
      if (username === 'admin' && password === 'admin123') {
        return {
          token: 'mock-jwt-token',
          tokenType: 'Bearer',
          expiresIn: 7200,
          user: { username: 'admin', nickname: '演示管理员', role: 'admin' },
        }
      }
      throw new Error('用户名或密码错误')
    }
    throw err
  })
}

export function getMe() {
  return request.get('/auth/me')
}
