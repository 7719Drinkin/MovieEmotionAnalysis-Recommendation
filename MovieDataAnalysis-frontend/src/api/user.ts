import { http, unwrapResponse } from '@/api/http'
import type {
  ChangePasswordRequest,
  PageResponse,
  UpdateProfileRequest,
  UserProfileVO,
  UserRatingVO,
  UserReviewPageParams,
  UserReviewVO,
} from '@/types/api'

export function fetchMyProfile(): Promise<UserProfileVO> {
  return unwrapResponse<UserProfileVO>(http.get('/users/me/profile'))
}

export function updateMyProfile(payload: UpdateProfileRequest): Promise<UserProfileVO> {
  return unwrapResponse<UserProfileVO>(http.put('/users/me/profile', payload))
}

export function changeMyPassword(payload: ChangePasswordRequest): Promise<void> {
  return unwrapResponse<void>(http.put('/users/me/password', payload))
}

export function fetchMyReviews(params: UserReviewPageParams = {}): Promise<PageResponse<UserReviewVO>> {
  return unwrapResponse<PageResponse<UserReviewVO>>(
    http.get('/users/me/reviews', { params: { pageNo: 1, pageSize: 5, ...params } }),
  )
}

export function fetchMyRatings(pageNo = 1, pageSize = 5): Promise<PageResponse<UserRatingVO>> {
  return unwrapResponse<PageResponse<UserRatingVO>>(
    http.get('/users/me/ratings', { params: { pageNo, pageSize } }),
  )
}
