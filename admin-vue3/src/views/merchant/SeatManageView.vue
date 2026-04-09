<template>
  <div>
    <div class="page-header">
      <h2>座位管理 — {{ roomTitle }}</h2>
      <div style="display: flex; gap: 12px;">
        <el-button type="primary" @click="showBatch = true">
          <el-icon><Plus /></el-icon>批量生成
        </el-button>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <div class="table-card" v-loading="pageLoading">
      <div class="seat-grid">
        <div
          v-for="seat in seats"
          :key="seat.id"
          class="seat-item"
          :class="{ disabled: !seat.enabled }"
        >
          <div class="seat-label">{{ seat.label }}</div>
          <div class="seat-actions">
            <el-switch
              v-model="seat.enabled"
              size="small"
              :active-text="seat.enabled ? '启用' : '禁用'"
              @change="handleToggle(seat)"
            />
          </div>
        </div>
      </div>

      <div v-if="seats.length === 0" class="empty-block">
        暂无座位，请点击「批量生成」
      </div>
    </div>

    <!-- 批量生成 Dialog -->
    <el-dialog v-model="showBatch" title="批量生成座位" width="420px" destroy-on-close>
      <el-form :model="batchForm" label-width="100px">
        <el-form-item label="编号前缀">
          <el-input v-model="batchForm.prefix" placeholder="如 A、B、VIP" style="width: 120px" />
        </el-form-item>
        <el-form-item label="起始编号">
          <el-input-number v-model="batchForm.startNum" :min="1" :max="999" />
        </el-form-item>
        <el-form-item label="生成数量">
          <el-input-number v-model="batchForm.count" :min="1" :max="200" />
        </el-form-item>
      </el-form>
      <div class="batch-preview">
        预览：{{ previewLabels }}
      </div>
      <template #footer>
        <el-button @click="showBatch = false">取消</el-button>
        <el-button type="primary" :loading="batchSubmitting" @click="handleBatchCreate">生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getSeatList, batchCreateSeats, toggleSeat } from '@/api/study'

const route = useRoute()
const roomTitle = ref('')
const showBatch = ref(false)
const pageLoading = ref(false)
const batchSubmitting = ref(false)

const seats = ref([])

const batchForm = ref({
  prefix: 'A',
  startNum: 1,
  count: 10,
})

const previewLabels = computed(() => {
  const arr = []
  for (let i = 0; i < Math.min(batchForm.value.count, 5); i++) {
    const num = batchForm.value.startNum + i
    arr.push(batchForm.value.prefix + String(num).padStart(2, '0'))
  }
  if (batchForm.value.count > 5) arr.push('...')
  return arr.join('、')
})

async function handleToggle(seat) {
  const id = route.params.id
  if (!id || !seat?.id) return
  const wantEnabled = seat.enabled
  try {
    await toggleSeat(id, seat.id)
    ElMessage.success(`座位 ${seat.label} 已${wantEnabled ? '启用' : '禁用'}`)
  } catch {
    seat.enabled = !wantEnabled
  }
}

async function loadSeats() {
  const id = route.params.id
  if (!id) return
  pageLoading.value = true
  try {
    const data = await getSeatList(id)
    roomTitle.value = data.roomTitle ?? ''
    seats.value = (Array.isArray(data.list) ? data.list : []).map((s) => ({
      id: s.id,
      label: s.label,
      enabled: !!s.enabled,
    }))
  } finally {
    pageLoading.value = false
  }
}

async function handleBatchCreate() {
  const id = route.params.id
  if (!id) return
  batchSubmitting.value = true
  try {
    await batchCreateSeats(id, {
      prefix: batchForm.value.prefix,
      startNum: batchForm.value.startNum,
      count: batchForm.value.count,
    })
    ElMessage.success(`已生成 ${batchForm.value.count} 个座位`)
    showBatch.value = false
    await loadSeats()
  } finally {
    batchSubmitting.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    loadSeats().catch(() => {})
  },
)

onMounted(() => {
  loadSeats().catch(() => {})
})
</script>

<style lang="scss" scoped>
.seat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
}

.seat-item {
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
  border-radius: 8px;
  padding: 16px;
  text-align: center;
  transition: all 0.2s;

  &.disabled {
    background: #f4f4f5;
    border-color: #e9e9eb;
    opacity: 0.6;
  }
}

.seat-label {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 8px;
}

.seat-actions {
  display: flex;
  justify-content: center;
}

.batch-preview {
  background: #f5f7fa;
  border-radius: 6px;
  padding: 12px 16px;
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
}
</style>
