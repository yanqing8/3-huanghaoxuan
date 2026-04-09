<template>
  <div>
    <div class="page-header">
      <h2>店铺设置</h2>
    </div>

    <div class="form-card">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" size="large">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" placeholder="如：学海书院（高新店）" />
        </el-form-item>

        <el-form-item label="店铺封面">
          <el-upload
            class="cover-uploader"
            :show-file-list="false"
            action="#"
            :auto-upload="false"
            :on-change="handleCoverChange"
          >
            <img v-if="form.coverUrl" :src="fixUrl(form.coverUrl)" class="cover-preview" />
            <div v-else class="cover-placeholder">
              <el-icon :size="32"><Plus /></el-icon>
              <span>上传封面</span>
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item label="营业状态">
          <el-radio-group v-model="form.open">
            <el-radio :value="true">营业中</el-radio>
            <el-radio :value="false">暂停新约</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="店铺简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" placeholder="介绍店铺特色、设施等" />
        </el-form-item>

        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" placeholder="顾客联系电话" />
        </el-form-item>

        <el-divider content-position="left">地址与定位（用于 LBS）</el-divider>

        <el-form-item label="地图选点">
          <el-button type="primary" plain @click="openMapPicker">
            <el-icon><Location /></el-icon>打开地图选点
          </el-button>
          <span v-if="form.address" class="picked-hint">
            已选：{{ form.address }}
          </span>
        </el-form-item>

        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" placeholder="如：成都市高新区天府大道1号">
            <template #append>
              <el-button @click="searchAddress" :icon="Search">搜索定位</el-button>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="经度" prop="longitude">
          <el-input-number v-model="form.longitude" :precision="6" :step="0.001" controls-position="right" style="width: 200px" />
        </el-form-item>

        <el-form-item label="纬度" prop="latitude">
          <el-input-number v-model="form.latitude" :precision="6" :step="0.001" controls-position="right" style="width: 200px" />
        </el-form-item>

        <!-- 地图预览 -->
        <el-form-item v-if="form.latitude && form.longitude">
          <div class="map-preview-wrap">
            <div id="mapPreview" class="map-preview"></div>
          </div>
        </el-form-item>

        <el-form-item label="费用说明">
          <el-input v-model="form.priceNote" type="textarea" :rows="2" placeholder="参考价格或费用说明，如「10元/小时，到店支付」" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" @click="handleSave">保存店铺信息</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 地图选点弹窗 -->
    <el-dialog
      v-model="showMapDialog"
      title="地图选点"
      width="800px"
      destroy-on-close
      @opened="initPickerMap"
    >
      <div class="map-search-bar">
        <el-input
          v-model="mapSearchKey"
          placeholder="搜索地点，如「怀化学院」"
          clearable
          @keyup.enter="doMapSearch"
        >
          <template #append>
            <el-button @click="doMapSearch">搜索</el-button>
          </template>
        </el-input>
      </div>

      <div class="map-search-results" v-if="mapSearchResults.length > 0">
        <div
          v-for="(item, idx) in mapSearchResults"
          :key="idx"
          class="map-search-item"
          @click="selectSearchResult(item)"
        >
          <div class="search-item-title">{{ item.title }}</div>
          <div class="search-item-addr">{{ item.address }}</div>
        </div>
      </div>

      <div id="mapPicker" class="map-picker"></div>

      <div class="map-picked-info" v-if="pickedLocation.address">
        <el-icon color="#67c23a"><CircleCheckFilled /></el-icon>
        <span>{{ pickedLocation.address }}</span>
        <span class="coord-text">（{{ pickedLocation.lat?.toFixed(6) }}, {{ pickedLocation.lng?.toFixed(6) }}）</span>
      </div>

      <template #footer>
        <el-button @click="showMapDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!pickedLocation.lat" @click="confirmMapPick">
          确认选点
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Location, CircleCheckFilled } from '@element-plus/icons-vue'
import { getShopInfo, saveShop, uploadImage } from '@/api/shop'
import { fixUrl } from '@/utils/url'
import http from '@/api'

