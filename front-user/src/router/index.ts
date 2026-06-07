import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      redirect: '/hall'
    },
    {
      path: '/hall',
      name: 'Hall',
      component: () => import('@/views/Hall.vue'),
      meta: { title: '分享大厅', requiresAuth: false }
    },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { title: '登录' }
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/Register.vue'),
      meta: { title: '注册' }
    },
    {
      path: '/image/:id',
      name: 'ImageDetail',
      component: () => import('@/views/ImageDetail.vue'),
      meta: { title: '图片详情', requiresAuth: false }
    },
    {
      path: '/albums',
      name: 'Albums',
      component: () => import('@/views/Albums.vue'),
      meta: { title: '我的相册', requiresAuth: true }
    },
    {
      path: '/album/:id',
      name: 'AlbumDetail',
      component: () => import('@/views/AlbumDetail.vue'),
      meta: { title: '相册详情', requiresAuth: true }
    },
    {
      path: '/album/shared',
      name: 'SharedAlbum',
      component: () => import('@/views/SharedAlbum.vue'),
      meta: { title: '已分享', requiresAuth: true }
    },
    {
      path: '/upload',
      name: 'Upload',
      component: () => import('@/views/Upload.vue'),
      meta: { title: '上传图片', requiresAuth: true }
    },
    {
      path: '/image/edit/:id',
      name: 'ImageEdit',
      component: () => import('@/views/ImageEdit.vue'),
      meta: { title: '编辑图片', requiresAuth: true }
    },
    {
      path: '/order/:id',
      name: 'OrderDetail',
      component: () => import('@/views/OrderDetail.vue'),
      meta: { title: '订单详情', requiresAuth: true }
    },
    {
      path: '/order/pay/:id',
      name: 'OrderPay',
      component: () => import('@/views/OrderPay.vue'),
      meta: { title: '支付订单', requiresAuth: true }
    },
    {
      path: '/messages',
      name: 'Messages',
      component: () => import('@/views/Messages.vue'),
      meta: { title: '消息', requiresAuth: true }
    },
    {
      path: '/chat/:userId',
      name: 'Chat',
      component: () => import('@/views/Chat.vue'),
      meta: { title: '聊天', requiresAuth: true }
    },
    {
      path: '/profile',
      name: 'Profile',
      component: () => import('@/views/Profile.vue'),
      meta: { title: '个人中心', requiresAuth: true }
    },
    {
      path: '/profile/info',
      name: 'ProfileInfo',
      component: () => import('@/views/ProfileInfo.vue'),
      meta: { title: '个人信息', requiresAuth: true }
    },
    {
      path: '/collect',
      name: 'Collect',
      component: () => import('@/views/Collect.vue'),
      meta: { title: '我的收藏', requiresAuth: true }
    },
    {
      path: '/browse',
      name: 'Browse',
      component: () => import('@/views/Browse.vue'),
      meta: { title: '历史浏览', requiresAuth: true }
    },
    {
      path: '/orders',
      name: 'Orders',
      component: () => import('@/views/Orders.vue'),
      meta: { title: '订单列表', requiresAuth: true }
    },
    {
      path: '/orders/:type',
      name: 'OrderList',
      component: () => import('@/views/OrderList.vue'),
      meta: { title: '订单列表', requiresAuth: true }
    },
    {
      path: '/complaints',
      name: 'ComplaintList',
      component: () => import('@/views/ComplaintList.vue'),
      meta: { title: '投诉订单', requiresAuth: true }
    },
    {
      path: '/complaint/detail/:id',
      name: 'ComplaintDetail',
      component: () => import('@/views/ComplaintDetail.vue'),
      meta: { title: '投诉详情', requiresAuth: true }
    }
  ]
})

// 全局前置守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  
  // 需要登录的页面
  if (to.meta.requiresAuth && !userStore.token) {
    next('/login')
    return
  }
  
  next()
})

export default router

