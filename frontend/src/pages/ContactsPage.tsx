import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { contactApi, userApi, chatApi } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import UserAvatar from '@/components/UserAvatar';
import { UserPlus, Check, Trash2, MessageSquare } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

interface Contact {
  id: string;
  status: string;
  direction: 'INCOMING' | 'OUTGOING';
  contact: { id: string; username: string; displayName: string; avatarUrl?: string };
}

export default function ContactsPage() {
  const [search, setSearch] = useState('');
  const [searchResults, setSearchResults] = useState<{ id: string; username: string; displayName: string; avatarUrl?: string }[]>([]);
  const [searchError, setSearchError] = useState('');
  const [contactsPage, setContactsPage] = useState(0);
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const { data: outgoingResponse } = useQuery({
    queryKey: ['contacts', 'outgoing', contactsPage],
    queryFn: () => contactApi.outgoing(contactsPage, 50).then((r) => r.data),
  });
  const { data: incomingResponse } = useQuery({
    queryKey: ['contacts', 'incoming'],
    queryFn: () => contactApi.incoming(0, 50).then((r) => r.data),
  });
  const outgoingContacts = (outgoingResponse?.content || []) as Contact[];
  const incomingRequests = (incomingResponse?.content || []) as Contact[];
  const acceptedContacts = outgoingContacts.filter((contact) => contact.status === 'ACCEPTED');
  const outgoingRequests = outgoingContacts.filter((contact) => contact.status === 'PENDING');

  const handleSearch = async () => {
    if (!search.trim()) return;
    setSearchError('');
    try {
      const { data } = await userApi.search(search);
      setSearchResults(Array.isArray(data) ? data : data.content || []);
    } catch {
      setSearchResults([]);
      setSearchError('Не удалось выполнить поиск');
    }
  };

  const handleRequest = async (userId: string) => {
    await contactApi.request(userId);
    setSearchResults((prev) => prev.filter((user) => user.id !== userId));
    queryClient.invalidateQueries({ queryKey: ['contacts'] });
  };

  const handleAccept = async (contactId: string) => {
    await contactApi.accept(contactId);
    queryClient.invalidateQueries({ queryKey: ['contacts'] });
  };

  const handleDelete = async (contactId: string) => {
    await contactApi.delete(contactId);
    queryClient.invalidateQueries({ queryKey: ['contacts'] });
  };

  const handleOpenChat = async (userId: string) => {
    const { data } = await chatApi.createDirect(userId);
    queryClient.invalidateQueries({ queryKey: ['chats'] });
    navigate(`/messenger?chatId=${data.id}`);
  };

  return (
    <div className="h-full overflow-y-auto p-6">
      <h1 className="mb-6 text-2xl font-bold">Контакты</h1>

      <div className="mb-8 rounded-xl bg-white p-4 shadow-sm">
        <h2 className="mb-3 font-semibold">Найти пользователя</h2>
        <div className="flex gap-2">
          <Input
            placeholder="Имя или username..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
          />
          <Button onClick={handleSearch}>Поиск</Button>
        </div>
        {searchError && <p className="mt-2 text-sm text-red-600">{searchError}</p>}
        {searchResults.length > 0 && (
          <div className="mt-3 space-y-2">
            {searchResults.map((u) => (
              <div key={u.id} className="flex items-center justify-between rounded-lg border p-3">
                <div className="flex items-center gap-3">
                  <UserAvatar name={u.displayName || u.username} avatarUrl={u.avatarUrl} />
                  <div>
                    <p className="font-medium">{u.displayName}</p>
                    <p className="text-sm text-slate-500">@{u.username}</p>
                  </div>
                </div>
                <Button size="sm" onClick={() => handleRequest(u.id)}>
                  <UserPlus size={16} className="mr-1" /> Добавить
                </Button>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="rounded-xl bg-white p-4 shadow-sm">
        <h2 className="mb-3 font-semibold">Входящие заявки ({incomingRequests.length})</h2>
        {incomingRequests.length === 0 ? (
          <p className="mb-6 text-slate-400">Входящих заявок нет</p>
        ) : (
          <div className="mb-6 space-y-2">
            {incomingRequests.map((c) => (
              <div key={c.id} className="flex items-center justify-between rounded-lg border p-3">
                <div className="flex items-center gap-3">
                  <UserAvatar name={c.contact.displayName || c.contact.username} avatarUrl={c.contact.avatarUrl} />
                  <div>
                    <p className="font-medium">{c.contact.displayName}</p>
                    <p className="text-sm text-slate-500">@{c.contact.username} · хочет добавить вас</p>
                  </div>
                </div>
                <div className="flex gap-2">
                  <Button size="sm" variant="secondary" onClick={() => handleAccept(c.id)}>
                    <Check size={16} className="mr-1" /> Принять
                  </Button>
                  <Button size="sm" variant="ghost" onClick={() => handleDelete(c.id)}>
                    <Trash2 size={16} className="text-red-500" />
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}

        <h2 className="mb-3 font-semibold">Исходящие заявки ({outgoingRequests.length})</h2>
        {outgoingRequests.length === 0 ? (
          <p className="mb-6 text-slate-400">Исходящих заявок нет</p>
        ) : (
          <div className="mb-6 space-y-2">
            {outgoingRequests.map((c) => (
              <div key={c.id} className="flex items-center justify-between rounded-lg border p-3">
                <div className="flex items-center gap-3">
                  <UserAvatar name={c.contact.displayName || c.contact.username} avatarUrl={c.contact.avatarUrl} />
                  <div>
                    <p className="font-medium">{c.contact.displayName}</p>
                    <p className="text-sm text-slate-500">@{c.contact.username} · заявка отправлена</p>
                  </div>
                </div>
                <Button size="sm" variant="ghost" onClick={() => handleDelete(c.id)}>
                  <Trash2 size={16} className="text-red-500" />
                </Button>
              </div>
            ))}
          </div>
        )}

        <h2 className="mb-3 font-semibold">Мои контакты ({acceptedContacts.length})</h2>
        {acceptedContacts.length === 0 ? (
          <p className="text-slate-400">Контактов пока нет</p>
        ) : (
          <div className="space-y-2">
            {acceptedContacts.map((c) => (
              <div key={c.id} className="flex items-center justify-between rounded-lg border p-3">
                <div className="flex items-center gap-3">
                  <UserAvatar name={c.contact.displayName || c.contact.username} avatarUrl={c.contact.avatarUrl} />
                  <div>
                    <p className="font-medium">{c.contact.displayName}</p>
                    <p className="text-sm text-slate-500">@{c.contact.username} · в контактах</p>
                  </div>
                </div>
                <div className="flex gap-2">
                  <Button size="sm" variant="secondary" onClick={() => handleOpenChat(c.contact.id)}>
                    <MessageSquare size={16} className="mr-1" /> Написать
                  </Button>
                  <Button size="sm" variant="ghost" onClick={() => handleDelete(c.id)}>
                    <Trash2 size={16} className="text-red-500" />
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}
        {outgoingResponse && outgoingResponse.totalPages > 1 && (
          <div className="mt-4 flex items-center justify-between text-sm text-slate-500">
            <span>Страница {outgoingResponse.page + 1} из {outgoingResponse.totalPages}</span>
            <div className="flex gap-2">
              <Button size="sm" variant="secondary" disabled={outgoingResponse.first} onClick={() => setContactsPage((p) => p - 1)}>
                Назад
              </Button>
              <Button size="sm" variant="secondary" disabled={outgoingResponse.last} onClick={() => setContactsPage((p) => p + 1)}>
                Вперёд
              </Button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
