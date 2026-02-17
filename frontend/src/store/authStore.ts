import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { LoginResponse, Role } from '../types/api';

export interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  roles: Role[];
  expiresAt: string | null;
  isAuthenticated: boolean;
  login: (payload: LoginResponse) => void;
  logout: () => void;
  setAccessToken: (token: string, expiresAt: string) => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      refreshToken: null,
      roles: [],
      expiresAt: null,
      isAuthenticated: false,
      login: (payload) =>
        set({
          accessToken: payload.token,
          refreshToken: payload.refreshToken,
          roles: payload.roles,
          expiresAt: payload.expiresAt,
          isAuthenticated: true,
        }),
      logout: () =>
        set({
          accessToken: null,
          refreshToken: null,
          roles: [],
          expiresAt: null,
          isAuthenticated: false,
        }),
      setAccessToken: (token, expiresAt) =>
        set((state) => ({
          accessToken: token,
          expiresAt,
          isAuthenticated: !!token,
          refreshToken: state.refreshToken,
          roles: state.roles,
        })),
    }),
    {
      name: 'cloudinfra-auth-store',
      partialize: (state) => ({
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        roles: state.roles,
        expiresAt: state.expiresAt,
        isAuthenticated: state.isAuthenticated,
      }),
    },
  ),
);