const TMAP_KEY = 'QBHBZ-J2BCV-MBRPY-5M4JB-RG2NQ-NCB7Z'

const formRef = ref(null)

const form = ref({
  name: '',
  coverUrl: '',
  open: true,
  intro: '',
  phone: '',
  address: '',
  longitude: undefined,
  latitude: undefined,
  priceNote: '',
})

const rules = {
  name: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  longitude: [{ required: true, message: '请输入经度', trigger: 'blur' }],
  latitude: [{ required: true, message: '请输入纬度', trigger: 'blur' }],
}

// ---- 地图选点 ----
const showMapDialog = ref(false)
const mapSearchKey = ref('')
const mapSearchResults = ref([])
const pickedLocation = ref({ lat: null, lng: null, address: '' })

let pickerMap = null
let pickerMarker = null
let previewMap = null
let previewMarker = null

function ensureMapScript() {
  return new Promise((resolve, reject) => {
    if (window.TMap) return resolve()
    if (document.getElementById('tmap-gl-script')) {
      const check = setInterval(() => {
        if (window.TMap) { clearInterval(check); resolve() }
      }, 100)
      return
    }
    const s = document.createElement('script')
    s.id = 'tmap-gl-script'
    s.src = `https://map.qq.com/api/gljs?v=1.exp&key=${TMAP_KEY}`
    s.onload = () => {
      const wait = setInterval(() => {
        if (window.TMap) { clearInterval(wait); resolve() }
      }, 100)
    }
    s.onerror = reject
    document.head.appendChild(s)
  })
}

function openMapPicker() {
  pickedLocation.value = { lat: null, lng: null, address: '' }
  mapSearchKey.value = ''
  mapSearchResults.value = []
  showMapDialog.value = true
}

async function initPickerMap() {
  await ensureMapScript()
  await nextTick()

  const center = new TMap.LatLng(
    form.value.latitude || 27.5494,
    form.value.longitude || 109.9594
  )

  pickerMap = new TMap.Map('mapPicker', {
    center,
    zoom: 15,
  })

  pickerMarker = new TMap.MultiMarker({
    map: pickerMap,
    geometries: form.value.latitude ? [{
      id: 'picked',
      position: center,
    }] : [],
  })

  pickerMap.on('click', (e) => {
    const pos = e.latLng
    pickerMarker.setGeometries([{ id: 'picked', position: pos }])
    reverseGeocode(pos.lat, pos.lng)
  })
}

async function reverseGeocode(lat, lng) {
  try {
    const res = await http.get('/web/map/reverse-geocode', { params: { lat, lng } })
    pickedLocation.value = {
      lat,
      lng,
      address: res?.result?.address || `${lat.toFixed(6)}, ${lng.toFixed(6)}`,
    }
  } catch {
    pickedLocation.value = { lat, lng, address: `${lat.toFixed(6)}, ${lng.toFixed(6)}` }
  }
}

async function doMapSearch() {
  if (!mapSearchKey.value.trim()) return
  try {
    const center = pickerMap?.getCenter()
    const res = await http.get('/web/map/search', {
      params: {
        keyword: mapSearchKey.value,
        lat: center?.lat || 27.5494,
        lng: center?.lng || 109.9594,
        radius: 50000,
      },
    })
    mapSearchResults.value = (res?.data || []).slice(0, 8).map(p => ({
      title: p.title,
      address: p.address,
      lat: p.location.lat,
      lng: p.location.lng,
    }))
  } catch {
    ElMessage.warning('搜索失败，请重试')
  }
}

function selectSearchResult(item) {
  const pos = new TMap.LatLng(item.lat, item.lng)
  pickerMap.setCenter(pos)
  pickerMap.setZoom(17)
  pickerMarker.setGeometries([{ id: 'picked', position: pos }])
  pickedLocation.value = { lat: item.lat, lng: item.lng, address: item.address || item.title }
  mapSearchResults.value = []
}

