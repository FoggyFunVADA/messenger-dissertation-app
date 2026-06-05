import { create } from 'zustand';
import { persist } from 'zustand/middleware';

interface AuthState {
  token: string | null;
  userId: string | null;
  username: string | null;
  displayName: string | null;
  role: 'USER' | 'ADMIN' | null;
  setAuth: (data: { token: string; userId: string; username: string; displayName: string; role: 'USER' | 'ADMIN' }) => void;
  logout: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      userId: null,
      username: null,
      displayName: null,
      role: null,
      setAuth: (data) => {
        localStorage.setItem('token', data.token);
        set(data);
      },
      logout: () => {
        localStorage.removeItem('token');
        set({ token: null, userId: null, username: null, displayName: null, role: null });
      },
    }),
    { name: 'auth-storage' }
  )
);
