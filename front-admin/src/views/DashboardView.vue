<template>
  <div class="dashboard-layout">
    <el-container>
      <!-- Header -->
      <el-header class="dashboard-header">
        <div class="header-left">
          <h2>图片交易平台管理系统</h2>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-icon><User /></el-icon>
              {{ adminInfo.username }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-container>
        <!-- Sidebar -->
        <el-aside width="250px" class="dashboard-sidebar">
          <el-menu
            :default-active="activeMenu"
            class="sidebar-menu"
            @select="handleMenuSelect"
            router
          >
            <!-- <el-menu-item index="/dashboard/overview">
              <el-icon><DataAnalysis /></el-icon>
              <span>概览</span>
            </el-menu-item> -->
            
            <el-menu-item index="/dashboard/users">
              <el-icon><User /></el-icon>
              <span>用户管理</span>
            </el-menu-item>
            
            <el-menu-item index="/dashboard/image-audit">
              <el-icon><Picture /></el-icon>
              <span>图片审核</span>
            </el-menu-item>
            
            <el-menu-item index="/dashboard/reports">
              <el-icon><Warning /></el-icon>
              <span>举报处理</span>
            </el-menu-item>
            
            <el-menu-item index="/dashboard/complaints">
              <el-icon><ChatDotRound /></el-icon>
              <span>投诉处理</span>
            </el-menu-item>
          </el-menu>
        </el-aside>

        <!-- Main Content -->
        <el-main class="dashboard-main">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, ArrowDown, DataAnalysis, Picture, Warning, ChatDotRound } from '@element-plus/icons-vue'
import { getSessionStorage, setSessionStorage } from '../common'

const router = useRouter()
const route = useRoute()

const adminInfo = ref({})

const activeMenu = computed(() => route.path)

onMounted(() => {
  const admin = getSessionStorage('admin')
  if (admin) {
    adminInfo.value = admin
  }
})

const handleMenuSelect = (key) => {
  router.push(key)
}

const handleCommand = async (command) => {
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确认退出登录吗?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      })
      
      // Clear session storage
      sessionStorage.clear()
      
      ElMessage.success('退出登录成功')
      router.push('/login')
    } catch {
      // User canceled
    }
  }
}
</script>

<style scoped>
.dashboard-layout {
  height: 100vh;
}

.dashboard-header {
  background: #409eff;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  border-bottom: 1px solid #e4e7ed;
}

.header-left h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.user-info:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

.user-info .el-icon {
  margin: 0 4px;
}

.dashboard-sidebar {
  border-right: 1px solid #e4e7ed;
  background: #fff;
}

.sidebar-menu {
  border-right: none;
  height: 100%;
}

.sidebar-menu .el-menu-item {
  height: 50px;
  line-height: 50px;
}

.dashboard-main {
  background: #f5f5f5;
  padding: 20px;
  overflow-y: auto;
}

:deep(.el-menu-item.is-active) {
  background-color: #ecf5ff !important;
  color: #409eff !important;
}
</style>
