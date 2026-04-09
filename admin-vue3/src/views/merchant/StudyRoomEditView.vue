<template>
  <div>
    <div class="page-header">
      <h2>编辑自习室</h2>
      <el-button @click="$router.back()">返回列表</el-button>
    </div>

    <div class="form-card" v-loading="loading">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" size="large">
        <el-form-item label="自习室名称" prop="title">
          <el-input v-model="form.title" />
        </el-form-item>

        <el-form-item label="封面图">
          <el-upload
            class="room-uploader"
            :show-file-list="false"
            action="#"
            :auto-upload="false"
            :on-change="handleCover"
          >
            <img v-if="form.coverUrl" :src="fixUrl(form.coverUrl)" class="room-cover-preview" />
            <div v-else class="room-cover-placeholder">
              <el-icon><Plus /></el-icon>上传封面
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item label="规则说明">
          <el-input v-model="form.rules" type="textarea" :rows="4" />
        </el-form-item>

        <el-form-item label="费用说明">
          <el-input v-model="form.priceNote" placeholder="如：10元/小时（到店支付）" />
        </el-form-item>

        <el-divider content-position="left">每日时段配置</el-divider>

        <el-form-item>
          <el-alert type="info" :closable="false" show-icon>
            配置每天开放的时段，所有日期默认均可预约（自习室下架后暂停预约）
          </el-alert>
        </el-form-item>

        <el-form-item label="时段列表">
          <div v-for="(slot, idx) in form.timeSlots" :key="idx" class="time-slot-row">
            <el-time-picker v-model="slot.start" format="HH:mm" value-format="HH:mm" placeholder="开始" style="width: 130px" />
            <span style="margin: 0 8px;">—</span>
            <el-time-picker v-model="slot.end" format="HH:mm" value-format="HH:mm" placeholder="结束" style="width: 130px" />
            <el-button link type="danger" @click="form.timeSlots.splice(idx, 1)" style="margin-left: 8px;">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
          <el-button size="small" @click="form.timeSlots.push({ start: '', end: '' })">
            + 添加时段
          </el-button>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" :loading="saving" @click="handleSave">保存修改</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRoomDetail, updateRoom } from '@/api/study'
import { uploadImage } from '@/api/shop'
import { fixUrl } from '@/utils/url'

const route = useRoute()
const formRef = ref(null)
const loading = ref(false)
const saving = ref(false)

const form = ref({
  title: '',
  coverUrl: '',
  rules: '',
  priceNote: '',
  timeSlots: [],
})

const rules = {
  title: [{ required: true, message: '请输入名称', trigger: 'blur' }],
}

async function handleCover(file) {
  if (!file?.raw) return
  try {
    const res = await uploadImage(file.raw)
    form.value.coverUrl = res?.url || ''
  } catch { /* interceptor */ }
}

async function loadRoom() {
  const id = route.params.id
  if (!id) return
  loading.value = true
  try {
    const data = await getRoomDetail(id)
    const slots = Array.isArray(data.timeSlots) && data.timeSlots.length
      ? data.timeSlots.map((s) => ({ start: s.start ?? '', end: s.end ?? '' }))
      : [{ start: '', end: '' }]
    form.value = {
      title: data.title ?? '',
      coverUrl: data.coverUrl ?? '',
      rules: data.rules ?? '',
      priceNote: data.priceNote ?? '',
      timeSlots: slots,
    }
  } catch {
    form.value = { title: '', coverUrl: '', rules: '', priceNote: '', timeSlots: [{ start: '', end: '' }] }
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (!form.value.timeSlots.some(s => s.start && s.end)) {
    return ElMessage.warning('请至少配置一个有效时段')
  }
  const id = route.params.id
  if (!id) return
  saving.value = true
  try {
    await updateRoom(id, {
      title: form.value.title,
      rules: form.value.rules,
      coverUrl: form.value.coverUrl,
      priceNote: form.value.priceNote,
      timeSlots: form.value.timeSlots,
    })
    ElMessage.success('自习室信息已更新')
  } finally {
    saving.value = false
  }
}

watch(() => route.params.id, () => { loadRoom().catch(() => {}) })
onMounted(() => { loadRoom().catch(() => {}) })
</script>

<style lang="scss" scoped>
.time-slot-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.room-uploader {
  :deep(.el-upload) {
    border: 1px dashed #d9d9d9;
    border-radius: 6px;
    cursor: pointer;
    overflow: hidden;
    &:hover { border-color: #409eff; }
  }
}

.room-cover-preview { width: 200px; height: 120px; object-fit: cover; }
.room-cover-placeholder {
  width: 200px; height: 120px;
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; gap: 6px; color: #909399; font-size: 13px; background: #fafafa;
}
</style>
