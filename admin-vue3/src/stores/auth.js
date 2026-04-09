import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const role = ref(localStorage.getItem('role') || '')
  const username = ref(localStorage.getItem('username') || '')
  const mustChangePwd = ref(localStorage.getItem('mustChangePwd') === '1')

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'admin')
  const isMerchant = computed(() => role.value === 'merchant')

  function setAuth(t, r, u, changePwd) {
    token.value = t
    role.value = r
    username.value = u || ''
    mustChangePwd.value = !!changePwd
    localStorage.setItem('token', t)
    localStorage.setItem('role', r)
    localStorage.setItem('username', u || '')
    localStorage.setItem('mustChangePwd', changePwd ? '1' : '0')
  }

  function clearMustChangePwd() {
    mustChangePwd.value = false
    localStorage.setItem('mustChangePwd', '0')
  }

  function logout() {
    token.value = ''
    role.value = ''
    username.value = ''
    mustChangePwd.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    localStorage.removeItem('mustChangePwd')
  }

  return { token, role, username, mustChangePwd, isLoggedIn, isAdmin, isMerchant, setAuth, clearMustChangePwd, logout }
})
