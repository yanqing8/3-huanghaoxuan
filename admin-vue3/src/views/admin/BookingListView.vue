<template>
  <div>
    <div class="page-header">
      <h2>预约监管</h2>
    </div>

    <div class="filter-bar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        style="width: 280px"
        value-format="YYYY-MM-DD"
      />
      <el-input v-model="search" placeholder="预约编号/自习室" clearable style="width: 200px" />
      <el-select v-model="statusFilter" placeholder="状态" clearable style="width: 130px">
        <el-option label="待到店" :value="1" />
        <el-option label="已核销" :value="2" />
        <el-option label="已取消" :value="10" />
        <el-option label="已过期" :value="20" />
        <el-option label="平台取消" :value="99" />
      </el-select>
      <el-button type="primary" @click="handleQuery">查询</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="bookings" stripe>
        <el-table-column prop="code" label="预约编号" width="140" />
        <el-table-column prop="user" label="用户" width="80" />
        <el-table-column prop="room" label="自习室" min-width="120" />
        <el-table-column prop="seat" label="座位" width="80" align="center" />
        <el-table-column prop="day" label="日期" width="110" />
        <el-table-column prop="time" label="时段" width="120" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.statusCode)" size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="130" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleDetail(row)">
              详情
            </el-button>
            <el-button
              v-if="row.statusCode === 1"
              link type="danger" size="small"
              @click="handleForceCancel(row)"
            >
              强制取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadBookings"
        />
      </div>
    </div>

    <!-- 详情 Dialog -->
    <el-dialog v-model="showDetail" title="预约详情" width="480px" destroy-on-close>
      <template v-if="detailRow">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="预约编号">{{ detailRow.code }}</el-descriptions-item>
          <el-descriptions-item label="用户">{{ detailRow.user }}</el-descriptions-item>
          <el-descriptions-item label="自习室">{{ detailRow.room }}</el-descriptions-item>
          <el-descriptions-item label="座位">{{ detailRow.seat }}</el-descriptions-item>
          <el-descriptions-item label="日期">{{ detailRow.day }}</el-descriptions-item>
          <el-descriptions-item label="时段">{{ detailRow.time }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(detailRow.statusCode)" size="small">{{ detailRow.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detailRow.createdAt }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.verifyTime" label="核销时间">{{ detailRow.verifyTime }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.payMethod" label="支付方式">{{ detailRow.payMethod }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.payAmount != null" label="支付金额">¥{{ detailRow.payAmount }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.payRemark" label="支付备注">{{ detailRow.payRemark }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.cancelReason" label="取消原因">{{ detailRow.cancelReason }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

    <!-- 强制取消 Dialog -->
    <el-dialog v-model="showCancel" title="强制取消预约" width="420px" destroy-on-close>
      <el-alert type="error" :closable="false" show-icon style="margin-bottom: 16px">
        此操作将取消用户预约，请谨慎操作
      </el-alert>
      <el-form label-width="80px">
        <el-form-item label="预约编号">
          <span>{{ cancelTarget?.code }}</span>
        </el-form-item>
        <el-form-item label="取消原因">
          <el-input v-model="cancelReason" type="textarea" :rows="3" placeholder="请填写取消原因（将通知用户）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCancel = false">放弃</el-button>
        <el-button type="danger" :loading="cancelSubmitting" @click="doForceCancel">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminBookingList, adminCancelBooking } from '@/api/booking'

const search = ref('')
const dateRange = ref([])
const statusFilter = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(false)
const showCancel = ref(false)
const cancelTarget = ref(null)
const cancelReason = ref('')
const cancelSubmitting = ref(false)

const bookings = ref([])
const showDetail = ref(false)
const detailRow = ref(null)

function statusType(code) {
  const map = { 1: 'warning', 2: 'success', 10: 'info', 20: 'info', 99: 'danger' }
  return map[code] || 'info'
}

function buildListParams() {
  const params = {
    search: search.value || undefined,
    page: page.value,
    size: pageSize,
  }
  if (statusFilter.value !== '' && statusFilter.value != null) {
    params.status = statusFilter.value
  }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  return params
}

async function loadBookings() {
  loading.value = true
  try {
    const res = await getAdminBookingList(buildListParams())
    bookings.value = res.list ?? []
    total.value = res.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  page.value = 1
  loadBookings()
}

function handleDetail(row) {
  detailRow.value = row
  showDetail.value = true
}

function handleForceCancel(row) {
  cancelTarget.value = row
  cancelReason.value = ''
  showCancel.value = true
}

async function doForceCancel() {
  if (!cancelReason.value.trim()) {
    ElMessage.warning('请填写取消原因')
    return
  }
  if (!cancelTarget.value?.id) return
  cancelSubmitting.value = true
  try {
    await adminCancelBooking(cancelTarget.value.id, { reason: cancelReason.value.trim() })
    ElMessage.success('预约已强制取消')
    showCancel.value = false
    await loadBookings()
  } finally {
    cancelSubmitting.value = false
  }
}

onMounted(loadBookings)
</script>
