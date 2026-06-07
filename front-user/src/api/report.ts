import request from '@/utils/request'

// 提交举报
export function submitReport(params: {
  imageId: number
  reportType: number
  reportReason?: string
}) {
  return request.post('/report/submit', params)
}

