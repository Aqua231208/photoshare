import request from '@/utils/request'
import type {
  CreateOrderParams,
  Order,
  OrderListParams,
  OrderListResponse,
  PayOrderParams,
  PayOrderResponse
} from '@/types/order'

// 创建订单
export function createOrder(params: CreateOrderParams) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post<{
    orderId: number
    orderNo: string
    amount: number
    expireTime: string
    countdown: number
  }>('/order/create', null, { params: { imageId: params.imageId } })
}

// 获取订单详情
export function getOrderDetail(orderId: number) {
  return request.get<Order>('/order/detail', { params: { orderId } })
}

// 支付订单
export function payOrder(params: PayOrderParams) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post<PayOrderResponse>(
    '/order/pay',
    null,
    { params: { orderId: params.orderId, payType: params.payType } }
  )
}

// 取消订单
export function cancelOrder(orderId: number) {
  // 后端使用 @RequestParam，需要作为查询参数传递
  return request.post('/order/cancel', null, { params: { orderId } })
}

// 获取订单列表
export function getOrderList(params: OrderListParams) {
  return request.get<OrderListResponse>('/order/list', { params })
}

