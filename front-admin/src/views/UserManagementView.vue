<template>
  <div class="user-management">
    <div class="page-header">
      <h2>用户管理</h2>
    </div>

    <!-- Search Filters -->
    <el-card class="filter-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="用户名:">
          <el-input
            v-model="searchForm.username"
            placeholder="请输入用户名"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="手机号:">
          <el-input
            v-model="searchForm.phone"
            placeholder="请输入手机号"
            clearable
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="状态:">
          <el-select v-model="searchForm.status" clearable placeholder="请选择状态" style="width: 120px">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="角色:">
          <el-select v-model="searchForm.role" clearable placeholder="请选择角色" style="width: 120px">
            <el-option label="普通用户" :value="0" />
            <el-option label="管理员" :value="1" />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="searchUsers" :loading="loading">
            搜索
          </el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- User Table -->
    <el-card class="table-card">
      <el-table
        :data="userList"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="userId" label="用户ID" width="80" />
        
        <el-table-column prop="avatar" label="头像" width="80">
          <template #default="scope">
            <el-avatar :src="scope.row.avatar" size="small">
              {{ scope.row.username.charAt(0) }}
            </el-avatar>
          </template>
        </el-table-column>
        
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="真实姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" width="180" />
        
        <el-table-column label="实名认证" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.isCertified ? 'success' : 'info'">
              {{ scope.row.isCertified ? '已认证' : '未认证' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="角色" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.role === 1 ? 'danger' : 'primary'">
              {{ scope.row.role === 1 ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
              {{ scope.row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="createTime" label="注册时间" width="160" />
        
        <el-table-column label="操作" fixed="right" width="180">
          <template #default="scope">
            <el-button
              v-if="scope.row.role !== 1"
              :type="scope.row.status === 1 ? 'warning' : 'success'"
              size="small"
              @click="toggleUserStatus(scope.row)"
            >
              {{ scope.row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            
            <el-button
              v-if="scope.row.role !== 1 && scope.row.userId !== currentUserId"
              type="danger"
              size="small"
              @click="deleteUser(scope.row)"
            >
              删除
            </el-button>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from '../axios'
import { getSessionStorage } from '../common'

const loading = ref(false)
const userList = ref([])
const currentUserId = ref(null)

const searchForm = reactive({
  username: '',
  phone: '',
  status: '',
  role: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

onMounted(() => {
  const admin = getSessionStorage('admin')
  if (admin) {
    currentUserId.value = admin.userId
  }
  fetchUsers()
})

const fetchUsers = async () => {
  try {
    loading.value = true
    
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    // Remove empty values
    Object.keys(params).forEach(key => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })
    
    const response = await axios.get('/admin/user/list', { params })
    const { code, msg, data } = response.data
    
    if (code === 200 && data) {
      // 兼容后端返回结构：{ records: [...], total, pages, current, size }
      userList.value = data.list || data.records || []
      pagination.total = data.total ?? data.pages ?? userList.value.length ?? 0
      // 如果后端返回当前页与每页大小，进行同步
      if (data.current) pagination.pageNum = data.current
      if (data.size) pagination.pageSize = data.size
    } else {
      ElMessage.error(msg || '获取用户列表失败')
    }
    
  } catch (error) {
    ElMessage.error('获取用户列表失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

const searchUsers = () => {
  pagination.pageNum = 1
  fetchUsers()
}

const resetSearch = () => {
  Object.keys(searchForm).forEach(key => {
    searchForm[key] = ''
  })
  searchUsers()
}

const toggleUserStatus = async (user) => {
  try {
    const action = user.status === 1 ? '禁用' : '启用'
    await ElMessageBox.confirm(
      `确认${action}用户 "${user.username}" 吗?`,
      '确认操作',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    // 后端 @RequestParam 方式接收，需放在 params/query 中
    const response = await axios.post(
      '/admin/user/status',
      null,
      {
        params: {
          userId: Number(user.userId),
          status: user.status === 1 ? 0 : 1
        }
      }
    )
    
    const { code, msg } = response.data
    if (code === 200) {
      user.status = user.status === 1 ? 0 : 1
      ElMessage.success(msg || `${action}成功`)
    } else {
      ElMessage.error(msg || '操作失败')
    }
    
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败: ' + (error.message || '网络错误'))
    }
  }
}

const deleteUser = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确认删除用户 "${user.username}" 吗? 此操作不可恢复！`,
      '确认删除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    // 后端 @RequestParam 接收，需通过 params 传递
    const response = await axios.post(
      '/admin/user/delete',
      null,
      { params: { userId: Number(user.userId) } }
    )
    const { code, msg } = response.data
    
    if (code === 200) {
      ElMessage.success(msg || '删除成功')
      fetchUsers()
    } else {
      ElMessage.error(msg || '删除失败')
    }
    
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败: ' + (error.message || '网络错误'))
    }
  }
}

const handleSizeChange = (size) => {
  pagination.pageSize = size
  fetchUsers()
}

const handleCurrentChange = (page) => {
  pagination.pageNum = page
  fetchUsers()
}
</script>

<style scoped>
.user-management {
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

:deep(.el-form-item) {
  margin-bottom: 10px;
}
</style>
