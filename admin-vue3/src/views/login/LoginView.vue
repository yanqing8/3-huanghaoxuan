<template>
  <div class="login-page">
    <div class="login-bg">
      <div class="bg-shape shape-1"></div>
      <div class="bg-shape shape-2"></div>
      <div class="bg-shape shape-3"></div>
    </div>

    <div class="login-container">
      <div class="login-brand">
        <div class="brand-icon">
          <el-icon :size="32"><Reading /></el-icon>
        </div>
        <h1>自习室预约管理平台</h1>
        <p>Study Room Booking Management</p>
      </div>

      <el-card class="login-card" shadow="always">
        <el-tabs v-model="activeTab" class="login-tabs" stretch>
          <el-tab-pane label="商家登录" name="merchant" />
          <el-tab-pane label="系统管理" name="admin" />
        </el-tabs>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          size="large"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入账号"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              class="login-btn"
              @click="handleLogin"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <div class="login-footer">
        <span>&copy; 2026 自习室预约系统</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, shallowRef } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, Reading } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { login } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const authStore = useAuthStore()

const formRef = ref(null)
const activeTab = ref('merchant')
const loading = ref(false)

const form = ref({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await login({
      username: form.value.username,
      password: form.value.password,
      role: activeTab.value,
    })
    authStore.setAuth(res.token, res.role, form.value.username, res.mustChangePwd)
    ElMessage.success('登录成功')
    if (res.role === 'merchant' && res.mustChangePwd) {
      ElMessage.warning('首次登录，请先修改初始密码')
      router.push('/merchant/password')
    } else {
      router.push(res.role === 'admin' ? '/admin' : '/merchant')
    }
  } catch {
    // error handled by interceptor
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  position: relative;
  overflow: hidden;
}

.login-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.bg-shape {
  position: absolute;
  border-radius: 50%;
  opacity: 0.08;
  background: #fff;

  &.shape-1 { width: 600px; height: 600px; top: -200px; right: -100px; }
  &.shape-2 { width: 400px; height: 400px; bottom: -100px; left: -80px; }
  &.shape-3 { width: 200px; height: 200px; top: 40%; left: 50%; }
}

.login-container {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
  padding: 0 20px;
}

.login-brand {
  text-align: center;
  margin-bottom: 32px;
  color: #fff;

  .brand-icon {
    width: 64px;
    height: 64px;
    margin: 0 auto 16px;
    background: rgba(255, 255, 255, 0.2);
    border-radius: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
    backdrop-filter: blur(10px);
  }

  h1 {
    font-size: 26px;
    font-weight: 700;
    letter-spacing: 2px;
  }

  p {
    margin-top: 8px;
    font-size: 13px;
    opacity: 0.7;
    letter-spacing: 1px;
  }
}

.login-card {
  border-radius: 16px;
  border: none;

  :deep(.el-card__body) {
    padding: 28px 32px 16px;
  }
}

.login-tabs {
  margin-bottom: 8px;

  :deep(.el-tabs__item) {
    font-size: 15px;
    font-weight: 500;
  }
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  border-radius: 8px;
  letter-spacing: 4px;
}

.login-footer {
  text-align: center;
  margin-top: 24px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
}
</style>
