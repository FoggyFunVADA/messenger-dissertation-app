import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { authApi, userApi } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import UserAvatar from '@/components/UserAvatar';

export default function ProfilePage() {
  const { displayName, username } = useAuthStore();
  const [name, setName] = useState(displayName || '');
  const [saved, setSaved] = useState(false);
  const queryClient = useQueryClient();

  const { data: user } = useQuery({
    queryKey: ['profile'],
    queryFn: () => authApi.me().then((r) => r.data),
  });

  const handleSave = async () => {
    await userApi.updateProfile({ displayName: name });
    setSaved(true);
    queryClient.invalidateQueries({ queryKey: ['profile'] });
    setTimeout(() => setSaved(false), 2000);
  };

  const handleAvatarChange = async (file?: File) => {
    if (!file) return;
    await userApi.updateAvatar(file);
    queryClient.invalidateQueries({ queryKey: ['profile'] });
  };

  return (
    <div className="h-full overflow-y-auto p-6">
      <h1 className="mb-6 text-2xl font-bold">Профиль</h1>
      <div className="max-w-md rounded-xl bg-white p-6 shadow-sm">
        <div className="mb-4 flex items-center gap-4">
          <UserAvatar name={user?.displayName || displayName || username || '?'} avatarUrl={user?.avatarUrl} className="h-16 w-16 text-2xl" />
          <label className="cursor-pointer rounded-lg border border-slate-200 px-3 py-2 text-sm hover:bg-slate-50">
            Загрузить аватарку
            <input
              type="file"
              accept="image/png,image/jpeg,image/webp"
              className="hidden"
              onChange={(event) => handleAvatarChange(event.target.files?.[0])}
            />
          </label>
        </div>
        <div className="space-y-4">
          <div>
            <label className="mb-1 block text-sm font-medium text-slate-500">Username</label>
            <p className="text-lg">{username}</p>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-slate-500">Email</label>
            <p>{user?.email}</p>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Отображаемое имя</label>
            <Input value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <Button onClick={handleSave}>{saved ? 'Сохранено!' : 'Сохранить'}</Button>
        </div>
      </div>
    </div>
  );
}
