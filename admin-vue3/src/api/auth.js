import http from './index'

export const login = (data) => http.post('/web/login', data)

export const changePassword = (data) => http.post('/web/change-password', data)
