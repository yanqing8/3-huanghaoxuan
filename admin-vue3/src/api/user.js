import http from './index'

export const getUserList = (params) => http.get('/admin/user/list', { params })

export const getUserDetail = (id) => http.get(`/admin/user/${id}`)
