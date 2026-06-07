<template>
  <div class="complaint-management">
    <div class="page-header">
      <h2>投诉处理管理</h2>
    </div>

    <!-- Search Filters -->
    <el-card class="filter-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="投诉状态:">
          <el-select v-model="searchForm.complaintStatus" clearable placeholder="请选择投诉状态" style="width: 120px">
            <el-option label="待处理" :value="0" />
            <el-option label="已处理" :value="1" />
            <el-option label="已驳回" :value="2" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="投诉类型:">
          <el-select v-model="searchForm.complaintType" clearable placeholder="请选择投诉类型" style="width: 120px">
            <el-option label="商品不符" :value="1" />
            <el-option label="质量问题" :value="2" />
            <el-option label="未发货" :value="3" />
            <el-option label="其他" :value="4" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="订单ID:">
          <el-input
            v-model="searchForm.orderId"
            placeholder="请输入订单ID"
            clearable
            style="width: 150px"
          />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="searchComplaints" :loading="loading">
            搜索
          </el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Complaint Table -->
    <el-card class="table-card">
      <el-table
        :data="complaintList"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="complaintId" label="投诉ID" width="80" />
        
        <el-table-column label="订单信息" width="200">
          <template #default="scope">
            <div class="order-info">
              <div><strong>订单号:</strong> {{ scope.row.orderNo }}</div>
              <div><strong>金额:</strong> ¥{{ scope.row.orderAmount }}</div>
              <div>
                <el-tag :type="getOrderStatusType(scope.row.orderStatus)" size="small">
                  {{ scope.row.orderStatusDesc }}
                </el-tag>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="涉及图片" width="120">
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
              <div class="image-title">{{ scope.row.imageTitle }}</div>
            </div>
          </template>
        </el-table-column>
        
        <!-- 按需求隐藏：投诉方/被投诉方/投诉类型 -->
        
        <el-table-column prop="complaintReason" label="投诉原因" width="200" show-overflow-tooltip />
        
        <el-table-column label="投诉状态" width="100">
          <template #default="scope">
            <el-tag :type="getComplaintStatusType(scope.row.complaintStatus)">
              {{ scope.row.complaintStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="handlerName" label="处理人" width="100">
          <template #default="scope">
            <span v-if="scope.row.handlerName">{{ scope.row.handlerName }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        
        <!-- 按需求隐藏：投诉时间 -->
        
        <el-table-column label="操作" fixed="right" width="240">
          <template #default="scope">
            <div class="action-buttons">
              <template v-if="scope.row.complaintStatus === 0">
                <el-button
                  type="success"
                  size="small"
                  @click="handleComplaint(scope.row, 1)"
                  class="action-btn"
                >
                  <el-icon><CircleCheck /></el-icon>
                  处理通过
                </el-button>
                
                <el-button
                  type="warning"
                  size="small"
                  @click="handleComplaint(scope.row, 2)"
                  class="action-btn"
                >
                  <el-icon><CircleClose /></el-icon>
                  驳回投诉
                </el-button>
              </template>
              
              <el-button
                type="primary"
                size="small"
                @click="viewComplaintDetail(scope.row)"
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

    <!-- Handle Complaint Dialog -->
    <el-dialog
      v-model="handleDialogVisible"
      :title="handleDialogTitle"
      width="500px"
    >
      <el-form :model="handleForm" label-width="100px">
        <el-form-item label="处理操作:">
          <el-tag :type="handleForm.handleAction === 1 ? 'success' : 'warning'">
            {{ handleForm.handleAction === 1 ? '处理通过' : '驳回投诉' }}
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

    <!-- Complaint Detail Dialog -->
    <el-dialog
      v-model="detailDialogVisible"
      title="投诉详情"
      width="900px"
    >
      <div v-if="selectedComplaint" class="complaint-detail">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="detail-section">
              <h4>订单信息</h4>
              
              <div class="detail-item">
                <label>订单ID:</label>
                <span>{{ selectedComplaint.orderId }}</span>
              </div>
              
              <div class="detail-item">
                <label>订单编号:</label>
                <span>{{ selectedComplaint.orderNo }}</span>
              </div>
              
              <div class="detail-item">
                <label>订单金额:</label>
                <span>¥{{ selectedComplaint.orderAmount }}</span>
              </div>
              
              <div class="detail-item">
                <label>订单状态:</label>
                <el-tag :type="getOrderStatusType(selectedComplaint.orderStatus)">
                  {{ selectedComplaint.orderStatusDesc }}
                </el-tag>
              </div>
            </div>
            
            <div class="detail-section">
              <h4>涉及图片</h4>
              
              <div class="detail-item">
                <label>图片预览:</label>
                <el-image
                  style="width: 100%; height: 320px"
                  :src="selectedComplaint.imageThumbUrl"
                  fit="contain"
                  :preview-src-list="[selectedComplaint.imageThumbUrl]"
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
                <span>{{ selectedComplaint.imageId }}</span>
              </div>
              
              <div class="detail-item">
                <label>图片标题:</label>
                <span>{{ selectedComplaint.imageTitle }}</span>
              </div>
            </div>
          </el-col>
          
          <el-col :span="8">
            <div class="detail-section">
              <h4>投诉信息</h4>
              
              <div class="detail-item">
                <label>投诉ID:</label>
                <span>{{ selectedComplaint.complaintId }}</span>
              </div>
              
              <!-- 按需求隐藏：投诉人/被投诉人/投诉类型 -->
              
              <div class="detail-item">
                <label>投诉原因:</label>
                <span>{{ selectedComplaint.complaintReason }}</span>
              </div>
              
              <div class="detail-item">
                <label>投诉状态:</label>
                <el-tag :type="getComplaintStatusType(selectedComplaint.complaintStatus)">
                  {{ selectedComplaint.complaintStatusDesc }}
                </el-tag>
              </div>
              
              <!-- 按需求隐藏：投诉时间 -->
            </div>
          </el-col>
          
          <el-col :span="8">
            <div class="detail-section" v-if="selectedComplaint.handlerName">
              <h4>处理信息</h4>
              
              <div class="detail-item">
                <label>处理人:</label>
                <span>{{ selectedComplaint.handlerName }} (ID: {{ selectedComplaint.handlerId }})</span>
              </div>
              
              <div class="detail-item">
                <label>处理时间:</label>
                <span>{{ selectedComplaint.handleTime }}</span>
              </div>
              
              <div class="detail-item" v-if="selectedComplaint.handleRemark">
                <label>处理备注:</label>
                <span>{{ selectedComplaint.handleRemark }}</span>
              </div>
            </div>
            
            <div class="detail-section" v-else>
              <h4>处理状态</h4>
              <el-alert
                title="该投诉尚未处理"
                type="warning"
                :closable="false"
              />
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
import { Picture, CircleCheck, CircleClose, View } from '@element-plus/icons-vue'
import axios from '../axios'

const loading = ref(false)
const handleLoading = ref(false)
const complaintList = ref([])
const handleDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const handleDialogTitle = ref('')
const selectedComplaint = ref(null)

const searchForm = reactive({
  complaintStatus: '',
  complaintType: '',
  orderId: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

const handleForm = reactive({
  complaintId: null,
  handleAction: null,
  handleRemark: ''
})

onMounted(() => {
  fetchComplaints()
})

const fetchComplaints = async () => {
  try {
    loading.value = true
    
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    // Convert orderId to number if it exists
    if (params.orderId) {
      params.orderId = Number(params.orderId)
      if (isNaN(params.orderId)) {
        delete params.orderId
      }
    }
    
    // Remove empty values
    Object.keys(params).forEach(key => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })
    
    const response = await axios.get('/admin/complaint/list', { params })
    const { code, msg, message, data } = response.data
    
    if (code === 200 && data) {
      // 兼容后端返回的 records 或 list 字段
      const records = data.records || data.list || []
      complaintList.value = records
      // 如果 total 为 0 但 records 有数据，使用 records.length
      pagination.total = data.total > 0 ? data.total : records.length
      // 同步分页信息
      if (data.current) pagination.pageNum = data.current
      if (data.size) pagination.pageSize = data.size
    } else {
      ElMessage.error(message || msg || '获取投诉列表失败')
    }
    
  } catch (error) {
    ElMessage.error('获取投诉列表失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const searchComplaints = () => {
  pagination.pageNum = 1
  fetchComplaints()
}

const resetSearch = () => {
  Object.keys(searchForm).forEach(key => {
    searchForm[key] = ''
  })
  searchComplaints()
}

const getComplaintStatusType = (status) => {
  const statusMap = {
    0: 'warning', // 待处理
    1: 'success', // 已处理
    2: 'info'     // 已驳回
  }
  return statusMap[status] || 'info'
}

const getComplaintTypeColor = (type) => {
  const typeMap = {
    1: 'warning', // 商品不符
    2: 'danger',  // 质量问题
    3: 'info',    // 未发货
    4: ''         // 其他
  }
  return typeMap[type] || ''
}

const getOrderStatusType = (status) => {
  const statusMap = {
    0: 'warning', // 待支付
    1: 'success', // 已支付
    2: 'danger',  // 已取消
    3: 'info'     // 已完成
  }
  return statusMap[status] || 'info'
}

const handleComplaint = (complaint, action) => {
  handleForm.complaintId = complaint.complaintId
  handleForm.handleAction = action
  handleForm.handleRemark = ''
  
  const actionText = action === 1 ? '处理通过' : '驳回投诉'
  handleDialogTitle.value = `${actionText}: ${complaint.complaintTypeDesc}`
  handleDialogVisible.value = true
}

const confirmHandle = async () => {
  if (!handleForm.handleRemark.trim()) {
    ElMessage.warning('请填写处理说明')
    return
  }
  
  try {
    handleLoading.value = true
    
    const response = await axios.post('/admin/complaint/handle', handleForm)
    const { code, msg } = response.data
    
    if (code === 200) {
      ElMessage.success(msg || '处理成功')
      handleDialogVisible.value = false
      fetchComplaints()
    } else {
      ElMessage.error(msg || '处理失败')
    }
    
  } catch (error) {
    ElMessage.error('处理失败: ' + (error.message || '网络错误'))
  } finally {
    handleLoading.value = false
  }
}

const viewComplaintDetail = (complaint) => {
  selectedComplaint.value = complaint
  detailDialogVisible.value = true
}

const handleSizeChange = (size) => {
  pagination.pageSize = size
  fetchComplaints()
}

const handleCurrentChange = (page) => {
  pagination.pageNum = page
  fetchComplaints()
}
</script>

<style scoped>
.complaint-management {
  padding: 0;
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

.order-info {
  font-size: 12px;
  line-height: 1.4;
}

.order-info div {
  margin-bottom: 4px;
}

.order-info div:last-child {
  margin-bottom: 0;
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

.complaint-detail {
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
