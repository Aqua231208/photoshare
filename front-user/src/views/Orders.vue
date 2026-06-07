<template>
  <div class="orders-page">
    <van-nav-bar title="订单管理" left-arrow @click-left="$router.back()" />

    <van-grid :column-num="2" :border="false" class="order-menu">
      <van-grid-item @click="goToOrderList(0)">
        <van-icon name="clock-o" size="24" />
        <span>待支付</span>
      </van-grid-item>
      <van-grid-item @click="goToOrderList(1)">
        <van-icon name="shop-o" size="24" />
        <span>我卖出的</span>
      </van-grid-item>
      <van-grid-item @click="goToOrderList(2)">
        <van-icon name="shopping-cart-o" size="24" />
        <span>我买到的</span>
      </van-grid-item>
      <van-grid-item @click="$router.push('/complaints')">
        <van-icon name="warning-o" size="24" />
        <span>投诉订单</span>
      </van-grid-item>
    </van-grid>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const goToOrderList = (type: number) => {
  router.push(`/orders/${type}`)
}
</script>

<style scoped>
.orders-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.order-menu {
  margin-top: 0.5rem;
  background-color: #fff;
  padding: 1rem 0;
}

.order-menu .van-grid-item {
  padding: 1.5rem 0;
}

.order-menu .van-grid-item span {
  margin-top: 0.5rem;
  font-size: 0.875rem;
}
</style>

