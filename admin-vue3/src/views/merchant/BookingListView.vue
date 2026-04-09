<template>
  <div>
    <div class="page-header">
      <h2>预约管理</h2>
    </div>

    <div class="filter-bar">
      <el-date-picker
        v-model="filterDate"
        type="date"
        placeholder="选择日期"
        value-format="YYYY-MM-DD"
        style="width: 160px"
      />
      <el-select v-model="filterRoom" placeholder="自习室" clearable style="width: 160px">
        <el-option v-for="r in roomOptions" :key="r" :label="r" :value="r" />
      </el-select>
      <el-select v-model="filterStatus" placeholder="状态" clearable style="width: 120px">
        <el-option label="待到店" :value="1" />
        <el-option label="已核销" :value="2" />
        <el-option label="已取消" :value="10" />
      </el-select>
      <el-input v-model="filterSearch" placeholder="用户/编号" clearable style="width: 180px" />
      <el-button type="primary" @click="runQuery">查询</el-button>
    </div>

    <div class="table-card">
      <el-table :data="bookings" stripe>
        <el-table-column prop="code" label="预约编号" width="150" />
        <el-table-column label="用户" width="160">
          <template #default="{ row }">
            <div>{{ row.user }}</div>
            <div v-if="row.phone" style="font-size: 12px; color: #909399;">{{ row.phone }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="room" label="自习室" min-width="120" />
        <el-table-column prop="seat" label="座位" width="80" align="center" />
        <el-table-column prop="day" label="日期" width="110" />
        <el-table-column prop="time" label="时段" width="130" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.statusCode)" size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payStatus" label="付款" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.payStatus" :type="row.payStatus === '已付' ? 'success' : 'warning'" size="small">
              {{ row.payStatus }}
            </el-tag>
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.statusCode === 1"
              type="primary"
              size="small"
              @click="handleVerify(row)"
            >
              核销
            </el-button>
            <el-button
              v-if="row.statusCode === 1"
              link type="danger" size="small"
              @click="handleCancel(row)"
            >
              取消
            </el-button>
            <el-button
              v-if="row.statusCode === 2 && !row.payStatus"
              link type="warning" size="small"
              @click="handlePayLog(row)"
            >
              补录支付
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
          @current-change="loadList"
        />
      </div>
    </div>

    <!-- 核销 + 支付登记 Dialog -->
    <el-dialog v-model="showVerify" title="核销预约" width="500px" destroy-on-close>
      <el-descriptions :column="2" border size="small" style="margin-bottom: 20px;">
        <el-descriptions-item label="预约编号">{{ verifyTarget?.code }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ verifyTarget?.user }}</el-descriptions-item>
        <el-descriptions-item label="自习室">{{ verifyTarget?.room }}</el-descriptions-item>
        <el-descriptions-item label="座位">{{ verifyTarget?.seat }}</el-descriptions-item>
        <el-descriptions-item label="日期">{{ verifyTarget?.day }}</el-descriptions-item>
        <el-descriptions-item label="时段">{{ verifyTarget?.time }}</el-descriptions-item>
      </el-descriptions>

      <el-divider content-position="left">支付登记</el-divider>

      <el-form :model="payForm" label-width="100px">
        <el-form-item label="支付方式">
          <el-select v-model="payForm.method" placeholder="请选择" style="width: 200px">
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

    <!-- 补录支付 Dialog -->
    <el-dialog v-model="showPayLog" title="补录支付信息" width="420px" destroy-on-close>
      <el-form :model="payLogForm" label-width="100px">
        <el-form-item label="支付方式">
          <el-select v-model="payLogForm.method" placeholder="请选择" style="width: 200px">
            <el-option v-for="m in payMethods" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="实收金额">
          <el-input-number v-model="payLogForm.amount" :min="0" :precision="2" :step="1" controls-position="right" style="width: 160px" />
          <span style="margin-left: 8px; color: #909399;">元</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="payLogForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPayLog = false">取消</el-button>
        <el-button type="primary" :loading="payLogLoading" @click="doPayLog">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBookingList, verifyBooking, cancelBooking } from '@/api/booking'

const filterDate = ref('')
const filterRoom = ref('')
const filterStatus = ref('')
const filterSearch = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)

const roomOptions = ref([])

const payMethods = ['现金', '个人微信', '个人支付宝', '对公转账', '未付', '免单', '其他']

const showVerify = ref(false)
const verifyTarget = ref(null)
const payForm = ref({ method: '', amount: 0, remark: '' })
const verifyLoading = ref(false)

const showPayLog = ref(false)
const payLogTarget = ref(null)
const payLogForm = ref({ method: '', amount: 0, remark: '' })
const payLogLoading = ref(false)

const bookings = ref([])

function statusType(code) {
  const map = { 1: 'warning', 2: 'success', 10: 'info', 99: 'danger' }
  return map[code] || 'info'
}

async function loadList() {
  const params = { page: page.value, size: pageSize }
  if (filterDate.value) params.date = filterDate.value
  if (filterRoom.value) params.room = filterRoom.value
  if (filterStatus.value !== '' && filterStatus.value != null) params.status = filterStatus.value
  if (filterSearch.value) params.search = filterSearch.value
  const data = await getBookingList(params)
  bookings.value = Array.isArray(data?.list) ? data.list : []
  total.value = Number(data?.total) || 0
  roomOptions.value = Array.isArray(data?.roomOptions) ? data.roomOptions : []
}

function runQuery() {
  page.value = 1
  loadList().catch(() => {})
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
    await loadList()
  } finally {
    verifyLoading.value = false
  }
}

function handleCancel(row) {
  ElMessageBox.confirm(`确定取消预约「${row.code}」吗？`, '取消预约', {
    type: 'warning',
  })
    .then(async () => {
      await cancelBooking(row.id, { reason: '商家取消' })
      ElMessage.success('预约已取消')
      await loadList()
    })
    .catch(() => {})
}

function handlePayLog(row) {
  payLogTarget.value = row
  payLogForm.value = { method: '', amount: 0, remark: '' }
  showPayLog.value = true
}

async function doPayLog() {
  if (!payLogForm.value.method) {
    ElMessage.warning('请选择支付方式')
    return
  }
  if (!payLogTarget.value?.id) return
  payLogLoading.value = true
  try {
    await verifyBooking(payLogTarget.value.id, {
      method: payLogForm.value.method,
      amount: payLogForm.value.amount,
      remark: payLogForm.value.remark || '',
    })
    ElMessage.success('支付信息已保存')
    showPayLog.value = false
    await loadList()
  } finally {
    payLogLoading.value = false
  }
}

onMounted(() => {
  loadList().catch(() => {})
})
</script>

<style scoped>
.text-muted {
  color: #c0c4cc;
}
</style>
