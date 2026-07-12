import request from './request'

export const listAlertRules = () => request.get('/alerts/rules')
export const createAlertRule = (payload) => request.post('/alerts/rules', payload)
export const updateAlertRule = (id, payload) => request.put(`/alerts/rules/${id}`, payload)
export const deleteAlertRule = (id) => request.delete(`/alerts/rules/${id}`)
export const listAlertRecords = (params = {}) => request.get('/alerts/records', { params })
export const confirmAlertRecord = (id, remark = '') => request.put(`/alerts/records/${id}/confirm`, { remark })
