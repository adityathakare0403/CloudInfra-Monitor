import axios, { type AxiosRequestHeaders } from 'axios';
import dayjs from 'dayjs';
import { useAuthStore } from '../store/authStore';
import type { TokenRefreshResponse } from '../types/api';

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api';

const api = axios.create({
  baseURL,
  timeout: 10_000,
});

let isRefreshing = false;
let refreshPromise: Promise<string> | null = null;

api.interceptors.request.use((config) => {
  const { accessToken } = useAuthStore.getState();
  if (accessToken) {
    if (!config.headers) {
      config.headers = {} as AxiosRequestHeaders;
    }
    (config.headers as Record<string, string>).Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { response, config } = error;
    if (!response) {
      return Promise.reject(error);
    }

    if (response.status === 401 && !config.__isRetryRequest) {
      try {
        const token = await refreshAccessToken();
        config.__isRetryRequest = true;
        if (!config.headers) {
          config.headers = {} as AxiosRequestHeaders;
        }
        (config.headers as Record<string, string>).Authorization = `Bearer ${token}`;
        return api.request(config);
      } catch (refreshErr) {
        useAuthStore.getState().logout();
        return Promise.reject(refreshErr);
      }
    }

    return Promise.reject(error);
  },
);

async function refreshAccessToken(): Promise<string> {
  const store = useAuthStore.getState();
  if (!store.refreshToken) {
    throw new Error('Missing refresh token');
  }
  if (isRefreshing && refreshPromise) {
    return refreshPromise;
  }
  const expiresAt = store.expiresAt ? dayjs(store.expiresAt) : null;
  if (expiresAt && expiresAt.isAfter(dayjs().add(1, 'minute'))) {
    return store.accessToken ?? '';
  }
  isRefreshing = true;
  refreshPromise = api
    .post<TokenRefreshResponse>('/auth/refresh', { refreshToken: store.refreshToken })
    .then((res) => {
      const token = res.data.token;
      store.setAccessToken(token, res.data.expiresAt);
      return token;
    })
    .finally(() => {
      isRefreshing = false;
      refreshPromise = null;
    });
  return refreshPromise;
}

export default api;
