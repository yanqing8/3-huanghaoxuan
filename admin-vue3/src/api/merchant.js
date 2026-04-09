import http from './index'

export const getMerchantList = (params) => http.get('/admin/merchant/list', { params })

export const createMerchant = (data) => http.post('/admin/merchant/create', data)

export const freezeMerchant = (id) => http.post(`/admin/merchant/${id}/freeze`)

export const unfreezeMerchant = (id) => http.post(`/admin/merchant/${id}/unfreeze`)

export const resetMerchantPassword = (id, data) => http.post(`/admin/merchant/${id}/reset-password`, data)
