import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '@/store/authStore';

interface ProtectedRouteProps {
  requiredRole?: 'USER' | 'ADMIN';
}

export default function ProtectedRoute({ requiredRole }: ProtectedRouteProps) {
  const token = useAuthStore((s) => s.token);
  const role = useAuthStore((s) => s.role);
  if (!token) return <Navigate to="/login" replace />;
  if (requiredRole === 'ADMIN' && role !== 'ADMIN') return <Navigate to="/messenger" replace />;
  return <Outlet />;
}
