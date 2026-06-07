export interface CreateOrderParams {
  imageId: number
}

export interface Order {
  orderId: number
  orderNo: string
  amount: number
  orderStatus: number // 0=待支付，1=已支付，2=已取消，3=已完成
  createTime: string
  expireTime?: string
  countdown?: number
  payTime?: string
  buyer?: {
    userId: number
    username: string
    avatar: string
  }
  seller?: {
    userId: number
    username: string
    avatar: string
  }
  image: {
    imageId: number
    thumbUrl: string
    title?: string // 接口文档中没有，但保留以兼容现有代码
  }
  otherUser?: {
    userId: number
    username: string
    avatar: string
  }
}

export interface OrderListParams {
  orderType: number // 0=待支付，1=我卖出的，2=我买到的，3=待评价
  pageNum: number
  pageSize: number
}

export interface OrderListResponse {
  total?: number
  pages?: number
  size?: number
  current?: number
  list?: Order[]
  records?: Order[] // MyBatis-Plus 分页格式
}

export interface PayOrderParams {
  orderId: number
  payType: number // 1=支付宝
}

export interface PayOrderResponse {
  payUrl: string
  orderStatus: number
}

