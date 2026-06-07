<template>
  <router-view />
  <TabBar v-if="showTabBar" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import TabBar from './components/TabBar.vue'

const route = useRoute()

const showTabBar = computed(() => {
  const hidePaths = [
    '/login',
    '/register',
    '/order/pay',
    '/chat/',
    '/image/',
    '/order/',
    '/orders',
    '/album/',
    '/image/edit/',
    '/profile/info',
    '/collect',
    '/browse',
    '/complaints',
    '/complaint/'
  ]
  return !hidePaths.some(path => route.path.startsWith(path))
})
</script>

