import { http, unwrapResponse } from '@/api/http'
import type {
  DataSourceVO,
  JobSubmitVO,
  PageResponse,
  SourceSyncJobCreateRequest,
  SourceSyncJobVO,
} from '@/types/api'

export function fetchDataSources(): Promise<PageResponse<DataSourceVO>> {
  return unwrapResponse<PageResponse<DataSourceVO>>(http.get('/admin/data-sources', { params: { pageNo: 1, pageSize: 20 } }))
}

export function fetchSourceSyncJobs(): Promise<PageResponse<SourceSyncJobVO>> {
  return unwrapResponse<PageResponse<SourceSyncJobVO>>(http.get('/admin/source-sync-jobs', { params: { pageNo: 1, pageSize: 10 } }))
}

export function createSourceSyncJob(payload: SourceSyncJobCreateRequest): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post('/admin/source-sync-jobs', payload))
}
