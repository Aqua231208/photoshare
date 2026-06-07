<template>
  <div class="overview">
    <div class="page-header">
      <h2>数据概览</h2>
      <p class="subtitle">图片交易平台管理系统数据统计</p>
    </div>

    <!-- Statistics Cards -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card class="stats-card">
          <div class="stats-content">
            <div class="stats-icon user-icon">
              <el-icon size="32"><User /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-number">{{ statistics.totalUsers }}</div>
              <div class="stats-label">总用户数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card class="stats-card">
          <div class="stats-content">
            <div class="stats-icon image-icon">
              <el-icon size="32"><Picture /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-number">{{ statistics.totalImages }}</div>
              <div class="stats-label">图片总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card class="stats-card">
          <div class="stats-content">
            <div class="stats-icon pending-icon">
              <el-icon size="32"><Warning /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-number">{{ statistics.pendingAudits }}</div>
              <div class="stats-label">待审核图片</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card class="stats-card">
          <div class="stats-content">
            <div class="stats-icon money-icon">
              <el-icon size="32"><Coin /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-number">¥{{ statistics.totalRevenue }}</div>
              <div class="stats-label">平台收入</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Charts and Tables -->
    <el-row :gutter="20" class="content-row">
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>近期数据统计</h3>
          </template>
          
          <el-row :gutter="20">
            <el-col :span="12">
              <div class="metric-item">
                <div class="metric-label">今日新增用户</div>
                <div class="metric-value text-success">+{{ statistics.todayNewUsers }}</div>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="metric-item">
                <div class="metric-label">今日上传图片</div>
                <div class="metric-value text-primary">+{{ statistics.todayNewImages }}</div>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="metric-item">
                <div class="metric-label">今日交易订单</div>
                <div class="metric-value text-warning">{{ statistics.todayOrders }}</div>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="metric-item">
                <div class="metric-label">今日举报数量</div>
                <div class="metric-value text-danger">{{ statistics.todayReports }}</div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>审核状态分布</h3>
          </template>
          
          <div class="audit-stats">
            <div class="audit-item">
              <div class="audit-bar">
                <div class="audit-progress pending" :style="`width: ${getPercentage(statistics.pendingAudits, statistics.totalImages)}%`"></div>
              </div>
              <div class="audit-info">
                <span class="audit-label">待审核</span>
                <span class="audit-count">{{ statistics.pendingAudits }}</span>
              </div>
            </div>
            
            <div class="audit-item">
              <div class="audit-bar">
                <div class="audit-progress approved" :style="`width: ${getPercentage(statistics.approvedImages, statistics.totalImages)}%`"></div>
              </div>
              <div class="audit-info">
                <span class="audit-label">已通过</span>
                <span class="audit-count">{{ statistics.approvedImages }}</span>
              </div>
            </div>
            
            <div class="audit-item">
              <div class="audit-bar">
                <div class="audit-progress rejected" :style="`width: ${getPercentage(statistics.rejectedImages, statistics.totalImages)}%`"></div>
              </div>
              <div class="audit-info">
                <span class="audit-label">已驳回</span>
                <span class="audit-count">{{ statistics.rejectedImages }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Recent Activities and Pending Tasks -->
    <el-row :gutter="20" class="content-row">
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>待处理任务</h3>
          </template>
          
          <div class="pending-tasks">
            <div class="task-item" v-for="task in pendingTasks" :key="task.id">
              <div class="task-icon">
                <el-icon :color="task.color"><component :is="task.icon" /></el-icon>
              </div>
              <div class="task-info">
                <div class="task-title">{{ task.title }}</div>
                <div class="task-desc">{{ task.description }}</div>
              </div>
              <div class="task-action">
                <el-button size="small" @click="navigateToTask(task.route)">
                  处理
                </el-button>
              </div>
            </div>
            
            <div v-if="pendingTasks.length === 0" class="no-tasks">
              <el-icon><SuccessFilled /></el-icon>
              <span>暂无待处理任务</span>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card>
          <template #header>
            <h3>最近活动</h3>
          </template>
          
          <div class="recent-activities">
            <div class="activity-item" v-for="activity in recentActivities" :key="activity.id">
              <div class="activity-time">{{ formatTime(activity.time) }}</div>
              <div class="activity-content">
                <el-tag :type="activity.type" size="small">{{ activity.action }}</el-tag>
                <span class="activity-desc">{{ activity.description }}</span>
              </div>
            </div>
            
            <div v-if="recentActivities.length === 0" class="no-activities">
              <el-icon><Clock /></el-icon>
              <span>暂无最近活动</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { User, Picture, Warning, Coin, SuccessFilled, Clock } from '@element-plus/icons-vue'
import axios from '../axios'

const router = useRouter()

const statistics = reactive({
  totalUsers: 0,
  totalImages: 0,
  pendingAudits: 0,
  totalRevenue: 0,
  todayNewUsers: 0,
  todayNewImages: 0,
  todayOrders: 0,
  todayReports: 0,
  approvedImages: 0,
  rejectedImages: 0
})

const pendingTasks = ref([])
const recentActivities = ref([])

onMounted(() => {
  fetchStatistics()
  fetchPendingTasks()
  fetchRecentActivities()
})

const fetchStatistics = async () => {
  try {
    // TODO: Replace with actual API calls
    // const response = await axios.get('/admin/statistics')
    
    // Mock data for development
    Object.assign(statistics, {
      totalUsers: 1258,
      totalImages: 4567,
      pendingAudits: 23,
      totalRevenue: 45678.90,
      todayNewUsers: 12,
      todayNewImages: 45,
      todayOrders: 89,
      todayReports: 3,
      approvedImages: 4234,
      rejectedImages: 310
    })
  } catch (error) {
    console.error('Failed to fetch statistics:', error)
  }
}

const fetchPendingTasks = async () => {
  try {
    // TODO: Replace with actual API calls
    
    // Mock data for development
    const tasks = []
    
    if (statistics.pendingAudits > 0) {
      tasks.push({
        id: 1,
        title: '图片审核',
        description: `有 ${statistics.pendingAudits} 张图片待审核`,
        icon: 'Picture',
        color: '#E6A23C',
        route: '/dashboard/image-audit'
      })
    }
    
    // Mock some pending reports
    const pendingReports = 5
    if (pendingReports > 0) {
      tasks.push({
        id: 2,
        title: '举报处理',
        description: `有 ${pendingReports} 个举报待处理`,
        icon: 'Warning',
        color: '#F56C6C',
        route: '/dashboard/reports'
      })
    }
    
    // Mock some pending complaints
    const pendingComplaints = 2
    if (pendingComplaints > 0) {
      tasks.push({
        id: 3,
        title: '投诉处理',
        description: `有 ${pendingComplaints} 个投诉待处理`,
        icon: 'ChatDotRound',
        color: '#F56C6C',
        route: '/dashboard/complaints'
      })
    }
    
    pendingTasks.value = tasks
  } catch (error) {
    console.error('Failed to fetch pending tasks:', error)
  }
}

const fetchRecentActivities = async () => {
  try {
    // TODO: Replace with actual API calls
    
    // Mock data for development
    recentActivities.value = [
      {
        id: 1,
        time: new Date(Date.now() - 10 * 60 * 1000),
        action: '用户管理',
        description: '禁用了用户 "违规用户001"',
        type: 'warning'
      },
      {
        id: 2,
        time: new Date(Date.now() - 25 * 60 * 1000),
        action: '图片审核',
        description: '审核通过了图片 "山间云海"',
        type: 'success'
      },
      {
        id: 3,
        time: new Date(Date.now() - 45 * 60 * 1000),
        action: '举报处理',
        description: '处理了关于图片 "城市夜景" 的举报',
        type: 'info'
      },
      {
        id: 4,
        time: new Date(Date.now() - 90 * 60 * 1000),
        action: '投诉处理',
        description: '驳回了订单 #2026010912345678 的投诉',
        type: 'warning'
      }
    ]
  } catch (error) {
    console.error('Failed to fetch recent activities:', error)
  }
}

const getPercentage = (value, total) => {
  return total > 0 ? Math.round((value / total) * 100) : 0
}

const formatTime = (time) => {
  const diff = Date.now() - time.getTime()
  const minutes = Math.floor(diff / (1000 * 60))
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (days > 0) return `${days}天前`
  if (hours > 0) return `${hours}小时前`
  if (minutes > 0) return `${minutes}分钟前`
  return '刚刚'
}

const navigateToTask = (route) => {
  router.push(route)
}
</script>

<style scoped>
.overview {
  padding: 0;
}

.page-header {
  margin-bottom: 30px;
}

.page-header h2 {
  margin: 0 0 5px 0;
  color: #303133;
}

.subtitle {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.stats-row {
  margin-bottom: 30px;
}

.stats-card {
  cursor: default;
}

.stats-content {
  display: flex;
  align-items: center;
  padding: 10px 0;
}

.stats-icon {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
}

.user-icon {
  background: linear-gradient(45deg, #409EFF, #66B1FF);
  color: white;
}

.image-icon {
  background: linear-gradient(45deg, #67C23A, #85CE61);
  color: white;
}

.pending-icon {
  background: linear-gradient(45deg, #E6A23C, #EEBC58);
  color: white;
}

.money-icon {
  background: linear-gradient(45deg, #F56C6C, #F78989);
  color: white;
}

.stats-info {
  flex: 1;
}

.stats-number {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  line-height: 1;
  margin-bottom: 5px;
}

.stats-label {
  font-size: 14px;
  color: #909399;
}

.content-row {
  margin-bottom: 30px;
}

.metric-item {
  text-align: center;
  padding: 15px 0;
}

.metric-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}

.metric-value {
  font-size: 24px;
  font-weight: bold;
}

.text-success {
  color: #67C23A;
}

.text-primary {
  color: #409EFF;
}

.text-warning {
  color: #E6A23C;
}

.text-danger {
  color: #F56C6C;
}

.audit-stats {
  padding: 10px 0;
}

.audit-item {
  margin-bottom: 20px;
}

.audit-item:last-child {
  margin-bottom: 0;
}

.audit-bar {
  height: 20px;
  background: #f5f5f5;
  border-radius: 10px;
  overflow: hidden;
  margin-bottom: 8px;
}

.audit-progress {
  height: 100%;
  border-radius: 10px;
  transition: width 0.3s ease;
}

.audit-progress.pending {
  background: #E6A23C;
}

.audit-progress.approved {
  background: #67C23A;
}

.audit-progress.rejected {
  background: #F56C6C;
}

.audit-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.audit-label {
  font-size: 14px;
  color: #606266;
}

.audit-count {
  font-weight: bold;
  color: #303133;
}

.pending-tasks, .recent-activities {
  max-height: 400px;
  overflow-y: auto;
}

.task-item {
  display: flex;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #f0f0f0;
}

.task-item:last-child {
  border-bottom: none;
}

.task-icon {
  margin-right: 15px;
}

.task-info {
  flex: 1;
}

.task-title {
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
}

.task-desc {
  font-size: 12px;
  color: #909399;
}

.activity-item {
  display: flex;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-time {
  width: 80px;
  font-size: 12px;
  color: #909399;
  margin-right: 15px;
  flex-shrink: 0;
}

.activity-content {
  flex: 1;
  display: flex;
  align-items: center;
}

.activity-desc {
  margin-left: 10px;
  font-size: 14px;
  color: #606266;
}

.no-tasks, .no-activities {
  text-align: center;
  padding: 40px 0;
  color: #909399;
}

.no-tasks .el-icon, .no-activities .el-icon {
  margin-bottom: 10px;
  font-size: 24px;
}

:deep(.el-card__header h3) {
  margin: 0;
  color: #303133;
  font-size: 16px;
}
</style>
