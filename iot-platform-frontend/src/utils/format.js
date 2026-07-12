export function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

export function parseJsonObject(value, fallback = {}) {
  if (!value) return fallback
  if (typeof value === 'object') return value
  try {
    const parsed = JSON.parse(value)
    return parsed && typeof parsed === 'object' ? parsed : fallback
  } catch {
    return fallback
  }
}

export function prettyJson(value) {
  return JSON.stringify(parseJsonObject(value, value), null, 2)
}

export const statusText = {
  online: '在线',
  offline: '离线',
  inactive: '未激活',
  pending: '待处理',
  confirmed: '已确认',
  success: '成功',
  failed: '失败',
  auth_failed: '认证失败',
}
