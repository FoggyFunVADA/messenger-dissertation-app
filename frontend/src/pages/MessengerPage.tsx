import { useEffect, useRef, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import { api, chatApi, contactApi, fileApi, type Chat, type FileResponse, type Message } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { connectWebSocket, onWebSocketConnected, subscribeToChat } from '@/lib/websocket';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import AuthImage from '@/components/AuthImage';
import UserAvatar from '@/components/UserAvatar';
import { Camera, CheckSquare, Edit3, FileText, Forward, MoreVertical, Paperclip, Plus, Send, Trash2, X } from 'lucide-react';
import type { StompSubscription } from '@stomp/stompjs';

interface Contact {
  status: string;
  contact: { id: string; username: string; displayName: string };
}

const formatMessageDate = (value: string) =>
  new Intl.DateTimeFormat('ru-RU', {
    hour: '2-digit',
    minute: '2-digit',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(value)).replace(',', '');

export default function MessengerPage() {
  const { token, userId } = useAuthStore();
  const [selectedChat, setSelectedChat] = useState<Chat | null>(null);
  const [messages, setMessages] = useState<Message[]>([]);
  const [messagesPage, setMessagesPage] = useState(0);
  const [hasOlderMessages, setHasOlderMessages] = useState(false);
  const [input, setInput] = useState('');
  const [filter, setFilter] = useState('');
  const [newChatMode, setNewChatMode] = useState<'direct' | 'group'>('direct');
  const [newChatUserId, setNewChatUserId] = useState('');
  const [groupTitle, setGroupTitle] = useState('');
  const [groupUserIds, setGroupUserIds] = useState<string[]>([]);
  const [chatsPage, setChatsPage] = useState(0);
  const [attachment, setAttachment] = useState<FileResponse | null>(null);
  const [previewImage, setPreviewImage] = useState<{ url: string; alt: string } | null>(null);
  const [uploading, setUploading] = useState(false);
  const [selectionMode, setSelectionMode] = useState(false);
  const [selectedMessageIds, setSelectedMessageIds] = useState<string[]>([]);
  const [chatMenuOpen, setChatMenuOpen] = useState(false);
  const [renamingChat, setRenamingChat] = useState(false);
  const [renameTitle, setRenameTitle] = useState('');
  const [editingMessageId, setEditingMessageId] = useState<string | null>(null);
  const [editDraft, setEditDraft] = useState('');
  const [forwardingMessageId, setForwardingMessageId] = useState<string | null>(null);
  const subscriptionRef = useRef<StompSubscription | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const chatAvatarInputRef = useRef<HTMLInputElement | null>(null);
  const queryClient = useQueryClient();
  const [searchParams] = useSearchParams();

  const { data: chatsResponse } = useQuery({
    queryKey: ['chats', chatsPage],
    queryFn: () => chatApi.list(chatsPage, 30).then((r) => r.data),
    refetchInterval: 10000,
  });
  const chats = chatsResponse?.content || [];

  const { data: contactsResponse } = useQuery({
    queryKey: ['contacts', 'chat-start'],
    queryFn: () => contactApi.outgoing(0, 100).then((r) => r.data),
  });
  const acceptedContacts = ((contactsResponse?.content || []) as Contact[])
    .filter((item) => item.status === 'ACCEPTED');

  useEffect(() => {
    if (!token) return;
    connectWebSocket(token, () => {});
  }, [token]);

  useEffect(() => {
    const chatId = searchParams.get('chatId');
    if (!chatId || selectedChat?.id === chatId) return;
    const chat = chats.find((item) => item.id === chatId);
    if (chat) {
      setSelectedChat(chat);
    }
  }, [chats, searchParams, selectedChat?.id]);

  useEffect(() => {
    setMessages([]);
    setMessagesPage(0);
    setHasOlderMessages(false);
    setSelectionMode(false);
    setSelectedMessageIds([]);
    setChatMenuOpen(false);
    setRenamingChat(false);
    setEditingMessageId(null);
    setEditDraft('');
    setForwardingMessageId(null);
  }, [selectedChat?.id]);

  useEffect(() => {
    if (!selectedChat || !token) return;

    chatApi.messages(selectedChat.id, 0).then((r) => {
      setMessages(r.data.content.reverse());
      setHasOlderMessages(!r.data.last);
      setMessagesPage(0);
      chatApi.markChatRead(selectedChat.id).then(() => {
        queryClient.invalidateQueries({ queryKey: ['chats'] });
      });
    });

    connectWebSocket(token, () => {});
    subscriptionRef.current?.unsubscribe();

    const removeConnectHandler = onWebSocketConnected((client) => {
      subscriptionRef.current?.unsubscribe();
      subscriptionRef.current = subscribeToChat(client, selectedChat.id, (msg) => {
        setMessages((prev) => {
          if (prev.some((m) => m.id === msg.id)) return prev;
          return [...prev, msg];
        });
        if (msg.senderId !== userId) {
          chatApi.markChatRead(selectedChat.id);
        }
        queryClient.invalidateQueries({ queryKey: ['chats'] });
      });
    });

    return () => {
      removeConnectHandler();
      subscriptionRef.current?.unsubscribe();
    };
  }, [selectedChat?.id, token, queryClient, userId]);

  const handleSend = () => {
    if ((!input.trim() && !attachment) || !selectedChat || !token) return;
    const content = input.trim();
    const currentAttachment = attachment;
    setInput('');
    setAttachment(null);

    chatApi.send(selectedChat.id, {
      content,
      type: currentAttachment
        ? currentAttachment.contentType.startsWith('image/') ? 'IMAGE' : 'FILE'
        : 'TEXT',
      attachmentUrl: currentAttachment?.url,
      attachmentName: currentAttachment?.originalFilename,
      attachmentContentType: currentAttachment?.contentType,
    }).then((r) => {
      setMessages((prev) => {
        if (prev.some((m) => m.id === r.data.id)) return prev;
        return [...prev, r.data];
      });
      queryClient.invalidateQueries({ queryKey: ['chats'] });
    });
  };

  const handleAttachmentChange = async (file?: File) => {
    if (!file) return;
    setUploading(true);
    try {
      const { data } = await fileApi.upload(file, 'MESSAGE_ATTACHMENT');
      setAttachment(data);
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleDownload = async (url: string, filename = 'file') => {
    const response = await api.get(url, { responseType: 'blob' });
    const objectUrl = URL.createObjectURL(response.data);
    const link = document.createElement('a');
    link.href = objectUrl;
    link.download = filename;
    link.click();
    URL.revokeObjectURL(objectUrl);
  };

  const handleLoadOlder = async () => {
    if (!selectedChat) return;
    const nextPage = messagesPage + 1;
    const { data } = await chatApi.messages(selectedChat.id, nextPage);
    setMessages((prev) => [...data.content.reverse(), ...prev]);
    setMessagesPage(nextPage);
    setHasOlderMessages(!data.last);
  };

  const handleStartChat = async () => {
    if (newChatMode === 'direct' && !newChatUserId) return;
    if (newChatMode === 'group' && (!groupTitle.trim() || groupUserIds.length < 2)) return;

    const { data } = newChatMode === 'direct'
      ? await chatApi.createDirect(newChatUserId)
      : await chatApi.createGroup({ title: groupTitle.trim(), participantIds: groupUserIds });

    await queryClient.invalidateQueries({ queryKey: ['chats'] });
    setSelectedChat(data);
    setNewChatUserId('');
    setGroupTitle('');
    setGroupUserIds([]);
  };

  const toggleGroupUser = (userId: string) => {
    setGroupUserIds((prev) =>
      prev.includes(userId) ? prev.filter((id) => id !== userId) : [...prev, userId]
    );
  };

  const toggleMessageSelection = (messageId: string) => {
    setSelectedMessageIds((prev) =>
      prev.includes(messageId) ? prev.filter((id) => id !== messageId) : [...prev, messageId]
    );
  };

  const handleSelectChat = async (chat: Chat) => {
    if (forwardingMessageId) {
      const { data } = await chatApi.forwardMessage(forwardingMessageId, chat.id);
      setForwardingMessageId(null);
      setSelectionMode(false);
      setSelectedMessageIds([]);
      setSelectedChat(chat);
      setMessages((prev) => (prev.some((m) => m.id === data.id) ? prev : [...prev, data]));
      await queryClient.invalidateQueries({ queryKey: ['chats'] });
      return;
    }
    setSelectedChat(chat);
  };

  const handleStartEdit = () => {
    const message = selectedMessages[0];
    if (!message || message.senderId !== userId) return;
    setEditingMessageId(message.id);
    setEditDraft(message.content || '');
    setSelectionMode(false);
    setSelectedMessageIds([]);
  };

  const handleSaveEdit = async () => {
    if (!editingMessageId || !editDraft.trim()) return;
    const { data } = await chatApi.editMessage(editingMessageId, editDraft.trim());
    setMessages((prev) => prev.map((m) => (m.id === data.id ? data : m)));
    setEditingMessageId(null);
    setEditDraft('');
  };

  const handleStartForward = () => {
    if (selectedMessageIds.length !== 1) return;
    setForwardingMessageId(selectedMessageIds[0]);
    setSelectionMode(false);
    setSelectedMessageIds([]);
  };

  const handleDeleteSelectedMessages = async (scope: 'ME' | 'ALL') => {
    if (selectedMessageIds.length === 0) return;
    await Promise.all(selectedMessageIds.map((id) => chatApi.deleteMessage(id, scope)));
    setMessages((prev) => prev.filter((msg) => !selectedMessageIds.includes(msg.id)));
    setSelectedMessageIds([]);
    setSelectionMode(false);
    queryClient.invalidateQueries({ queryKey: ['chats'] });
  };

  const handleDeleteChat = async (scope: 'ME' | 'ALL') => {
    if (!selectedChat) return;
    await chatApi.delete(selectedChat.id, scope);
    setSelectedChat(null);
    setMessages([]);
    await queryClient.invalidateQueries({ queryKey: ['chats'] });
  };

  const handleStartRenameChat = () => {
    if (!selectedChat) return;
    setRenameTitle(selectedChat.title || '');
    setRenamingChat(true);
    setChatMenuOpen(false);
  };

  const handleRenameChat = async () => {
    if (!selectedChat || !renameTitle.trim()) return;
    const { data } = await chatApi.update(selectedChat.id, { title: renameTitle.trim() });
    setSelectedChat(data);
    setRenamingChat(false);
    await queryClient.invalidateQueries({ queryKey: ['chats'] });
  };

  const handleChatAvatarChange = async (file?: File) => {
    if (!file || !selectedChat) return;
    setUploading(true);
    try {
      const { data: uploaded } = await fileApi.upload(file, 'AVATAR');
      const { data: updatedChat } = await chatApi.update(selectedChat.id, { avatarUrl: uploaded.url });
      setSelectedChat(updatedChat);
      await queryClient.invalidateQueries({ queryKey: ['chats'] });
    } finally {
      setUploading(false);
      if (chatAvatarInputRef.current) chatAvatarInputRef.current.value = '';
    }
  };

  const filteredChats = chats.filter((c) =>
    c.title?.toLowerCase().includes(filter.toLowerCase())
  );

  const directChats = filteredChats.filter((c) => c.type === 'DIRECT');
  const groupChats = filteredChats.filter((c) => c.type === 'GROUP');
  const selectedMessages = messages.filter((msg) => selectedMessageIds.includes(msg.id));
  const canDeleteSelectedForAll = selectedMessages.length > 0
    && selectedMessages.every((msg) => msg.senderId === userId);
  const canManageSelectedGroup = selectedChat?.type === 'GROUP' && selectedChat.createdBy === userId;
  const canEditSelected = selectedMessages.length === 1 && selectedMessages[0].senderId === userId;
  const canForwardSelected = selectedMessageIds.length === 1;

  const renderChatList = (list: Chat[], title: string) =>
    list.length > 0 && (
      <div className="mb-2">
        <p className="px-3 py-1 text-xs font-semibold uppercase text-slate-400">{title}</p>
        {list.map((chat) => (
          <button
            key={chat.id}
            onClick={() => handleSelectChat(chat)}
            className={`flex w-full items-center gap-2 px-3 py-2 text-left text-sm hover:bg-slate-50 ${
              selectedChat?.id === chat.id ? 'bg-primary-50' : ''
            }`}
          >
            <UserAvatar name={chat.title || 'Чат'} avatarUrl={chat.avatarUrl} className="h-8 w-8 text-sm" />
            <div className="flex-1 truncate">
              <p className="font-medium truncate">{chat.title || 'Чат'}</p>
              <p className="truncate text-xs text-slate-400">{chat.lastMessagePreview}</p>
            </div>
            {chat.unreadCount > 0 && (
              <span className="rounded-full bg-primary-600 px-2 py-0.5 text-xs text-white">
                {chat.unreadCount}
              </span>
            )}
          </button>
        ))}
      </div>
    );

  return (
    <div className="flex h-full">
      <div className="flex w-72 flex-col border-r border-slate-200 bg-white">
        <div className="border-b border-slate-200 p-3">
          <div className="mb-3 rounded-xl bg-slate-50 p-3">
            <p className="mb-2 text-sm font-semibold">Новый чат</p>
            <div className="mb-2 grid grid-cols-2 gap-1 rounded-lg bg-white p-1 text-xs">
              <button
                type="button"
                onClick={() => setNewChatMode('direct')}
                className={`rounded-md px-2 py-1 ${newChatMode === 'direct' ? 'bg-primary-100 text-primary-700' : 'text-slate-500'}`}
              >
                Личный
              </button>
              <button
                type="button"
                onClick={() => setNewChatMode('group')}
                className={`rounded-md px-2 py-1 ${newChatMode === 'group' ? 'bg-primary-100 text-primary-700' : 'text-slate-500'}`}
              >
                Группа
              </button>
            </div>

            {newChatMode === 'direct' ? (
              <div className="flex gap-2">
                <select
                  value={newChatUserId}
                  onChange={(e) => setNewChatUserId(e.target.value)}
                  className="min-w-0 flex-1 rounded-lg border border-slate-200 bg-white px-2 py-2 text-sm"
                >
                  <option value="">Выберите контакт</option>
                  {acceptedContacts.map((item) => (
                    <option key={item.contact.id} value={item.contact.id}>
                      {item.contact.displayName || item.contact.username}
                    </option>
                  ))}
                </select>
                <Button size="sm" onClick={handleStartChat} disabled={!newChatUserId}>
                  <Plus size={16} />
                </Button>
              </div>
            ) : (
              <div className="space-y-2">
                <Input
                  value={groupTitle}
                  onChange={(e) => setGroupTitle(e.target.value)}
                  placeholder="Название группы"
                />
                <div className="max-h-28 space-y-1 overflow-y-auto rounded-lg border bg-white p-2">
                  {acceptedContacts.length === 0 ? (
                    <p className="text-xs text-slate-400">Нет принятых контактов</p>
                  ) : (
                    acceptedContacts.map((item) => (
                      <label key={item.contact.id} className="flex items-center gap-2 text-sm">
                        <input
                          type="checkbox"
                          checked={groupUserIds.includes(item.contact.id)}
                          onChange={() => toggleGroupUser(item.contact.id)}
                        />
                        <span className="truncate">{item.contact.displayName || item.contact.username}</span>
                      </label>
                    ))
                  )}
                </div>
                <Button
                  size="sm"
                  className="w-full"
                  onClick={handleStartChat}
                  disabled={!groupTitle.trim() || groupUserIds.length < 2}
                >
                  Создать группу
                </Button>
              </div>
            )}
          </div>
          <Input
            placeholder="Поиск чатов..."
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
          />
        </div>
        <div className="flex-1 overflow-y-auto">
          {renderChatList(directChats, 'Личные')}
          {renderChatList(groupChats, 'Групповые')}
          {filteredChats.length === 0 && (
            <p className="p-4 text-center text-sm text-slate-400">Нет чатов</p>
          )}
        </div>
        {chatsResponse && chatsResponse.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-200 p-2 text-xs text-slate-500">
            <Button size="sm" variant="ghost" disabled={chatsResponse.first} onClick={() => setChatsPage((p) => p - 1)}>
              Назад
            </Button>
            <span>{chatsResponse.page + 1}/{chatsResponse.totalPages}</span>
            <Button size="sm" variant="ghost" disabled={chatsResponse.last} onClick={() => setChatsPage((p) => p + 1)}>
              Вперёд
            </Button>
          </div>
        )}
      </div>

      <div className="flex flex-1 flex-col">
        {selectedChat ? (
          <>
            <div className="flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3">
              <div className="flex items-center gap-3">
                <UserAvatar name={selectedChat.title || 'Чат'} avatarUrl={selectedChat.avatarUrl} className="h-9 w-9 text-sm" />
                <div>
                {renamingChat ? (
                  <div className="flex items-center gap-2">
                    <Input
                      value={renameTitle}
                      onChange={(event) => setRenameTitle(event.target.value)}
                      onKeyDown={(event) => event.key === 'Enter' && handleRenameChat()}
                      className="h-9 w-64"
                    />
                    <Button size="sm" onClick={handleRenameChat} disabled={!renameTitle.trim()}>
                      Сохранить
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setRenamingChat(false)}>
                      Отмена
                    </Button>
                  </div>
                ) : (
                  <h2 className="font-semibold">{selectedChat.title || 'Чат'}</h2>
                )}
                {selectionMode && (
                  <p className="text-xs text-slate-400">Выбрано: {selectedMessageIds.length}</p>
                )}
                </div>
              </div>
              <div className="flex flex-wrap justify-end gap-2">
                {forwardingMessageId && (
                  <p className="w-full text-sm text-primary-700">
                    Выберите чат слева для пересылки сообщения
                    <button
                      type="button"
                      className="ml-2 underline"
                      onClick={() => setForwardingMessageId(null)}
                    >
                      Отмена
                    </button>
                  </p>
                )}
                {selectionMode ? (
                  <>
                    <Button
                      size="sm"
                      variant="secondary"
                      disabled={!canEditSelected}
                      onClick={handleStartEdit}
                      title={!canEditSelected ? 'Редактировать можно только своё сообщение' : undefined}
                    >
                      <Edit3 size={16} />
                      Изменить
                    </Button>
                    <Button size="sm" variant="secondary" disabled={!canForwardSelected} onClick={handleStartForward}>
                      <Forward size={16} />
                      Переслать
                    </Button>
                    <Button
                      size="sm"
                      variant="danger"
                      disabled={selectedMessageIds.length === 0}
                      onClick={() => handleDeleteSelectedMessages('ME')}
                    >
                      <Trash2 size={16} />
                      Удалить у меня
                    </Button>
                    <Button
                      size="sm"
                      variant="danger"
                      disabled={!canDeleteSelectedForAll}
                      onClick={() => handleDeleteSelectedMessages('ALL')}
                      title={!canDeleteSelectedForAll ? 'Удалить у всех можно только свои сообщения' : undefined}
                    >
                      <Trash2 size={16} />
                      Удалить у всех
                    </Button>
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => {
                        setSelectionMode(false);
                        setSelectedMessageIds([]);
                      }}
                    >
                      Отмена
                    </Button>
                  </>
                ) : (
                  <>
                    <Button size="sm" onClick={() => setSelectionMode(true)}>
                      <CheckSquare size={16} />
                      Выбрать
                    </Button>
                    <div className="relative">
                      <Button size="sm" variant="secondary" onClick={() => setChatMenuOpen((open) => !open)}>
                        <MoreVertical size={16} />
                        Действия
                      </Button>
                      {chatMenuOpen && (
                        <div className="absolute right-0 z-20 mt-2 w-56 rounded-xl border border-slate-200 bg-white p-1 text-sm shadow-lg">
                          {canManageSelectedGroup && (
                            <>
                              <button
                                type="button"
                                onClick={handleStartRenameChat}
                                className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left hover:bg-slate-50"
                              >
                                <Edit3 size={16} />
                                Переименовать
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setChatMenuOpen(false);
                                  chatAvatarInputRef.current?.click();
                                }}
                                className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left hover:bg-slate-50"
                              >
                                <Camera size={16} />
                                Загрузить фото
                              </button>
                            </>
                          )}
                          <button
                            type="button"
                            onClick={() => handleDeleteChat('ME')}
                            className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-slate-700 hover:bg-slate-50"
                          >
                            <Trash2 size={16} />
                            Удалить у меня
                          </button>
                          {(selectedChat.type !== 'GROUP' || selectedChat.createdBy === userId) && (
                            <button
                              type="button"
                              onClick={() => handleDeleteChat('ALL')}
                              className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-red-600 hover:bg-red-50"
                            >
                              <Trash2 size={16} />
                              Удалить полностью
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                    <input
                      ref={chatAvatarInputRef}
                      type="file"
                      accept="image/png,image/jpeg,image/webp"
                      className="hidden"
                      onChange={(event) => handleChatAvatarChange(event.target.files?.[0])}
                    />
                  </>
                )}
              </div>
            </div>
            {editingMessageId && (
              <div className="flex items-center gap-2 border-b border-slate-200 bg-amber-50 px-4 py-3">
                <Input
                  value={editDraft}
                  onChange={(e) => setEditDraft(e.target.value)}
                  onKeyDown={(e) => e.key === 'Enter' && handleSaveEdit()}
                  className="flex-1"
                  placeholder="Новый текст сообщения..."
                />
                <Button size="sm" onClick={handleSaveEdit} disabled={!editDraft.trim()}>
                  Сохранить
                </Button>
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => {
                    setEditingMessageId(null);
                    setEditDraft('');
                  }}
                >
                  Отмена
                </Button>
              </div>
            )}
            <div className="flex-1 overflow-y-auto p-4 space-y-3">
              {hasOlderMessages && (
                <div className="text-center">
                  <Button size="sm" variant="secondary" onClick={handleLoadOlder}>
                    Загрузить предыдущие сообщения
                  </Button>
                </div>
              )}
              {messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`flex items-end gap-2 ${msg.senderId === userId ? 'justify-end' : 'justify-start'}`}
                >
                  {selectionMode && (
                    <input
                      type="checkbox"
                      checked={selectedMessageIds.includes(msg.id)}
                      onChange={() => toggleMessageSelection(msg.id)}
                      className="mb-3 h-4 w-4 rounded border-slate-300"
                    />
                  )}
                  {msg.senderId !== userId && (
                    <UserAvatar name={msg.senderName} avatarUrl={msg.senderAvatarUrl} className="h-8 w-8 text-sm" />
                  )}
                  <div
                    className={`min-w-0 max-w-xs rounded-2xl px-4 py-2 text-sm ${
                      msg.senderId === userId
                        ? 'bg-primary-600 text-white'
                        : 'bg-white border border-slate-200'
                    }`}
                  >
                    {msg.senderId !== userId && (
                      <p className="text-xs font-medium opacity-70">{msg.senderName}</p>
                    )}
                    {msg.type === 'IMAGE' && msg.attachmentUrl && (
                      <button
                        type="button"
                        onClick={() => setPreviewImage({ url: msg.attachmentUrl!, alt: msg.content || msg.attachmentName || 'Изображение' })}
                        className="mb-2 block"
                      >
                        <AuthImage
                          src={msg.attachmentUrl}
                          alt={msg.content || msg.attachmentName || 'Изображение'}
                          className="max-h-64 rounded-xl object-contain"
                        />
                      </button>
                    )}
                    {msg.type === 'FILE' && msg.attachmentUrl && (
                      <button
                        type="button"
                        onClick={() => handleDownload(msg.attachmentUrl!, msg.attachmentName)}
                        className="mb-2 flex w-full max-w-full items-center gap-2 rounded-xl bg-white/20 p-2 text-left underline"
                      >
                        <FileText size={18} className="shrink-0" />
                        <span className="min-w-0 flex-1 truncate">{msg.attachmentName || 'Файл'}</span>
                      </button>
                    )}
                    {msg.content && <p>{msg.content}</p>}
                    <p className="mt-1 text-xs opacity-50">
                      {formatMessageDate(msg.createdAt)}
                      {msg.editedAt ? ' · изменено' : ''}
                    </p>
                  </div>
                  {msg.senderId === userId && (
                    <UserAvatar name="Вы" avatarUrl={msg.senderAvatarUrl} className="h-8 w-8 text-sm" />
                  )}
                </div>
              ))}
            </div>
            {attachment && (
              <div className="border-t border-slate-200 bg-white px-4 py-2">
                <div className="inline-flex items-center gap-2 rounded-xl bg-slate-50 p-2 text-sm">
                  {attachment.contentType.startsWith('image/') ? (
                    <AuthImage src={attachment.url} alt={attachment.originalFilename} className="h-12 w-12 rounded-lg object-cover" />
                  ) : (
                    <div className="flex h-12 w-12 items-center justify-center rounded-lg bg-slate-200">
                      <FileText size={20} />
                    </div>
                  )}
                  <span className="max-w-48 truncate">{attachment.originalFilename}</span>
                  <button type="button" onClick={() => setAttachment(null)} className="text-slate-400 hover:text-red-600">
                    <X size={16} />
                  </button>
                </div>
              </div>
            )}
            <div className="flex gap-2 border-t border-slate-200 bg-white p-4">
              <input
                ref={fileInputRef}
                type="file"
                accept="image/png,image/jpeg,image/webp,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.ms-powerpoint,application/vnd.openxmlformats-officedocument.presentationml.presentation,text/plain,text/csv"
                className="hidden"
                onChange={(event) => handleAttachmentChange(event.target.files?.[0])}
              />
              <Button
                type="button"
                variant="secondary"
                onClick={() => fileInputRef.current?.click()}
                disabled={uploading}
              >
                <Paperclip size={18} />
              </Button>
              <Input
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && handleSend()}
                placeholder="Сообщение..."
                className="flex-1"
              />
              <Button onClick={handleSend} disabled={uploading || (!input.trim() && !attachment)}>
                <Send size={18} />
              </Button>
            </div>
          </>
        ) : (
          <div className="flex flex-1 items-center justify-center text-slate-400">
            Выберите чат для начала общения
          </div>
        )}
      </div>
      {previewImage && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-6"
          onClick={() => setPreviewImage(null)}
        >
          <button
            type="button"
            className="absolute right-4 top-4 rounded-full bg-white/10 p-2 text-white hover:bg-white/20"
            onClick={() => setPreviewImage(null)}
          >
            <X size={24} />
          </button>
          <AuthImage src={previewImage.url} alt={previewImage.alt} className="max-h-full max-w-full rounded-xl object-contain" />
        </div>
      )}
    </div>
  );
}
