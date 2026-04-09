import http from './index'

export const getRoomList = (params) => http.get('/merchant/room/list', { params })

export const getRoomDetail = (id) => http.get(`/merchant/room/${id}`)

export const createRoom = (data) => http.post('/merchant/room/create', data)

export const updateRoom = (id, data) => http.post(`/merchant/room/${id}/update`, data)

export const toggleRoomStatus = (id) => http.post(`/merchant/room/${id}/toggle`)

export const getSeatList = (roomId) => http.get(`/merchant/room/${roomId}/seats`)

export const batchCreateSeats = (roomId, data) => http.post(`/merchant/room/${roomId}/seats/batch`, data)

export const toggleSeat = (roomId, seatId) => http.post(`/merchant/room/${roomId}/seats/${seatId}/toggle`)
