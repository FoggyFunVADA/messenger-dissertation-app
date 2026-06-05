import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { notificationApi, type Notification } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Trash2 } from 'lucide-react';

const formatDate = (value: string) =>
  new Intl.DateTimeFormat('ru-RU', {
    hour: '2-digit',
    minute: '2-digit',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(value)).replace(',', '');

export default function NotificationsPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const { data } = useQuery({
    queryKey: ['notifications'],
    queryFn: () => notificationApi.list(0, 50).then((r) => r.data),
  });

  const notifications = data?.content || [];

  const openNotification = async (notification: Notification) => {
    if (!notification.read) {
      await notificationApi.markRead(notification.id);
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] });
    }
    if (notification.chatId) {
      navigate(`/messenger?chatId=${notification.chatId}`);
    }
  };

  const markAllRead = async () => {
    await notificationApi.markAllRead();
    queryClient.invalidateQueries({ queryKey: ['notifications'] });
    queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] });
  };

  const deleteNotification = async (notificationId: string) => {
    await notificationApi.delete(notificationId);
    queryClient.invalidateQueries({ queryKey: ['notifications'] });
    queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] });
  };

  const deleteAllNotifications = async () => {
    await notificationApi.deleteAll();
    queryClient.invalidateQueries({ queryKey: ['notifications'] });
    queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] });
  };

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold">Уведомления</h1>
        <div className="flex gap-2">
          <Button variant="secondary" onClick={markAllRead} disabled={notifications.every((item) => item.read)}>
            Прочитать всё
          </Button>
          <Button variant="danger" onClick={deleteAllNotifications} disabled={notifications.length === 0}>
            <Trash2 size={16} />
            Удалить всё
          </Button>
        </div>
      </div>

      <div className="space-y-3">
        {notifications.length === 0 ? (
          <div className="rounded-xl bg-white p-6 text-center text-slate-400 shadow-sm">
            Уведомлений пока нет
          </div>
        ) : (
          notifications.map((notification) => (
            <div
              key={notification.id}
              onClick={() => openNotification(notification)}
              className={`w-full cursor-pointer rounded-xl border p-4 text-left shadow-sm transition hover:border-primary-200 ${
                notification.read ? 'border-slate-100 bg-white' : 'border-primary-100 bg-primary-50'
              }`}
            >
              <div className="mb-1 flex items-center justify-between gap-3">
                <p className="font-semibold">{notification.title}</p>
                <div className="flex items-center gap-2">
                  <span className="text-xs text-slate-400">{formatDate(notification.createdAt)}</span>
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={(event) => {
                      event.stopPropagation();
                      deleteNotification(notification.id);
                    }}
                    title="Удалить уведомление"
                  >
                    <Trash2 size={16} />
                  </Button>
                </div>
              </div>
              <p className="text-sm text-slate-600">{notification.body}</p>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
