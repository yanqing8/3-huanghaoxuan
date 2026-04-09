<template>
  <div>
    <div class="page-header">
      <h2>商家管理</h2>
      <el-button type="primary" @click="showCreate = true">
        <el-icon><Plus /></el-icon>新建商家
      </el-button>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="search"
        placeholder="搜索商家名称/账号"
        clearable
        style="width: 260px"
        :prefix-icon="Search"
        @clear="onSearchChange"
      />
      <el-select v-model="statusFilter" placeholder="状态" clearable style="width: 120px" @change="onFilterChange">
        <el-option label="正常" value="normal" />
        <el-option label="冻结" value="frozen" />
      </el-select>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="merchants" stripe>
        <el-table-column prop="name" label="商家名称" min-width="160" />
        <el-table-column prop="account" label="登录账号" width="140" />
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column prop="phone" label="手机" width="130" />
        <el-table-column prop="shopCount" label="店铺数" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === '正常' ? 'success' : 'danger'" size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="开通日期" width="120" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleView(row)">
              查看
            </el-button>
            <el-button
              link
              :type="row.status === '正常' ? 'danger' : 'success'"
              size="small"
              @click="handleToggle(row)"
            >
              {{ row.status === '正常' ? '冻结' : '解冻' }}
            </el-button>
            <el-button link type="warning" size="small" @click="handleResetPwd(row)">
              重置密码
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
          @current-change="loadMerchants"
        />
      </div>
    </div>

    <!-- 新建商家 Dialog -->
    <el-dialog v-model="showCreate" title="新建商家" width="520px" destroy-on-close>
      <el-form :model="createForm" :rules="createRules" ref="createRef" label-width="100px">
        <el-form-item label="商家名称" prop="name">
          <el-input v-model="createForm.name" placeholder="如：学海书院" />
        </el-form-item>
        <el-form-item label="登录账号" prop="account">
          <el-input v-model="createForm.account" placeholder="商家登录使用的账号" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="createForm.password" type="password" show-password placeholder="首次登录将强制修改" />
        </el-form-item>
        <el-form-item label="联系人" prop="contact">
          <el-input v-model="createForm.contact" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="createForm.phone" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" :loading="createSubmitting" @click="handleCreate">确认创建</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码 Dialog -->
    <el-dialog v-model="showResetPwd" title="重置商家密码" width="420px" destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 16px">
        将为商家 <strong>{{ resetTarget?.name }}</strong> 重置登录密码
      </el-alert>
      <el-form label-width="90px">
        <el-form-item label="新密码">
          <el-input v-model="newPwd" type="password" show-password placeholder="设置新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showResetPwd = false">取消</el-button>
        <el-button type="primary" :loading="resetSubmitting" @click="doResetPwd">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getMerchantList,
  createMerchant,
  freezeMerchant,
  unfreezeMerchant,
  resetMerchantPassword,
} from '@/api/merchant'

const search = ref('')
const statusFilter = ref('')
const page = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)
const showCreate = ref(false)
const showResetPwd = ref(false)
const resetTarget = ref(null)
const newPwd = ref('')
const createRef = ref(null)
const createSubmitting = ref(false)
const resetSubmitting = ref(false)

const createForm = ref({
  name: '',
  account: '',
  password: '',
  contact: '',
  phone: '',
  remark: '',
})

const createRules = {
  name: [{ required: true, message: '请输入商家名称', trigger: 'blur' }],
  account: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' },
  ],
  contact: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
}

const merchants = ref([])

let searchTimer = null
function onSearchChange() {
  page.value = 1
  loadMerchants()
}

function onFilterChange() {
  page.value = 1
  loadMerchants()
}

watch(search, () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    page.value = 1
    loadMerchants()
  }, 400)
})

async function loadMerchants() {
  loading.value = true
  try {
    const res = await getMerchantList({
      search: search.value || undefined,
      status: statusFilter.value || undefined,
      page: page.value,
      size: pageSize,
    })
    merchants.value = res.list ?? []
    total.value = res.total ?? 0
  } finally {
    loading.value = false
  }
}

onMounted(loadMerchants)

function handleView(row) {
  ElMessage.info('查看商家：' + row.name)
}

function handleToggle(row) {
  const action = row.status === '正常' ? '冻结' : '解冻'
  ElMessageBox.confirm(`确定要${action}商家「${row.name}」吗？`, '确认操作', {
    confirmButtonText: action,
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    if (row.status === '正常') {
      await freezeMerchant(row.id)
    } else {
      await unfreezeMerchant(row.id)
    }
    ElMessage.success(`已${action}`)
    await loadMerchants()
  }).catch(() => {})
}

function handleResetPwd(row) {
  resetTarget.value = row
  newPwd.value = ''
  showResetPwd.value = true
}

async function doResetPwd() {
  if (!newPwd.value || newPwd.value.length < 6) {
    ElMessage.warning('密码至少6位')
    return
  }
  if (!resetTarget.value?.id) return
  resetSubmitting.value = true
  try {
    await resetMerchantPassword(resetTarget.value.id, { newPassword: newPwd.value })
    ElMessage.success('密码已重置')
    showResetPwd.value = false
  } finally {
    resetSubmitting.value = false
  }
}

async function handleCreate() {
  const valid = await createRef.value?.validate().catch(() => false)
  if (!valid) return
  createSubmitting.value = true
  try {
    await createMerchant({
      name: createForm.value.name,
      account: createForm.value.account,
      password: createForm.value.password,
      contact: createForm.value.contact,
      phone: createForm.value.phone,
      remark: createForm.value.remark || '',
    })
    ElMessage.success('商家创建成功')
    showCreate.value = false
    createForm.value = {
      name: '',
      account: '',
      password: '',
      contact: '',
      phone: '',
      remark: '',
    }
    page.value = 1
    await loadMerchants()
  } finally {
    createSubmitting.value = false
  }
}
</script>
