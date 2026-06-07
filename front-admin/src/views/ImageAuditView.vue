<template>
  <div class="image-audit">
    <div class="page-header">
      <h2>图片审核管理</h2>
    </div>

    <!-- Search Filters -->
    <el-card class="filter-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="图片标题:">
          <el-input
            v-model="searchForm.title"
            placeholder="请输入图片标题"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="审核状态:">
          <el-select v-model="searchForm.auditStatus" clearable placeholder="请选择审核状态" style="width: 120px">
            <el-option label="待审核" :value="0" />
            <el-option label="审核通过" :value="1" />
            <el-option label="审核驳回" :value="2" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="上传用户ID:">
          <el-input
            v-model="searchForm.userId"
            placeholder="请输入用户ID"
            clearable
            style="width: 150px"
          />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="searchImages" :loading="loading">
            搜索
          </el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Image Table -->
    <el-card class="table-card">
      <el-table
        :data="imageList"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="imageId" label="ID" width="60" />
        
        <el-table-column label="图" width="80">
          <template #default="scope">
            <el-image
              style="width: 60px; height: 60px"
              :src="scope.row.thumbUrl"
              :preview-src-list="[scope.row.thumbUrl]"
              fit="cover"
              :preview-teleported="true"
            >
              <template #error>
                <div class="image-slot">
                  <el-icon><Picture /></el-icon>
                </div>
              </template>
            </el-image>
          </template>
        </el-table-column>
        
        <el-table-column prop="title" label="标题" width="110" show-overflow-tooltip />
        <el-table-column prop="price" label="价格" width="70" />
        <el-table-column prop="tags" label="标签" width="120" show-overflow-tooltip />
        <el-table-column prop="username" label="用户" width="90" show-overflow-tooltip />
        
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-tag 
              :type="getAuditStatusType(scope.row.auditStatus)"
              size="small"
            >
              {{ scope.row.auditStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="auditRemark" label="备注" width="130" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.auditRemark">{{ scope.row.auditRemark }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        
        <el-table-column prop="createTime" label="时间" width="140" />
        
        <el-table-column label="操作" fixed="right" width="180">
          <template #default="scope">
            <div class="action-buttons">
              <template v-if="scope.row.auditStatus === 0">
                <el-button
                  type="success"
                  size="small"
                  @click="auditImage(scope.row, 1)"
                  class="action-btn"
                >
                  <el-icon><Check /></el-icon>
                  通过
                </el-button>
                
                <el-button
                  type="danger"
                  size="small"
                  @click="auditImage(scope.row, 2)"
                  class="action-btn"
                >
                  <el-icon><Close /></el-icon>
                  驳回
                </el-button>
              </template>
              
              <el-button
                type="primary"
                size="small"
                @click="viewImageDetail(scope.row)"
                class="action-btn"
                plain
              >
                <el-icon><View /></el-icon>
                详情
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- Pagination -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- Audit Dialog -->
    <el-dialog
      v-model="auditDialogVisible"
      :title="auditDialogTitle"
      width="500px"
    >
      <el-form :model="auditForm" label-width="100px">
        <el-form-item label="审核结果:">
          <el-tag :type="auditForm.auditStatus === 1 ? 'success' : 'danger'">
            {{ auditForm.auditStatus === 1 ? '审核通过' : '审核驳回' }}
          </el-tag>
        </el-form-item>
        
        <el-form-item label="审核备注:" :required="auditForm.auditStatus === 2">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            rows="4"
            :placeholder="auditForm.auditStatus === 2 ? '请输入驳回原因' : '可选填审核备注'"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="auditDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAudit" :loading="auditLoading">
          确认
        </el-button>
      </template>
    </el-dialog>

    <!-- Image Detail Dialog -->
    <el-dialog
      v-model="detailDialogVisible"
      title="图片详情"
      width="800px"
    >
      <div v-if="selectedImage" class="image-detail">
        <el-row :gutter="20">
          <el-col :span="12">
            <div class="detail-item">
              <label>原图预览:</label>
              <el-image
                style="width: 100%; max-height: 300px"
                :src="selectedImage.thumbUrl"
                fit="contain"
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon><Picture /></el-icon>
                    图片加载失败
                  </div>
                </template>
              </el-image>
            </div>
          </el-col>
          
          <el-col :span="12">
            <div class="detail-item">
              <label>图片ID:</label>
              <span>{{ selectedImage.imageId }}</span>
            </div>
            
            <div class="detail-item">
              <label>标题:</label>
              <span>{{ selectedImage.title }}</span>
            </div>
            
            <div class="detail-item">
              <label>价格:</label>
              <span>¥{{ selectedImage.price }}</span>
            </div>
            
            <div class="detail-item">
              <label>标签:</label>
              <span>{{ selectedImage.tags }}</span>
            </div>
            
            <div class="detail-item">
              <label>上传用户:</label>
              <span>{{ selectedImage.username }} (ID: {{ selectedImage.userId }})</span>
            </div>
            
            <div class="detail-item">
              <label>审核状态:</label>
              <el-tag :type="getAuditStatusType(selectedImage.auditStatus)">
                {{ selectedImage.auditStatusDesc }}
              </el-tag>
            </div>
            
            <div class="detail-item" v-if="selectedImage.auditRemark">
              <label>审核备注:</label>
              <span>{{ selectedImage.auditRemark }}</span>
            </div>
            
            <div class="detail-item">
              <label>上传时间:</label>
              <span>{{ selectedImage.createTime }}</span>
            </div>
            
            <div class="detail-item">
              <label>更新时间:</label>
              <span>{{ selectedImage.updateTime }}</span>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture, Check, Close, View } from '@element-plus/icons-vue'
import axios from '../axios'

const loading = ref(false)
const auditLoading = ref(false)
const imageList = ref([])
const auditDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const auditDialogTitle = ref('')
const selectedImage = ref(null)

const searchForm = reactive({
  title: '',
  auditStatus: '',
  userId: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

const auditForm = reactive({
  imageId: null,
  auditStatus: null,
  auditRemark: ''
})

onMounted(() => {
  fetchImages()
})

const fetchImages = async () => {
  try {
    loading.value = true
    
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    // Convert userId to number if it exists
    if (params.userId) {
      params.userId = Number(params.userId)
      if (isNaN(params.userId)) {
        delete params.userId
      }
    }
    
    // Remove empty values
    Object.keys(params).forEach(key => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })
    
    const response = await axios.get('/admin/image/audit/list', { params })
    const { code, msg, data } = response.data

    if (code === 200 && data) {
      // 兼容后端返回 records 结构
      imageList.value = data.list || data.records || []
      pagination.total = data.total ?? data.pages ?? imageList.value.length ?? 0
      if (data.current) pagination.pageNum = data.current
      if (data.size) pagination.pageSize = data.size
    } else {
      ElMessage.error(msg || '获取图片列表失败')
    }
    
  } catch (error) {
    ElMessage.error('获取图片列表失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const searchImages = () => {
  pagination.pageNum = 1
  fetchImages()
}

const resetSearch = () => {
  Object.keys(searchForm).forEach(key => {
    searchForm[key] = ''
  })
  searchImages()
}

const getAuditStatusType = (status) => {
  const statusMap = {
    0: 'warning', // 待审核
    1: 'success', // 审核通过
    2: 'danger'   // 审核驳回
  }
  return statusMap[status] || 'info'
}

const auditImage = (image, status) => {
  auditForm.imageId = image.imageId
  auditForm.auditStatus = status
  auditForm.auditRemark = ''
  
  auditDialogTitle.value = `审核图片: ${image.title}`
  auditDialogVisible.value = true
}

const confirmAudit = async () => {
  if (auditForm.auditStatus === 2 && !auditForm.auditRemark.trim()) {
    ElMessage.warning('审核驳回时必须填写驳回原因')
    return
  }
  
  try {
    auditLoading.value = true
    
    const response = await axios.post('/admin/image/audit', auditForm)
    const { code, msg } = response.data
    
    if (code === 200) {
      ElMessage.success(msg || '审核成功')
      auditDialogVisible.value = false
      fetchImages()
    } else {
      ElMessage.error(msg || '审核失败')
    }
    
  } catch (error) {
    ElMessage.error('审核失败: ' + (error.message || '网络错误'))
  } finally {
    auditLoading.value = false
  }
}

const viewImageDetail = (image) => {
  selectedImage.value = image
  detailDialogVisible.value = true
}

const handleSizeChange = (size) => {
  pagination.pageSize = size
  fetchImages()
}

const handleCurrentChange = (page) => {
  pagination.pageNum = page
  fetchImages()
}
</script>

<style scoped>
.image-audit {
  padding: 0;
}

/* 更紧凑的表格密度：让一屏能看完更多字段 */
:deep(.el-table) {
  font-size: 12px;
}

:deep(.el-table .cell) {
  padding-left: 6px;
  padding-right: 6px;
}

:deep(.el-table th.el-table__cell),
:deep(.el-table td.el-table__cell) {
  padding: 8px 0;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
}

.filter-card {
  margin-bottom: 20px;
}

.table-card {
  margin-bottom: 20px;
}

.pagination-wrapper {
  margin-top: 20px;
  text-align: right;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: #f5f7fa;
  color: #909399;
  font-size: 14px;
  flex-direction: column;
}

.text-muted {
  color: #909399;
}

.image-detail {
  padding: 10px 0;
}

.detail-item {
  margin-bottom: 15px;
  display: flex;
  align-items: flex-start;
}

.detail-item label {
  font-weight: 500;
  width: 80px;
  margin-right: 10px;
  color: #606266;
  flex-shrink: 0;
}

.detail-item span {
  color: #303133;
  word-break: break-all;
}

:deep(.el-form-item) {
  margin-bottom: 10px;
}

.action-buttons {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-start;
  align-items: center;
}

.action-btn {
  min-width: 60px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.action-btn .el-icon {
  font-size: 14px;
}
</style>
