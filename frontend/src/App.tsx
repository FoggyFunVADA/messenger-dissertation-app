import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Layout from '@/components/Layout';
import ProtectedRoute from '@/components/ProtectedRoute';
import LoginPage from '@/pages/LoginPage';
import RegisterPage from '@/pages/RegisterPage';
import MessengerPage from '@/pages/MessengerPage';
import ContactsPage from '@/pages/ContactsPage';
import SearchPage from '@/pages/SearchPage';
import BenchmarkPage from '@/pages/BenchmarkPage';
import AdminUsersPage from '@/pages/AdminUsersPage';
import AIPage from '@/pages/AIPage';
import ProfilePage from '@/pages/ProfilePage';
import NotificationsPage from '@/pages/NotificationsPage';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route path="/messenger" element={<MessengerPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/contacts" element={<ContactsPage />} />
            <Route path="/search" element={<SearchPage />} />
            <Route path="/ai" element={<AIPage />} />
            <Route path="/profile" element={<ProfilePage />} />
          </Route>
        </Route>
        <Route element={<ProtectedRoute requiredRole="ADMIN" />}>
          <Route element={<Layout />}>
            <Route path="/benchmark" element={<BenchmarkPage />} />
            <Route path="/admin/users" element={<AdminUsersPage />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/messenger" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
