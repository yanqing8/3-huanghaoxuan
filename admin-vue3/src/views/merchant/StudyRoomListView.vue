<template>
  <div>
    <div class="page-header">
      <h2>自习室管理</h2>
      <el-button type="primary" @click="showCreate = true">
        <el-icon><Plus /></el-icon>新建自习室
      </el-button>
    </div>

    <div class="table-card">
      <el-table :data="rooms" stripe>
        <el-table-column prop="title" label="自习室名称" min-width="160" />
        <el-table-column prop="seatCount" label="座位数" width="80" align="center" />
        <el-table-column prop="todayBooks" label="今日预约" width="90" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '营业中' : '已关闭' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="primary" size="small" @click="handleSeats(row)">座位管理</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="handleToggle(row)">
              {{ row.status === 1 ? '关闭' : '开放' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="rooms.length === 0" class="empty-block">暂无自习室，点击右上角创建</div>
    </div>

    <!-- 新建自习室 Dialog -->
    <el-dialog v-model="showCreate" title="新建自习室" width="560px" destroy-on-close>
      <el-form :model="createForm" :rules="createRules" ref="createRef" label-width="110px">
        <el-form-item label="自习室名称" prop="title">
          <el-input v-model="createForm.title" placeholder="如：静音自习室A" />
        </el-form-item>
        <el-form-item label="封面图">
          <el-upload
            class="room-uploader"
            :show-file-list="false"
            action="#"
            :auto-upload="false"
            :on-change="handleRoomCover"
          >
            <img v-if="createForm.coverUrl" :src="fixUrl(createForm.coverUrl)" class="room-cover-preview" />
            <div v-else class="room-cover-placeholder">
              <el-icon><Plus /></el-icon>上传封面
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="规则说明">
          <el-input v-model="createForm.rules" type="textarea" :rows="3" placeholder="预约须知、使用规则等" />
        </el-form-item>
        <el-form-item label="费用说明">
          <el-input v-model="createForm.priceNote" placeholder="如：10元/小时（到店支付）" />
        </el-form-item>

        <el-divider content-position="left">每日时段</el-divider>
        <el-form-item label="时段列表">
          <div v-for="(slot, idx) in createForm.timeSlots" :key="idx" class="time-slot-row">
            <el-time-picker v-model="slot.start" format="HH:mm" value-format="HH:mm" placeholder="开始" style="width: 120px" />
            <span style="margin: 0 8px;">—</span>
            <el-time-picker v-model="slot.end" format="HH:mm" value-format="HH:mm" placeholder="结束" style="width: 120px" />
            <el-button link type="danger" @click="createForm.timeSlots.splice(idx, 1)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
          <el-button size="small" @click="createForm.timeSlots.push({ start: '', end: '' })">+ 添加时段</el-button>
        </el-form-item>

        <el-form-item>
          <el-alert type="info" :closable="false" show-icon style="width: 100%;">
            所有日期默认均可预约，关闭自习室后暂停全部预约
          </el-alert>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" :loading="createSubmitting" @click="handleCreateSubmit">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRoomList, createRoom, toggleRoomStatus } from '@/api/study'
import { uploadImage } from '@/api/shop'
import { fixUrl } from '@/utils/url'

const router = useRouter()
const showCreate = ref(false)
const createRef = ref(null)
const createSubmitting = ref(false)
const rooms = ref([])

const createForm = ref({
  title: '',
  coverUrl: '',
  rules: '',
  priceNote: '',
  timeSlots: [{ start: '08:00', end: '12:00' }, { start: '14:00', end: '22:00' }],
})

const createRules = {
  title: [{ required: true, message: '请输入自习室名称', trigger: 'blur' }],
}

async function handleRoomCover(file) {
  if (!file?.raw) return
  try {
    const res = await uploadImage(file.raw)
    createForm.value.coverUrl = res?.url || ''
  } catch { /* interceptor */ }
}

async function loadRooms() {
  const data = await getRoomList()
  rooms.value = Array.isArray(data?.list) ? data.list : []
}

function handleEdit(row) { router.push(`/merchant/rooms/${row.id}/edit`) }
function handleSeats(row) { router.push(`/merchant/rooms/${row.id}/seats`) }

function handleToggle(row) {
  const action = row.status === 1 ? '关闭' : '开放'
  ElMessageBox.confirm(`确定要${action}「${row.title}」吗？`, '确认', { type: 'warning' })
    .then(async () => {
      await toggleRoomStatus(row.id)
      ElMessage.success(`已${action}`)
      await loadRooms()
    })
    .catch(() => {})
}

async function handleCreateSubmit() {
  const valid = await createRef.value?.validate().catch(() => false)
  if (!valid) return
  if (!createForm.value.timeSlots.some(s => s.start && s.end)) {
    return ElMessage.warning('请至少配置一个有效时段')
  }
  createSubmitting.value = true
  try {
    await createRoom({
      title: createForm.value.title,
      rules: createForm.value.rules,
      coverUrl: createForm.value.coverUrl,
      priceNote: createForm.value.priceNote,
      timeSlots: createForm.value.timeSlots,
    })
    ElMessage.success('自习室创建成功')
    showCreate.value = false
    createForm.value = {
      title: '', coverUrl: '', rules: '', priceNote: '',
      timeSlots: [{ start: '08:00', end: '12:00' }, { start: '14:00', end: '22:00' }],
    }
    await loadRooms()
  } finally {
    createSubmitting.value = false
  }
}

onMounted(() => { loadRooms().catch(() => {}) })
</script>

<style lang="scss" scoped>
.time-slot-row { display: flex; align-items: center; margin-bottom: 8px; }
.room-uploader {
  :deep(.el-upload) {
    border: 1px dashed #d9d9d9; border-radius: 6px; cursor: pointer; overflow: hidden;
    &:hover { border-color: #409eff; }
  }
}
.room-cover-preview { width: 200px; height: 120px; object-fit: cover; }
.room-cover-placeholder {
  width: 200px; height: 120px; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 6px; color: #909399;
  font-size: 13px; background: #fafafa;
}
</style>
