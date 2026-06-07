<template>
  <div class="report-management">
    <div class="page-header">
      <h2>举报处理管理</h2>
    </div>

    <!-- Search Filters -->
    <el-card class="filter-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="举报状态:">
          <el-select v-model="searchForm.reportStatus" clearable placeholder="请选择举报状态" style="width: 120px">
            <el-option label="待处理" :value="0" />
            <el-option label="已处理" :value="1" />
            <el-option label="已驳回" :value="2" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="图片ID:">
          <el-input
            v-model="searchForm.imageId"
            placeholder="请输入图片ID"
            clearable
            style="width: 150px"
          />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="searchReports" :loading="loading">
            搜索
          </el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Report Table -->
    <el-card class="table-card">
      <el-table
        :data="reportList"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="reportId" label="ID" width="60" />
        
        <el-table-column label="图片" width="90">
          <template #default="scope">
            <div class="image-info">
              <el-image
                style="width: 40px; height: 40px; margin-bottom: 5px"
                :src="scope.row.imageThumbUrl"
                :preview-src-list="[scope.row.imageThumbUrl]"
                fit="cover"
                :preview-teleported="true"
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <div class="image-title" :title="scope.row.imageTitle">{{ scope.row.imageTitle }}</div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column prop="reporterName" label="举报人" width="90" show-overflow-tooltip />
        <el-table-column prop="reportReason" label="原因" width="220" show-overflow-tooltip />
        
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-tag :type="getReportStatusType(scope.row.reportStatus)" size="small">
              {{ scope.row.reportStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="handlerName" label="处理人" width="90">
          <template #default="scope">
            <span v-if="scope.row.handlerName">{{ scope.row.handlerName }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        
        <el-table-column prop="handleTime" label="处理时间" width="130">
          <template #default="scope">
            <span v-if="scope.row.handleTime">{{ scope.row.handleTime }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        
        <el-table-column prop="createTime" label="举报时间" width="130" />
        
        <el-table-column label="操作" fixed="right" width="200">
          <template #default="scope">
            <div class="action-buttons">
              <template v-if="scope.row.reportStatus === 0">
                <el-button
                  type="success"
                  size="small"
                  @click="handleReport(scope.row, 1)"
                  class="action-btn"
                >
                  <el-icon><Select /></el-icon>
                  处理通过
                </el-button>
                
                <el-button
                  type="warning"
                  size="small"
                  @click="handleReport(scope.row, 2)"
                  class="action-btn"
                >
                  <el-icon><CloseBold /></el-icon>
                  驳回举报
                </el-button>
              </template>
              
              <el-button
                type="primary"
                size="small"
                @click="viewReportDetail(scope.row)"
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

    <!-- Handle Report Dialog -->
    <el-dialog
      v-model="handleDialogVisible"
      :title="handleDialogTitle"
      width="500px"
    >
      <el-form :model="handleForm" label-width="100px">
        <el-form-item label="处理操作:">
          <el-tag :type="handleForm.handleAction === 1 ? 'success' : 'warning'">
            {{ handleForm.handleAction === 1 ? '处理通过' : '驳回举报' }}
          </el-tag>
        </el-form-item>
        
        <el-form-item label="处理说明:" :required="true">
          <el-input
            v-model="handleForm.handleRemark"
            type="textarea"
            rows="4"
            :placeholder="handleForm.handleAction === 1 ? '请输入处理说明' : '请输入驳回理由'"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="handleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmHandle" :loading="handleLoading">
          确认处理
        </el-button>
      </template>
    </el-dialog>

    <!-- Report Detail Dialog -->
    <el-dialog
      v-model="detailDialogVisible"
      title="举报详情"
      width="800px"
    >
      <div v-if="selectedReport" class="report-detail">
        <el-row :gutter="20">
          <el-col :span="12">
            <div class="detail-section">
              <h4>被举报图片信息</h4>
              <div class="detail-item">
                <label>图片预览:</label>
                <el-image
                  style="width: 100%; height: 320px"
                  :src="selectedReport.imageThumbUrl"
                  fit="contain"
                  :preview-src-list="[selectedReport.imageThumbUrl]"
                  :preview-teleported="true"
                >
                  <template #error>
                    <div class="image-slot">
                      <el-icon><Picture /></el-icon>
                      图片加载失败
                    </div>
                  </template>
                </el-image>
              </div>
              
              <div class="detail-item">
                <label>图片ID:</label>
                <span>{{ selectedReport.imageId }}</span>
              </div>
              
              <div class="detail-item">
                <label>图片标题:</label>
                <span>{{ selectedReport.imageTitle }}</span>
              </div>
            </div>
          </el-col>
          
          <el-col :span="12">
            <div class="detail-section">
              <h4>举报信息</h4>
              
              <div class="detail-item">
                <label>举报ID:</label>
                <span>{{ selectedReport.reportId }}</span>
              </div>
              
              <div class="detail-item">
                <label>举报人:</label>
                <span>{{ selectedReport.reporterName }} (ID: {{ selectedReport.reporterId }})</span>
              </div>
              
              <div class="detail-item">
                <label>举报原因:</label>
                <span>{{ selectedReport.reportReason }}</span>
              </div>
              
              <div class="detail-item">
                <label>举报状态:</label>
                <el-tag :type="getReportStatusType(selectedReport.reportStatus)">
                  {{ selectedReport.reportStatusDesc }}
                </el-tag>
              </div>
              
              <div class="detail-item">
                <label>举报时间:</label>
                <span>{{ selectedReport.createTime }}</span>
              </div>
            </div>
            
            <div class="detail-section" v-if="selectedReport.handlerName">
              <h4>处理信息</h4>
              
              <div class="detail-item">
                <label>处理人:</label>
                <span>{{ selectedReport.handlerName }} (ID: {{ selectedReport.handlerId }})</span>
              </div>
              
              <div class="detail-item">
                <label>处理时间:</label>
                <span>{{ selectedReport.handleTime }}</span>
              </div>
              
              <div class="detail-item" v-if="selectedReport.handleRemark">
                <label>处理备注:</label>
                <span>{{ selectedReport.handleRemark }}</span>
              </div>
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
import { Picture, Select, CloseBold, View } from '@element-plus/icons-vue'
import axios from '../axios'

const loading = ref(false)
const handleLoading = ref(false)
const reportList = ref([])
const handleDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const handleDialogTitle = ref('')
const selectedReport = ref(null)

const searchForm = reactive({
  reportStatus: '',
  imageId: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

const handleForm = reactive({
  reportId: null,
  handleAction: null,
  handleRemark: ''
})

onMounted(() => {
  fetchReports()
})

const fetchReports = async () => {
  try {
    loading.value = true
    
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    // Convert imageId to number if it exists
    if (params.imageId) {
      params.imageId = Number(params.imageId)
      if (isNaN(params.imageId)) {
        delete params.imageId
      }
    }
    
    // Remove empty values
    Object.keys(params).forEach(key => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })
    
    const response = await axios.get('/admin/report/list', { params })
    // 后端字段为 message（文档/实际返回不一致时兼容 msg/message）
    const { code, msg, message, data } = response.data
    
    if (code === 200 && data) {
      // 兼容后端分页结构：{ records: [...], total, pages, current, size }
      reportList.value = data.list || data.records || []
      // total 有时会返回 0（即便 records 有数据），此时兜底用 records.length
      const total = Number(data.total)
      pagination.total = Number.isFinite(total) && total > 0 ? total : (reportList.value?.length || 0)
      if (data.current) pagination.pageNum = data.current
      if (data.size) pagination.pageSize = data.size
    } else {
      ElMessage.error(msg || message || '获取举报列表失败')
    }
    
  } catch (error) {
    ElMessage.error('获取举报列表失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const searchReports = () => {
  pagination.pageNum = 1
  fetchReports()
}

const resetSearch = () => {
  Object.keys(searchForm).forEach(key => {
    searchForm[key] = ''
  })
  searchReports()
}

const getReportStatusType = (status) => {
  const statusMap = {
    0: 'warning', // 待处理
    1: 'success', // 已处理
    2: 'info'     // 已驳回
  }
  return statusMap[status] || 'info'
}

const handleReport = (report, action) => {
  handleForm.reportId = report.reportId
  handleForm.handleAction = action
  handleForm.handleRemark = ''
  
  const actionText = action === 1 ? '处理通过' : '驳回举报'
  handleDialogTitle.value = `${actionText}: 举报ID ${report.reportId}`
  handleDialogVisible.value = true
}

const confirmHandle = async () => {
  if (!handleForm.handleRemark.trim()) {
    ElMessage.warning('请填写处理说明')
    return
  }
  
  try {
    handleLoading.value = true
    
    const response = await axios.post('/admin/report/handle', handleForm)
    const { code, msg } = response.data
    
    if (code === 200) {
      ElMessage.success(msg || '处理成功')
      handleDialogVisible.value = false
      fetchReports()
    } else {
      ElMessage.error(msg || '处理失败')
    }
    
  } catch (error) {
    ElMessage.error('处理失败: ' + (error.message || '网络错误'))
  } finally {
    handleLoading.value = false
  }
}

const viewReportDetail = (report) => {
  selectedReport.value = report
  detailDialogVisible.value = true
}

const handleSizeChange = (size) => {
  pagination.pageSize = size
  fetchReports()
}

const handleCurrentChange = (page) => {
  pagination.pageNum = page
  fetchReports()
}
</script>

<style scoped>
.report-management {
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

.image-info {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.image-title {
  font-size: 12px;
  color: #606266;
  text-align: center;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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

.report-detail {
  padding: 10px 0;
}

.detail-section {
  margin-bottom: 20px;
}

.detail-section h4 {
  margin: 0 0 15px 0;
  color: #303133;
  border-bottom: 1px solid #e4e7ed;
  padding-bottom: 5px;
}

.detail-item {
  margin-bottom: 15px;
  display: flex;
  align-items: flex-start;
}

.detail-item label {
  font-weight: 500;
  width: 100px;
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
  min-width: 70px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.action-btn .el-icon {
  font-size: 14px;
}
</style>
