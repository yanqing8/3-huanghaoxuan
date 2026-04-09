<template>
  <div v-loading="loading">
    <div class="page-header">
      <h2>工作台</h2>
      <span class="today-text">{{ today }}</span>
    </div>

    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon blue"><el-icon><OfficeBuilding /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.merchantCount }}</div>
          <div class="stat-label">商家总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><Shop /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.shopCount }}</div>
          <div class="stat-label">店铺总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><User /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.userCount }}</div>
          <div class="stat-label">注册用户</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><Tickets /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.todayBookings }}</div>
          <div class="stat-label">今日预约</div>
        </div>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :span="12">
        <div class="table-card">
          <div class="card-title">
            <span>最新商家</span>
            <el-button link type="primary" @click="$router.push('/admin/merchants')">查看全部</el-button>
          </div>
          <el-table :data="recentMerchants" size="small" style="width: 100%">
            <el-table-column prop="name" label="商家名称" />
            <el-table-column prop="account" label="账号" width="120" />
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === '正常' ? 'success' : 'danger'" size="small">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="开通时间" width="110" />
          </el-table>
        </div>
      </el-col>

      <el-col :span="12">
        <div class="table-card">
          <div class="card-title">
            <span>最近预约</span>
            <el-button link type="primary" @click="$router.push('/admin/bookings')">查看全部</el-button>
          </div>
          <el-table :data="recentBookings" size="small" style="width: 100%">
            <el-table-column prop="user" label="用户" width="80" />
            <el-table-column prop="room" label="自习室" />
            <el-table-column prop="day" label="日期" width="100" />
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="statusType(row.statusCode)" size="small">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import http from '@/api/index'

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long',
})

const loading = ref(false)
const stats = ref({
  merchantCount: 0,
  shopCount: 0,
  userCount: 0,
  todayBookings: 0,
})

const recentMerchants = ref([])
const recentBookings = ref([])

function statusType(code) {
  const map = { 1: 'warning', 2: 'success', 10: 'info', 99: 'danger' }
  return map[code] || 'info'
}

async function loadDashboard() {
  loading.value = true
  try {
    const data = await http.get('/admin/dashboard')
    stats.value = {
      merchantCount: data.merchantCount ?? 0,
      shopCount: data.shopCount ?? 0,
      userCount: data.userCount ?? 0,
      todayBookings: data.todayBookings ?? 0,
    }
    recentMerchants.value = data.recentMerchants ?? []
    recentBookings.value = data.recentBookings ?? []
  } finally {
    loading.value = false
  }
}

onMounted(loadDashboard)
</script>

<style lang="scss" scoped>
.today-text {
  font-size: 14px;
  color: #909399;
}

.card-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  font-size: 15px;
  font-weight: 600;
}
</style>
