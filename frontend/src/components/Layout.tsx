import { useEffect, useRef } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import type { StompSubscription } from '@stomp/stompjs';
import { useAuthStore } from '@/store/authStore';
import { notificationApi } from '@/lib/api';
import { MessageSquare, Users, Search, BarChart3, Bot, User, LogOut, Bell } from 'lucide-react';
import { cn } from '@/lib/utils';
import { connectWebSocket, disconnectWebSocket, onWebSocketConnected, subscribeToNotifications } from '@/lib/websocket';
import AppLogo from '@/components/AppLogo';

const navItems = [
  { to: '/messenger', icon: MessageSquare, label: 'Чаты' },
  { to: '/notifications', icon: Bell, label: 'Уведомления' },
  { to: '/contacts', icon: Users, label: 'Контакты' },
  { to: '/search', icon: Search, label: 'Поиск' },
  { to: '/benchmark', icon: BarChart3, label: 'Бенчмарки', adminOnly: true },
  { to: '/admin/users', icon: User, label: 'Пользователи', adminOnly: true },
  { to: '/ai', icon: Bot, label: 'AI' },
  { to: '/profile', icon: User, label: 'Профиль' },
];

export default function Layout() {
  const { displayName, role, token, logout } = useAuthStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const notificationSubscriptionRef = useRef<StompSubscription | null>(null);
  const visibleNavItems = navItems.filter((item) => !item.adminOnly || role === 'ADMIN');

  const { data: unreadResponse } = useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: () => notificationApi.unreadCount().then((r) => r.data),
    refetchInterval: 30000,
  });

  useEffect(() => {
    if (!token) return;
    connectWebSocket(token, () => {});
    const removeConnectHandler = onWebSocketConnected((client) => {
      notificationSubscriptionRef.current?.unsubscribe();
      notificationSubscriptionRef.current = subscribeToNotifications(client, () => {
        queryClient.invalidateQueries({ queryKey: ['notifications'] });
        queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] });
        queryClient.invalidateQueries({ queryKey: ['chats'] });
      });
    });

    return () => {
      removeConnectHandler();
      notificationSubscriptionRef.current?.unsubscribe();
    };
  }, [token, queryClient]);

  const handleLogout = () => {
    disconnectWebSocket();
    logout();
    navigate('/login');
  };

  return (
    <div className="flex h-screen">
      <aside className="flex w-60 flex-col border-r border-slate-200 bg-white">
        <div className="border-b border-slate-200 p-4">
          <div className="flex items-center gap-3">
            <div className="min-w-0">
              <AppLogo className="mb-1" />
              <p className="truncate text-sm text-slate-500">{displayName}</p>
            </div>
          </div>
        </div>
        <nav className="flex-1 space-y-1 p-2">
          {visibleNavItems.map(({ to, icon: Icon, label }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-2 rounded-xl px-3 py-2.5 text-[15px] transition-colors',
                  isActive ? 'bg-primary-50 text-primary-700 font-medium' : 'text-slate-600 hover:bg-slate-50'
                )
              }
            >
              <Icon size={18} />
              <span className="flex-1">{label}</span>
              {to === '/notifications' && unreadResponse?.count ? (
                <span className="rounded-full bg-primary-600 px-2 py-0.5 text-xs text-white">
                  {unreadResponse.count}
                </span>
              ) : null}
            </NavLink>
          ))}
        </nav>
        <button
          onClick={handleLogout}
          className="flex items-center gap-2 border-t border-slate-200 p-4 text-sm text-slate-500 hover:text-red-600"
        >
          <LogOut size={18} />
          Выйти
        </button>
      </aside>
      <main className="flex-1 overflow-hidden">
        <Outlet />
      </main>
    </div>
  );
}
