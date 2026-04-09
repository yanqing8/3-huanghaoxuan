<template>
  <div>
    <div class="page-header">
      <h2>工作台</h2>
      <span class="today-text">{{ today }}</span>
    </div>

    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Tickets /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.todayBookings }}</div>
          <div class="stat-label">今日预约</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon red"><el-icon><Bell /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.pendingVerify }}</div>
          <div class="stat-label">待核销</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><CircleCheck /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.verified }}</div>
          <div class="stat-label">今日已核销</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon blue"><el-icon><House /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.roomCount }}</div>
          <div class="stat-label">自习室数</div>
        </div>
      </div>
    </div>

    <!-- 快捷入口 -->
    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="24">
        <div class="table-card">
          <div class="card-title">快捷入口</div>
          <div class="quick-links">
            <div class="quick-item" @click="$router.push('/merchant/bookings')">
              <el-icon :size="28" color="#e6a23c"><Tickets /></el-icon>
              <span>预约管理</span>
            </div>
            <div class="quick-item" @click="$router.push('/merchant/rooms')">
              <el-icon :size="28" color="#409eff"><House /></el-icon>
              <span>自习室管理</span>
            </div>
            <div class="quick-item" @click="$router.push('/merchant/shop')">
              <el-icon :size="28" color="#67c23a"><Shop /></el-icon>
              <span>店铺设置</span>
            </div>
            <div class="quick-item" @click="$router.push('/merchant/password')">
              <el-icon :size="28" color="#909399"><Key /></el-icon>
              <span>修改密码</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 今日待核销列表 -->
    <div class="table-card">
      <div class="card-title">
        <span>今日待核销</span>
        <el-button link type="primary" @click="$router.push('/merchant/bookings')">查看全部</el-button>
      </div>
      <el-table :data="pendingList" stripe>
        <el-table-column prop="code" label="预约编号" width="140" />
        <el-table-column prop="user" label="用户" width="80" />
        <el-table-column prop="room" label="自习室" min-width="120" />
        <el-table-column prop="seat" label="座位" width="80" align="center" />
        <el-table-column prop="time" label="时段" width="130" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleVerify(row)">
              核销
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="pendingList.length === 0" class="empty-block">
        暂无待核销预约
      </div>
    </div>

    <el-dialog v-model="showVerify" title="核销预约" width="500px" destroy-on-close>
      <el-descriptions v-if="verifyTarget" :column="2" border size="small" style="margin-bottom: 20px;">
        <el-descriptions-item label="预约编号">{{ verifyTarget.code }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ verifyTarget.user }}</el-descriptions-item>
        <el-descriptions-item label="自习室">{{ verifyTarget.room }}</el-descriptions-item>
        <el-descriptions-item label="座位">{{ verifyTarget.seat }}</el-descriptions-item>
        <el-descriptions-item label="时段">{{ verifyTarget.time }}</el-descriptions-item>
      </el-descriptions>
      <el-divider content-position="left">支付登记</el-divider>
      <el-form :model="payForm" label-width="100px">
        <el-form-item label="支付方式">
          <el-select v-model="payForm.method" placeholder="可选" clearable style="width: 200px">
            <el-option v-for="m in payMethods" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="实收金额">
          <el-input-number v-model="payForm.amount" :min="0" :precision="2" :step="1" controls-position="right" style="width: 160px" />
          <span style="margin-left: 8px; color: #909399;">元</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="payForm.remark" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showVerify = false">取消</el-button>
        <el-button type="primary" :loading="verifyLoading" @click="doVerify">确认核销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getDashboard } from '@/api/shop'
import { verifyBooking } from '@/api/booking'

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long',
})

const stats = ref({
  todayBookings: 0,
  pendingVerify: 0,
  verified: 0,
  roomCount: 0,
})

const pendingList = ref([])

const payMethods = ['现金', '个人微信', '个人支付宝', '对公转账', '未付', '免单', '其他']
const showVerify = ref(false)
const verifyTarget = ref(null)
const payForm = ref({ method: '', amount: 0, remark: '' })
const verifyLoading = ref(false)

async function loadDashboard() {
  const data = await getDashboard()
  stats.value = {
    todayBookings: Number(data.todayBookings) || 0,
    pendingVerify: Number(data.pendingVerify) || 0,
    verified: Number(data.verified) || 0,
    roomCount: Number(data.roomCount) || 0,
  }
  pendingList.value = Array.isArray(data.pendingList) ? data.pendingList : []
}

function handleVerify(row) {
  verifyTarget.value = row
  payForm.value = { method: '', amount: 0, remark: '' }
  showVerify.value = true
}

async function doVerify() {
  if (!verifyTarget.value?.id) return
  verifyLoading.value = true
  try {
    await verifyBooking(verifyTarget.value.id, {
      method: payForm.value.method || '',
      amount: payForm.value.amount,
      remark: payForm.value.remark || '',
    })
    ElMessage.success('核销成功')
    showVerify.value = false
    await loadDashboard()
  } finally {
    verifyLoading.value = false
  }
}

onMounted(() => {
  loadDashboard().catch(() => {})
})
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

.quick-links {
  display: flex;
  gap: 24px;
  padding: 8px 0;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px 28px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: #f5f7fa;
  }

  span {
    font-size: 13px;
    color: #606266;
  }
}
</style>
