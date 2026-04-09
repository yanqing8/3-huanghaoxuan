import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { guest: true },
  },

  // ─── Admin ───
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'admin' },
    redirect: '/admin/dashboard',
    children: [
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/DashboardView.vue'), meta: { title: '工作台' } },
      { path: 'merchants', name: 'AdminMerchants', component: () => import('@/views/admin/MerchantListView.vue'), meta: { title: '商家管理' } },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/UserListView.vue'), meta: { title: '用户查询' } },
      { path: 'bookings', name: 'AdminBookings', component: () => import('@/views/admin/BookingListView.vue'), meta: { title: '预约监管' } },
      { path: 'config', name: 'AdminConfig', component: () => import('@/views/admin/SystemConfigView.vue'), meta: { title: '系统配置' } },
      { path: 'logs', name: 'AdminLogs', component: () => import('@/views/admin/AuditLogView.vue'), meta: { title: '操作日志' } },
    ],
  },

  // ─── Merchant ───
  {
    path: '/merchant',
    component: () => import('@/layouts/MerchantLayout.vue'),
    meta: { requiresAuth: true, role: 'merchant' },
    redirect: '/merchant/dashboard',
    children: [
      { path: 'dashboard', name: 'MerchantDashboard', component: () => import('@/views/merchant/DashboardView.vue'), meta: { title: '工作台' } },
      { path: 'shop', name: 'MerchantShop', component: () => import('@/views/merchant/ShopSettingsView.vue'), meta: { title: '店铺设置' } },
      { path: 'rooms', name: 'MerchantRooms', component: () => import('@/views/merchant/StudyRoomListView.vue'), meta: { title: '自习室管理' } },
      { path: 'rooms/:id/edit', name: 'MerchantRoomEdit', component: () => import('@/views/merchant/StudyRoomEditView.vue'), meta: { title: '编辑自习室' } },
      { path: 'rooms/:id/seats', name: 'MerchantSeats', component: () => import('@/views/merchant/SeatManageView.vue'), meta: { title: '座位管理' } },
      { path: 'bookings', name: 'MerchantBookings', component: () => import('@/views/merchant/BookingListView.vue'), meta: { title: '预约管理' } },
      { path: 'password', name: 'MerchantPassword', component: () => import('@/views/merchant/ChangePasswordView.vue'), meta: { title: '修改密码' } },
    ],
  },

  { path: '/', redirect: '/login' },
  { path: '/:pathMatch(.*)*', redirect: '/login' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  const role = localStorage.getItem('role')

  if (to.meta.guest) {
    if (token && role) {
      return next(role === 'admin' ? '/admin' : '/merchant')
    }
    return next()
  }

  if (to.meta.requiresAuth) {
    if (!token) return next('/login')
    if (to.meta.role && to.meta.role !== role) {
      return next(role === 'admin' ? '/admin' : '/merchant')
    }
    // 商家首次登录强制改密：只允许访问改密页面
    if (role === 'merchant' && localStorage.getItem('mustChangePwd') === '1' && to.path !== '/merchant/password') {
      return next('/merchant/password')
    }
  }

  if (to.meta.title) {
    document.title = to.meta.title + ' - 自习室管理平台'
  }

  next()
})

export default router