function confirmMapPick() {
  if (!pickedLocation.value.lat) return
  form.value.latitude = pickedLocation.value.lat
  form.value.longitude = pickedLocation.value.lng
  form.value.address = pickedLocation.value.address
  showMapDialog.value = false
  nextTick(() => renderPreviewMap())
}

async function searchAddress() {
  if (!form.value.address?.trim()) return
  try {
    const res = await http.get('/web/map/geocode', { params: { address: form.value.address } })
    if (res?.result?.location) {
      form.value.latitude = res.result.location.lat
      form.value.longitude = res.result.location.lng
      ElMessage.success('定位成功')
      nextTick(() => renderPreviewMap())
    } else {
      ElMessage.warning('未找到该地址')
    }
  } catch {
    ElMessage.warning('地址搜索失败')
  }
}

async function renderPreviewMap() {
  if (!form.value.latitude || !form.value.longitude) return
  await ensureMapScript()
  await nextTick()
  const el = document.getElementById('mapPreview')
  if (!el) return
  const center = new TMap.LatLng(form.value.latitude, form.value.longitude)
  previewMap = new TMap.Map('mapPreview', { center, zoom: 16, draggable: false, scrollable: false })
  previewMarker = new TMap.MultiMarker({
    map: previewMap,
    geometries: [{ id: 'shop', position: center }],
  })
}

// ---- 原有逻辑 ----
async function handleCoverChange(file) {
  if (!file?.raw) return
  try {
    const res = await uploadImage(file.raw)
    form.value.coverUrl = res?.url || ''
  } catch {
    // interceptor 已提示
  }
}

async function loadShop() {
  const data = await getShopInfo()
  form.value = {
    name: data.name ?? '',
    coverUrl: data.coverUrl ?? '',
    open: data.open !== false,
    intro: data.intro ?? '',
    phone: data.phone ?? '',
    address: data.address ?? '',
    longitude: data.longitude != null ? Number(data.longitude) : undefined,
    latitude: data.latitude != null ? Number(data.latitude) : undefined,
    priceNote: data.priceNote ?? '',
  }
  nextTick(() => renderPreviewMap())
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  await saveShop({
    name: form.value.name,
    coverUrl: form.value.coverUrl,
    open: form.value.open,
    intro: form.value.intro,
    phone: form.value.phone,
    address: form.value.address,
    longitude: form.value.longitude,
    latitude: form.value.latitude,
    priceNote: form.value.priceNote,
  })
  ElMessage.success('店铺信息已保存')
}

onMounted(() => {
  loadShop().catch(() => {})
})
</script>

<style lang="scss" scoped>
.cover-uploader {
  :deep(.el-upload) {
    border: 1px dashed #d9d9d9;
    border-radius: 8px;
    cursor: pointer;
    overflow: hidden;
    transition: border-color 0.2s;

    &:hover {
      border-color: #409eff;
    }
  }
}

.cover-preview {
  width: 280px;
  height: 160px;
  object-fit: cover;
  display: block;
}

.cover-placeholder {
  width: 280px;
  height: 160px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #909399;
  background: #fafafa;

  span {
    font-size: 13px;
  }
}

.picked-hint {
  margin-left: 12px;
  color: #67c23a;
  font-size: 13px;
}

.map-preview-wrap {
  width: 100%;
}

.map-preview {
  width: 100%;
  height: 240px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.map-picker {
  width: 100%;
  height: 420px;
  border-radius: 8px;
  margin-top: 12px;
}

.map-search-bar {
  margin-bottom: 0;
}

.map-search-results {
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  margin-top: 8px;
}

.map-search-item {
  padding: 8px 12px;
  cursor: pointer;
  border-bottom: 1px solid #f2f3f5;
  transition: background 0.15s;

  &:hover {
    background: #ecf5ff;
  }

  &:last-child {
    border-bottom: none;
  }
}

.search-item-title {
  font-size: 14px;
  color: #303133;
}

.search-item-addr {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.map-picked-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 8px 12px;
  background: #f0f9eb;
  border-radius: 6px;
  font-size: 13px;
  color: #606266;

  .coord-text {
    color: #909399;
    font-size: 12px;
  }
}
</style>
