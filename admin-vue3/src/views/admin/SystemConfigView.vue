<template>
  <div>
    <div class="page-header">
      <h2>系统配置</h2>
    </div>

    <div class="form-card" v-loading="pageLoading">
      <el-form :model="config" label-width="160px" size="large">
        <el-divider content-position="left">预约规则</el-divider>

        <el-form-item label="最短预约时长(分钟)">
          <el-input-number v-model="config.minDuration" :min="10" :max="480" :step="10" />
        </el-form-item>

        <el-form-item label="最长预约时长(分钟)">
          <el-input-number v-model="config.maxDuration" :min="30" :max="1440" :step="30" />
        </el-form-item>

        <el-form-item label="可提前预约天数">
          <el-input-number v-model="config.advanceDays" :min="1" :max="30" />
        </el-form-item>

        <el-form-item label="取消截止时间(分钟)">
          <el-input-number v-model="config.cancelBeforeMinutes" :min="0" :max="1440" :step="30" />
          <div class="form-tip">预约开始前多少分钟不允许取消，0 表示随时可取消</div>
        </el-form-item>

        <el-divider content-position="left">支付登记</el-divider>

        <el-form-item label="核销时支付必填">
          <el-switch v-model="config.paymentRequired" />
          <div class="form-tip">开启后商家核销时必须填写支付信息</div>
        </el-form-item>

        <el-form-item label="支付方式选项">
          <el-tag
            v-for="(item, idx) in config.paymentMethods"
            :key="idx"
            closable
            size="large"
            style="margin-right: 8px; margin-bottom: 6px;"
            @close="config.paymentMethods.splice(idx, 1)"
          >
            {{ item }}
          </el-tag>
          <el-input
            v-if="showMethodInput"
            ref="methodInputRef"
            v-model="newMethod"
            size="small"
            style="width: 120px"
            @keyup.enter="addMethod"
            @blur="addMethod"
          />
          <el-button v-else size="small" @click="showMethodInput = true">
            + 添加
          </el-button>
        </el-form-item>

        <el-divider content-position="left">平台信息</el-divider>

        <el-form-item label="平台公告">
          <el-input v-model="config.announcement" type="textarea" :rows="3" placeholder="平台公告内容（可为空）" />
        </el-form-item>

        <el-form-item label="联系地址">
          <el-input v-model="config.address" placeholder="平台联系地址" />
        </el-form-item>

        <el-form-item label="联系电话">
          <el-input v-model="config.phone" placeholder="平台联系电话" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" :loading="saving" @click="handleSave">保存配置</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getSystemConfig, saveSystemConfig } from '@/api/config'

const pageLoading = ref(false)
const saving = ref(false)
const showMethodInput = ref(false)
const newMethod = ref('')
const methodInputRef = ref(null)

const config = ref({
  minDuration: 30,
  maxDuration: 480,
  advanceDays: 7,
  cancelBeforeMinutes: 60,
  paymentRequired: false,
  paymentMethods: ['现金', '个人微信', '个人支付宝', '对公转账', '未付', '免单'],
  announcement: '',
  address: '',
  phone: '',
})

async function loadConfig() {
  pageLoading.value = true
  try {
    const res = await getSystemConfig()
    const data = typeof res === 'string' ? JSON.parse(res) : res
    Object.assign(config.value, data)
  } catch {
    // use defaults
  } finally {
    pageLoading.value = false
  }
}

function addMethod() {
  if (newMethod.value.trim()) {
    config.value.paymentMethods.push(newMethod.value.trim())
  }
  newMethod.value = ''
  showMethodInput.value = false
}

async function handleSave() {
  saving.value = true
  try {
    await saveSystemConfig(config.value)
    ElMessage.success('配置已保存')
  } finally {
    saving.value = false
  }
}

onMounted(loadConfig)
</script>

<style lang="scss" scoped>
.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  line-height: 1.4;
}
</style>
