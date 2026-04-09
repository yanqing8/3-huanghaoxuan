<template>
  <div>
    <div class="page-header">
      <h2>操作日志</h2>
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
      <el-select v-model="operatorType" placeholder="操作人类型" clearable style="width: 130px">
        <el-option label="管理员" value="admin" />
        <el-option label="商家" value="merchant" />
      </el-select>
      <el-input v-model="search" placeholder="操作人/操作内容" clearable style="width: 200px" />
      <el-button type="primary" @click="handleQuery">查询</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="logs" stripe>
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="role" label="角色" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.role === '管理员' ? 'danger' : ''" size="small">
              {{ row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="100" />
        <el-table-column prop="action" label="操作" min-width="200" />
        <el-table-column prop="ip" label="IP 地址" width="140" />
        <el-table-column prop="result" label="结果" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small">
              {{ row.result }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadLogs"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import http from '@/api/index'

const search = ref('')
const dateRange = ref([])
const operatorType = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(false)

const logs = ref([])

function buildParams() {
  const params = {
    search: search.value || undefined,
    operatorType: operatorType.value || undefined,
    page: page.value,
    size: pageSize,
  }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  return params
}

async function loadLogs() {
  loading.value = true
  try {
    const res = await http.get('/admin/logs', { params: buildParams() })
    logs.value = res.list ?? []
    total.value = res.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  page.value = 1
  loadLogs()
}

onMounted(loadLogs)
</script>
