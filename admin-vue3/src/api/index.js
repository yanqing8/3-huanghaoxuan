import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const { code, msg, data } = res.data
    if (code === 200) return data
    if (code === 401 || code === 403 || code === 1301) {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('username')
      router.push('/login')
      ElMessage.warning('会话已过期，请重新登录')
      return Promise.reject(new Error(msg))
    }
    ElMessage.error(msg || '请求失败')
    return Promise.reject(new Error(msg))
  },
  (err) => {
    const status = err.response && err.response.status
    if (status === 401 || status === 403) {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('username')
      router.push('/login')
      ElMessage.warning('会话已过期，请重新登录')
      return Promise.reject(err)
    }
    ElMessage.error(err.message || '网络错误')
    return Promise.reject(err)
  },
)

export default http
