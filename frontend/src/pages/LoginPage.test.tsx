import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, beforeEach, it, expect, vi } from 'vitest';
import { LoginPage } from './LoginPage';
import { useAuthStore } from '../store/authStore';
import type { LoginResponse } from '../types/api';
import { login } from '../api/auth';

const mockNavigate = vi.fn();

vi.mock('../api/auth', () => ({
  login: vi.fn<() => Promise<LoginResponse>>(),
}));

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual<typeof import('react-router-dom')>('react-router-dom');
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});
const loginMock = vi.mocked(login);

describe('LoginPage', () => {
  beforeEach(() => {
    loginMock.mockReset();
    loginMock.mockResolvedValue({
      token: 'token',
      refreshToken: 'refresh',
      expiresAt: new Date().toISOString(),
      roles: ['ADMIN'],
    });
    mockNavigate.mockReset();
    useAuthStore.getState().logout();
    localStorage.clear();
    sessionStorage.clear();
  });

  it('renders default credentials', () => {
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>,
    );

    expect(screen.getByLabelText(/username/i)).toHaveValue('admin');
    expect(screen.getByLabelText(/password/i)).toHaveValue('Admin@123');
  });

  it('submits credentials and navigates on success', async () => {
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>,
    );

    fireEvent.change(screen.getByLabelText(/username/i), { target: { value: ' analyst ' } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'secret' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(loginMock).toHaveBeenCalledWith('analyst', 'secret');
    });
    expect(mockNavigate).toHaveBeenCalledWith('/');
  });
});
