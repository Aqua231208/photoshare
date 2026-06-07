export interface Complaint {
  complaintId: number
  orderId: number
  orderNo: string
  orderAmount: number
  orderStatus: number // 0=待支付，1=已支付，2=已取消，3=已完成
  orderStatusDesc: string
  imageId: number
  imageTitle: string
  imageThumbUrl: string
  complainantId: number
  complainantName: string
  respondentId: number
  respondentName: string
  complaintType: number // 1=商品不符，2=质量问题，3=未发货，4=其他
  complaintTypeDesc: string
  complaintReason?: string
  complaintStatus: number // 0=待处理，1=已处理，2=已驳回
  complaintStatusDesc: string
  handlerId?: number
  handlerName?: string
  handleTime?: string
  handleRemark?: string
  createTime: string
}

export interface ComplaintListResponse {
  total?: number
  pages?: number
  size?: number
  current?: number
  list?: Complaint[]
  records?: Complaint[] // MyBatis-Plus 分页格式
}

