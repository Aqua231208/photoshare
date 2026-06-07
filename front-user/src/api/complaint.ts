import request from '@/utils/request'

// 提交订单投诉
export function submitComplaint(params: {
  orderId: number
  complaintType: number
  complaintReason?: string
}) {
  return request.post('/complaint/submit', params)
}

// 获取我的投诉列表
export function getMyComplaintList(params: {
  pageNum: number
  pageSize: number
}) {
  return request.get('/complaint/my/list', { params })
}

