import { afterEach, describe, expect, it, vi } from 'vitest'
import axios, { AxiosHeaders, type AxiosAdapter, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import api, { configureAuthHandlers } from './client'

const originalAdapter = api.defaults.adapter

const unauthorized = (config: InternalAxiosRequestConfig) => {
  const retryConfig = {
    url: config.url,
    method: config.method,
    headers: new AxiosHeaders({ Authorization: config.headers.get('Authorization') }),
    _retry: (config as InternalAxiosRequestConfig & { _retry?: boolean })._retry,
  } as InternalAxiosRequestConfig & { _retry?: boolean }
  return Object.assign(new Error('Unauthorized'), {
    isAxiosError: true,
    config: retryConfig,
    response: { status: 401 },
  })
}

describe('api client auth refresh', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    api.defaults.adapter = originalAdapter
  })

  it('refreshes an expired access token and retries the original request', async () => {
    let currentAccessToken = 'expired-token'
    let currentRefreshToken = 'refresh-1'
    const onRefreshed = vi.fn()
    const onAuthFailure = vi.fn()
    configureAuthHandlers({
      getAccessToken: () => currentAccessToken,
      getRefreshToken: () => currentRefreshToken,
      onRefreshed: (auth) => {
        currentAccessToken = auth.accessToken
        currentRefreshToken = auth.refreshToken
        onRefreshed(auth)
      },
      onAuthFailure,
    })
    const refreshedAuth = {
      accessToken: 'fresh-token',
      refreshToken: 'refresh-2',
      user: { id: 'user-1', email: 'user@example.com', displayName: 'User', role: 'EDITOR' as const },
    }
    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({ data: refreshedAuth })

    const authHeaders: Array<string | undefined> = []
    const adapter: AxiosAdapter = async (config) => {
      const authHeader = config.headers.get('Authorization') as string | undefined
      authHeaders.push(authHeader)
      if (authHeader === 'Bearer fresh-token') {
        return {
          data: { ok: true },
          status: 200,
          statusText: 'OK',
          headers: {},
          config,
        } as AxiosResponse
      }
      throw unauthorized(config)
    }
    api.defaults.adapter = adapter

    const response = await api.get('/workflows')

    expect(response.data).toEqual({ ok: true })
    expect(authHeaders).toEqual(['Bearer expired-token', 'Bearer fresh-token'])
    expect(postSpy).toHaveBeenCalledWith('/api/auth/refresh', { refreshToken: 'refresh-1' })
    expect(onRefreshed).toHaveBeenCalledWith(refreshedAuth)
    expect(onAuthFailure).not.toHaveBeenCalled()
  })

  it('clears auth when the refresh token is rejected', async () => {
    const onRefreshed = vi.fn()
    const onAuthFailure = vi.fn()
    configureAuthHandlers({
      getAccessToken: () => 'expired-token',
      getRefreshToken: () => 'bad-refresh',
      onRefreshed,
      onAuthFailure,
    })
    vi.spyOn(axios, 'post').mockRejectedValue(new Error('refresh rejected'))
    api.defaults.adapter = async (config) => {
      throw unauthorized(config)
    }

    await expect(api.get('/workflows')).rejects.toBeTruthy()

    expect(onAuthFailure).toHaveBeenCalledTimes(1)
    expect(onRefreshed).not.toHaveBeenCalled()
  })

  it('clears auth when the retried request is still unauthorized', async () => {
    const onAuthFailure = vi.fn()
    configureAuthHandlers({
      getAccessToken: () => 'expired-token',
      getRefreshToken: () => 'refresh-1',
      onRefreshed: vi.fn(),
      onAuthFailure,
    })
    const refreshedAuth = {
      accessToken: 'fresh-token',
      refreshToken: 'refresh-2',
      user: { id: 'user-1', email: 'user@example.com', displayName: 'User', role: 'EDITOR' as const },
    }
    vi.spyOn(axios, 'post').mockResolvedValue({ data: refreshedAuth })
    api.defaults.adapter = async (config) => {
      throw unauthorized(config)
    }

    await expect(api.get('/workflows')).rejects.toBeTruthy()

    expect(onAuthFailure).toHaveBeenCalledTimes(1)
  })
})
