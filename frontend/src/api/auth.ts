import api from './client';
import type { LoginResponse, TokenRefreshResponse } from '../types/api';

export async function login(username: string, password: string): Promise<LoginResponse> {
  const { data } = await api.post<LoginResponse>('/auth/login', { username, password });
  return data;
}

export async function refreshToken(refreshTokenValue: string): Promise<TokenRefreshResponse> {
  const { data } = await api.post<TokenRefreshResponse>('/auth/refresh', { refreshToken: refreshTokenValue });
  return data;
}
