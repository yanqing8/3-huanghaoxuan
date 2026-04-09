import http from './index'

export const getBookingList = (params) => http.get('/merchant/booking/list', { params })

export const verifyBooking = (id, data) => http.post(`/merchant/booking/${id}/verify`, data)

export const cancelBooking = (id, data) => http.post(`/merchant/booking/${id}/cancel`, data)

// admin
export const getAdminBookingList = (params) => http.get('/admin/booking/list', { params })

export const adminCancelBooking = (id, data) => http.post(`/admin/booking/${id}/cancel`, data)
