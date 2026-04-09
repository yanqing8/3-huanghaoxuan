import http from './index'

export const getSystemConfig = () => http.get('/admin/config')

export const saveSystemConfig = (data) => http.post('/admin/config', data)
