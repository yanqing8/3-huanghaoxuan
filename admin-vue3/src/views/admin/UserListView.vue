<template>
  <div>
    <div class="page-header">
      <h2>用户查询</h2>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="search"
        placeholder="搜索用户姓名/手机号"
        clearable
        style="width: 260px"
        :prefix-icon="Search"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column prop="name" label="姓名" width="140" />
        <el-table-column prop="mobile" label="手机号" width="150">
          <template #default="{ row }">
            {{ maskPhone(row.mobile) }}
          </template>
        </el-table-column>
        <el-table-column prop="registerTime" label="注册时间" min-width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleDetail(row)">
              详情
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
          @current-change="loadUsers"
        />
      </div>
    </div>

    <!-- 用户详情 Drawer -->
    <el-drawer v-model="showDetail" title="用户详情" size="420px">
      <div v-loading="detailLoading" style="min-height: 120px">
        <el-descriptions v-if="currentUser" :column="1" border>
          <el-descriptions-item label="姓名">{{ currentUser.name }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ maskPhone(currentUser.mobile) }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ currentUser.registerTime }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getUserList, getUserDetail } from '@/api/user'

const search = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(false)
const showDetail = ref(false)
const currentUser = ref(null)
const detailLoading = ref(false)

const users = ref([])

function maskPhone(phone) {
  if (!phone || phone.length < 7) return phone
  return phone.substring(0, 3) + '****' + phone.substring(7)
}

async function loadUsers() {
  loading.value = true
  try {
    const res = await getUserList({
      search: search.value || undefined,
      page: page.value,
      size: pageSize,
    })
    users.value = res.list ?? []
    total.value = res.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadUsers()
}

async function handleDetail(row) {
  showDetail.value = true
  currentUser.value = null
  detailLoading.value = true
  try {
    const data = await getUserDetail(row.id)
    currentUser.value = data
    if (!data) {
      ElMessage.warning('未找到该用户')
      showDetail.value = false
    }
  } finally {
    detailLoading.value = false
  }
}

onMounted(loadUsers)
</script>
