import { http, unwrapResponse } from '@/api/http'
import type { FileUploadVO } from '@/types/api'

export function uploadImage(file: File): Promise<FileUploadVO> {
  const formData = new FormData()
  formData.append('file', file)
  return unwrapResponse<FileUploadVO>(http.post('/files/images', formData))
}
