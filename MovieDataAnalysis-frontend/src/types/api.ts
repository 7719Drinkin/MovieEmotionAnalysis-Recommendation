export interface ApiResponse<T> {
  code: string
  message: string
  data: T
  traceId: string
  timestamp: string
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  totalPages: number
  records: T[]
}
