import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { adminUserApi, type User } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Shield, Trash2, UserCheck, UserX } from 'lucide-react';

const emptyForm = {
  username: '',
  email: '',
  displayName: '',
  role: 'USER' as 'USER' | 'ADMIN',
  password: '',
};

export default function AdminUsersPage() {
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [selectedUser, setSelectedUser] = useState<User | null>(null);
  const [form, setForm] = useState(emptyForm);
  const queryClient = useQueryClient();

  const { data, isFetching, isError, error } = useQuery({
    queryKey: ['admin-users', query, page],
    queryFn: () => adminUserApi.list(query, page, 20).then((r) => r.data),
  });
  const users = data?.content || [];

  useEffect(() => {
    if (!selectedUser) {
      setForm(emptyForm);
      return;
    }
    setForm({
      username: selectedUser.username,
      email: selectedUser.email,
      displayName: selectedUser.displayName,
      role: selectedUser.role || 'USER',
      password: '',
    });
  }, [selectedUser]);

  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: ['admin-users'] });
  };

  const handleSave = async () => {
    if (!selectedUser) return;
    const payload = {
      username: form.username,
      email: form.email,
      displayName: form.displayName,
      role: form.role,
      password: form.password.trim() ? form.password : undefined,
    };
    const { data: updated } = await adminUserApi.update(selectedUser.id, payload);
    setSelectedUser(updated);
    setForm((prev) => ({ ...prev, password: '' }));
    await refresh();
  };

  const handleBlockToggle = async (user: User) => {
    const { data: updated } = user.blocked
      ? await adminUserApi.unblock(user.id)
      : await adminUserApi.block(user.id);
    setSelectedUser((current) => current?.id === user.id ? updated : current);
    await refresh();
  };

  const handleDelete = async (user: User) => {
    await adminUserApi.delete(user.id);
    if (selectedUser?.id === user.id) {
      setSelectedUser(null);
    }
    await refresh();
  };

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Пользователи</h1>
          <p className="text-sm text-slate-500">Управление аккаунтами, ролями, блокировкой и паролями</p>
        </div>
        <Shield className="text-primary-600" />
      </div>

      {isError && (
        <div className="mb-4 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          Не удалось загрузить пользователей. Перезапустите backend (нужен эндпоинт GET /api/users/admin).
          {(error as { response?: { data?: { message?: string } } })?.response?.data?.message
            ? ` ${(error as { response?: { data?: { message?: string } } }).response?.data?.message}`
            : ''}
        </div>
      )}

      <div className="mb-4 flex gap-2 rounded-xl bg-white p-4 shadow-sm">
        <Input
          value={query}
          onChange={(event) => {
            setQuery(event.target.value);
            setPage(0);
          }}
          placeholder="Поиск по username, email или имени..."
          className="flex-1"
        />
        <Button variant="secondary" disabled={isFetching}>
          {isFetching ? 'Обновление...' : 'Найти'}
        </Button>
      </div>

      <div className="grid gap-6 xl:grid-cols-[1fr_380px]">
        <div className="rounded-xl bg-white p-4 shadow-sm">
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b text-left text-slate-500">
                  <th className="pb-2 pr-4">Пользователь</th>
                  <th className="pb-2 pr-4">Email</th>
                  <th className="pb-2 pr-4">Роль</th>
                  <th className="pb-2 pr-4">Статус</th>
                  <th className="pb-2">Действия</th>
                </tr>
              </thead>
              <tbody>
                {users.map((user) => (
                  <tr key={user.id} className="border-b border-slate-100">
                    <td className="py-2 pr-4">
                      <button className="text-left font-medium text-primary-700" onClick={() => setSelectedUser(user)}>
                        {user.displayName || user.username}
                      </button>
                      <p className="text-xs text-slate-400">@{user.username}</p>
                    </td>
                    <td className="py-2 pr-4">{user.email}</td>
                    <td className="py-2 pr-4">{user.role}</td>
                    <td className="py-2 pr-4">
                      {user.deleted ? 'Удалён' : user.blocked ? 'Заблокирован' : 'Активен'}
                    </td>
                    <td className="py-2">
                      <div className="flex flex-wrap gap-2">
                        <Button size="sm" variant="secondary" onClick={() => setSelectedUser(user)}>
                          Открыть
                        </Button>
                        <Button size="sm" variant={user.blocked ? 'secondary' : 'danger'} onClick={() => handleBlockToggle(user)}>
                          {user.blocked ? <UserCheck size={14} /> : <UserX size={14} />}
                          {user.blocked ? 'Разблокировать' : 'Блокировать'}
                        </Button>
                        <Button size="sm" variant="danger" onClick={() => handleDelete(user)} disabled={user.deleted}>
                          <Trash2 size={14} />
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data && data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between text-sm text-slate-500">
              <span>Страница {data.page + 1} из {data.totalPages}</span>
              <div className="flex gap-2">
                <Button size="sm" variant="secondary" disabled={data.first} onClick={() => setPage((p) => p - 1)}>Назад</Button>
                <Button size="sm" variant="secondary" disabled={data.last} onClick={() => setPage((p) => p + 1)}>Вперёд</Button>
              </div>
            </div>
          )}
        </div>

        <div className="rounded-xl bg-white p-4 shadow-sm">
          {selectedUser ? (
            <div className="space-y-3">
              <h2 className="font-semibold">Данные пользователя</h2>
              <Input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} placeholder="Username" />
              <Input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="Email" />
              <Input value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} placeholder="Имя" />
              <select
                value={form.role}
                onChange={(e) => setForm({ ...form, role: e.target.value as 'USER' | 'ADMIN' })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option value="USER">USER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
              <Input
                type="password"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="Новый пароль (опционально)"
              />
              <div className="rounded-lg bg-slate-50 p-3 text-xs text-slate-500">
                <p>ID: {selectedUser.id}</p>
                <p>Создан: {selectedUser.createdAt ? new Date(selectedUser.createdAt).toLocaleString() : '-'}</p>
                <p>Обновлён: {selectedUser.updatedAt ? new Date(selectedUser.updatedAt).toLocaleString() : '-'}</p>
              </div>
              <Button className="w-full" onClick={handleSave}>Сохранить</Button>
            </div>
          ) : (
            <p className="text-sm text-slate-400">Выберите пользователя из таблицы</p>
          )}
        </div>
      </div>
    </div>
  );
}
