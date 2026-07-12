import request from './request'

export const sendCommand = (deviceId, payload) => request.post(`/commands/devices/${deviceId}`, payload)
export const listCommands = (params = {}) => request.get('/commands', { params })
export const getCommand = (commandId) => request.get(`/commands/${commandId}`)
