import { describe, expect, it } from 'vitest'
import { appRoutes } from '@/router/routes'

describe('app routes', () => {
  it('contains the major first-stage pages', () => {
    const mainRoute = appRoutes.find((route) => route.path === '/')
    const childPaths = Array.isArray(mainRoute?.children)
      ? mainRoute.children.map((route) => route.path)
      : []

    expect(childPaths).toEqual(expect.arrayContaining(['', 'movies', 'analytics', 'community', 'admin']))
  })
})
