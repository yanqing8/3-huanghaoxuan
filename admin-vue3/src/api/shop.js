import http from './index'

export const getDashboard = () => http.get('/merchant/dashboard')

export const getShopInfo = () => http.get('/merchant/shop')

export const saveShop = (data) => http.post('/merchant/shop', data)

export const uploadImage = (file) => {
  const form = new FormData()
  form.append('file', file)
  return http.post('/merchant/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
