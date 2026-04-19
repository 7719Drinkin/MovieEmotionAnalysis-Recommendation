import { http, unwrapResponse } from '@/api/http'
import type { GenreVO, MovieCardVO, MovieDetailVO, MoviePageParams, PageResponse } from '@/types/api'

export function fetchGenres(): Promise<GenreVO[]> {
  return unwrapResponse<GenreVO[]>(http.get('/genres'))
}

export function fetchMovies(params: MoviePageParams): Promise<PageResponse<MovieCardVO>> {
  return unwrapResponse<PageResponse<MovieCardVO>>(http.get('/movies', { params }))
}

export function fetchMovieDetail(movieId: number): Promise<MovieDetailVO> {
  return unwrapResponse<MovieDetailVO>(http.get(`/movies/${movieId}`))
}
