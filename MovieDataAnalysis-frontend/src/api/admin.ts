import { http, unwrapResponse } from '@/api/http'
import type {
  DataSourceVO,
  EtlJobCreateRequest,
  EtlJobVO,
  JobSubmitVO,
  JobLogVO,
  PageResponse,
  SourceSyncJobCreateRequest,
  SourceSyncJobDetailVO,
  SourceSyncJobVO,
} from '@/types/api'

export function fetchDataSources(): Promise<PageResponse<DataSourceVO>> {
  return unwrapResponse<PageResponse<DataSourceVO>>(http.get('/admin/data-sources', { params: { pageNo: 1, pageSize: 20 } }))
}

export function fetchSourceSyncJobs(): Promise<PageResponse<SourceSyncJobVO>> {
  return unwrapResponse<PageResponse<SourceSyncJobVO>>(http.get('/admin/source-sync-jobs', { params: { pageNo: 1, pageSize: 10 } }))
}

export function fetchEtlJobs(): Promise<PageResponse<EtlJobVO>> {
  return unwrapResponse<PageResponse<EtlJobVO>>(
    http.get('/admin/etl-jobs', { params: { pageNo: 1, pageSize: 10 } }),
  )
}

export function createSourceSyncJob(payload: SourceSyncJobCreateRequest): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post('/admin/source-sync-jobs', payload))
}

export function createEtlJob(payload: EtlJobCreateRequest): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post('/admin/etl-jobs', payload))
}

export function fetchSourceSyncJobDetail(jobId: number): Promise<SourceSyncJobDetailVO> {
  return unwrapResponse<SourceSyncJobDetailVO>(http.get(`/admin/source-sync-jobs/${jobId}`))
}

export function fetchSourceSyncJobLogs(jobId: number, pageNo = 1, pageSize = 30): Promise<PageResponse<JobLogVO>> {
  return unwrapResponse<PageResponse<JobLogVO>>(
    http.get(`/admin/source-sync-jobs/${jobId}/logs`, { params: { pageNo, pageSize } }),
  )
}

export function stopSourceSyncJob(jobId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/admin/source-sync-jobs/${jobId}/stop`))
}

export function retrySourceSyncJob(jobId: number): Promise<JobSubmitVO> {
  return unwrapResponse<JobSubmitVO>(http.post(`/admin/source-sync-jobs/${jobId}/retry`))
}
