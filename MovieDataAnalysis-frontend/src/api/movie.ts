import { http, unwrapResponse } from '@/api/http'
import type {
  GenreVO,
  MovieCardVO,
  MovieCreditVO,
  MovieDetailVO,
  MovieMediaVO,
  MoviePageParams,
  PageResponse,
} from '@/types/api'

export function fetchGenres(): Promise<GenreVO[]> {
  return unwrapResponse<GenreVO[]>(http.get('/genres'))
}

export function fetchMovies(params: MoviePageParams): Promise<PageResponse<MovieCardVO>> {
  return unwrapResponse<PageResponse<MovieCardVO>>(http.get('/movies', { params }))
}

export function fetchMovieDetail(movieId: number): Promise<MovieDetailVO> {
  return unwrapResponse<MovieDetailVO>(http.get(`/movies/${movieId}`))
}

export function recordMovieView(movieId: number): Promise<void> {
  return unwrapResponse<void>(http.post(`/movies/${movieId}/views`))
}

export function fetchMovieCredits(movieId: number): Promise<MovieCreditVO[]> {
  return unwrapResponse<MovieCreditVO[]>(http.get(`/movies/${movieId}/credits`))
}

export function fetchMovieMedia(movieId: number): Promise<MovieMediaVO> {
  return unwrapResponse<MovieMediaVO>(http.get(`/movies/${movieId}/media`))
}
