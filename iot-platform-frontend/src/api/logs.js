import request from './request'

export const listConnectLogs = () => request.get('/connect-logs')
