import axios from 'axios';
import { endpoints } from '@/lib/endpoints';

const API_URL = import.meta.env.VITE_API_URL || '';

export const api = axios.create({
  baseURL: API_URL,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (r) => r,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export interface User {
  id: string;
  username: string;
  email: string;
  displayName: string;
  avatarUrl?: string;
  role?: 'USER' | 'ADMIN';
  blocked?: boolean;
  deleted?: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface AuthResponse {
  token: string;
  userId: string;
  username: string;
  displayName: string;
  role: 'USER' | 'ADMIN';
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface Chat {
  id: string;
  type: 'DIRECT' | 'GROUP';
  title: string;
  avatarUrl?: string;
  participantIds: string[];
  createdBy?: string;
  lastMessagePreview?: string;
  lastMessageAt?: string;
  unreadCount: number;
}

export interface Message {
  id: string;
  chatId: string;
  senderId: string;
  senderName: string;
  senderAvatarUrl?: string;
  content: string;
  type: 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM';
  attachmentUrl?: string;
  attachmentName?: string;
  attachmentContentType?: string;
  createdAt: string;
  editedAt?: string;
  readByUserIds: string[];
  deletedForUserIds?: string[];
}

export interface FileResponse {
  id: string;
  originalFilename: string;
  contentType: string;
  size: number;
  purpose: 'MESSAGE_ATTACHMENT' | 'AVATAR';
  url: string;
}

export interface Notification {
  id: string;
  type: 'NEW_MESSAGE';
  title: string;
  body: string;
  chatId?: string;
  messageId?: string;
  read: boolean;
  createdAt: string;
}

export interface SearchResult {
  entityType: string;
  entityId: string;
  title?: string;
  content?: string;
  highlight?: string;
  chatId?: string;
  createdAt?: string;
}

export interface SearchResponse {
  engine: string;
  query: string;
  durationMs: number;
  resultCount: number;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  results: SearchResult[];
}

export interface CompareResponse {
  query: string;
  mongo: SearchResponse;
  elasticsearch: SearchResponse;
  fasterEngine: string;
}

export const authApi = {
  register: (data: { username: string; email: string; password: string; displayName?: string }) =>
    api.post<AuthResponse>(endpoints.auth.register, data),
  login: (data: { username: string; password: string }) =>
    api.post<AuthResponse>(endpoints.auth.login, data),
  me: () => api.get<User>(endpoints.auth.me),
};

export const chatApi = {
  list: (page = 0, size = 30) => api.get<PageResponse<Chat>>(endpoints.chats.list, { params: { page, size } }),
  createDirect: (userId: string) => api.post<Chat>(endpoints.chats.direct(userId)),
  createGroup: (data: { title: string; participantIds: string[] }) =>
    api.post<Chat>(endpoints.chats.group, data),
  update: (chatId: string, data: { title?: string; avatarUrl?: string }) =>
    api.patch<Chat>(endpoints.chats.byId(chatId), data),
  delete: (chatId: string, scope: 'ME' | 'ALL' = 'ALL') =>
    api.delete(endpoints.chats.byId(chatId), { params: { scope } }),
  messages: (chatId: string, page = 0, size = 50) =>
    api.get<PageResponse<Message>>(endpoints.chats.messages(chatId), { params: { page, size } }),
  send: (chatId: string, data: {
    content?: string;
    type?: 'TEXT' | 'IMAGE' | 'FILE';
    attachmentUrl?: string;
    attachmentName?: string;
    attachmentContentType?: string;
  }) =>
    api.post<Message>(endpoints.chats.messages(chatId), data),
  markChatRead: (chatId: string) => api.post(endpoints.chats.read(chatId)),
  markRead: (messageId: string) => api.post(endpoints.messages.read(messageId)),
  deleteMessage: (messageId: string, scope: 'ME' | 'ALL' = 'ALL') =>
    api.delete(endpoints.messages.byId(messageId), { params: { scope } }),
  editMessage: (messageId: string, content: string) =>
    api.patch<Message>(endpoints.messages.byId(messageId), { content }),
  forwardMessage: (messageId: string, targetChatId: string) =>
    api.post<Message>(endpoints.messages.forward(messageId), { targetChatId }),
};

export const fileApi = {
  upload: (file: File, purpose: 'MESSAGE_ATTACHMENT' | 'AVATAR' = 'MESSAGE_ATTACHMENT') => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('purpose', purpose);
    return api.post<FileResponse>(endpoints.files.upload, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};

export const userApi = {
  search: (query: string, page = 0, size = 20) =>
    api.get<PageResponse<User>>(endpoints.users.search, { params: { query, page, size } }),
  updateProfile: (data: { displayName?: string; avatarUrl?: string }) =>
    api.patch<User>(endpoints.users.me, data),
  updateAvatar: (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    return api.post<User>(endpoints.users.avatar, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};

export const contactApi = {
  list: (page = 0, size = 50) => api.get(endpoints.contacts.list, { params: { page, size } }),
  incoming: (page = 0, size = 50) => api.get(endpoints.contacts.incoming, { params: { page, size } }),
  outgoing: (page = 0, size = 50) => api.get(endpoints.contacts.outgoing, { params: { page, size } }),
  request: (userId: string) => api.post(endpoints.contacts.request(userId)),
  accept: (contactId: string) => api.post(endpoints.contacts.accept(contactId)),
  delete: (contactId: string) => api.delete(endpoints.contacts.byId(contactId)),
};

export const searchApi = {
  default: (query: string, type = 'ALL', page = 0, size = 20) =>
    api.get<SearchResponse>(endpoints.search.default, { params: { query, type, page, size } }),
  mongo: (query: string, type: string, page = 0, size = 50) =>
    api.get<SearchResponse>(endpoints.search.mongo, { params: { query, type, page, size } }),
  elastic: (query: string, type: string, page = 0, size = 50) =>
    api.get<SearchResponse>(endpoints.search.elastic, { params: { query, type, page, size } }),
  compare: (query: string, type: string) =>
    api.get<CompareResponse>(endpoints.search.compare, { params: { query, type } }),
};

export const benchmarkApi = {
  list: (page = 0, size = 50) => api.get(endpoints.benchmarks.list, { params: { page, size } }),
  summary: () => api.get(endpoints.benchmarks.summary),
  seed: (users: number, chats: number, messagesPerChat: number) =>
    api.post(endpoints.benchmarks.seed, null, { params: { users, chats, messagesPerChat } }),
  clearSeed: () => api.delete(endpoints.benchmarks.seed),
  exportCsv: () => api.get(endpoints.benchmarks.exportCsv, { responseType: 'blob' }),
};

export const adminUserApi = {
  list: (query = '', page = 0, size = 20) =>
    api.get<PageResponse<User>>(endpoints.adminUsers.list, { params: { query, page, size } }),
  get: (userId: string) => api.get<User>(endpoints.adminUsers.byId(userId)),
  update: (userId: string, data: {
    username?: string;
    email?: string;
    displayName?: string;
    role?: 'USER' | 'ADMIN';
    password?: string;
  }) => api.patch<User>(endpoints.adminUsers.byId(userId), data),
  block: (userId: string) => api.post<User>(endpoints.adminUsers.block(userId)),
  unblock: (userId: string) => api.post<User>(endpoints.adminUsers.unblock(userId)),
  delete: (userId: string) => api.delete(endpoints.adminUsers.byId(userId)),
};

export const aiApi = {
  chat: (query: string) => api.post<{ answer: string; provider: string; durationMs: number }>(endpoints.ai.chat, { query }),
  status: () => api.get<{ provider: string; model: string; baseUrl: string }>(endpoints.ai.status),
};

export const notificationApi = {
  list: (page = 0, size = 30) =>
    api.get<PageResponse<Notification>>(endpoints.notifications.list, { params: { page, size } }),
  unreadCount: () => api.get<{ count: number }>(endpoints.notifications.unreadCount),
  markRead: (notificationId: string) => api.post<Notification>(endpoints.notifications.read(notificationId)),
  markAllRead: () => api.post(endpoints.notifications.readAll),
  delete: (notificationId: string) => api.delete(endpoints.notifications.byId(notificationId)),
  deleteAll: () => api.delete(endpoints.notifications.list),
};
