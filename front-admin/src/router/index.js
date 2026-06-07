import { createRouter, createWebHistory } from 'vue-router'
import { getSessionStorage } from '@/common'

const routes = [
  {
    path: '/',
    redirect: '/dashboard'
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/AdminLoginView.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/dashboard',
    component: () => import('@/views/DashboardView.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/dashboard/overview'
      },
      // {
      //   path: 'overview',
      //   name: 'overview',
      //   component: () => import('@/views/OverviewView.vue'),
      //   meta: { requiresAuth: true }
      // },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UserManagementView.vue'),
        meta: { requiresAuth: true }
      },
      {
        path: 'image-audit',
        name: 'image-audit',
        component: () => import('@/views/ImageAuditView.vue'),
        meta: { requiresAuth: true }
      },
      {
        path: 'reports',
        name: 'reports',
        component: () => import('@/views/ReportManagementView.vue'),
        meta: { requiresAuth: true }
      },
      {
        path: 'complaints',
        name: 'complaints',
        component: () => import('@/views/ComplaintManagementView.vue'),
        meta: { requiresAuth: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth === false) {
    next()
    return
  }

  const admin = getSessionStorage('admin')
  const token = getSessionStorage('token')

  if (!admin || !token) {
    next('/login')
    return
  }

  next()
})

export default router
